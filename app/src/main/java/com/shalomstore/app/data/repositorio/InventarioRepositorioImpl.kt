package com.shalomstore.app.data.repositorio

import androidx.room.withTransaction
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.TipoMovimiento
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Ids
import com.shalomstore.app.core.util.Textos
import com.shalomstore.app.data.local.ShalomDatabase
import com.shalomstore.app.data.local.dao.InventarioDao
import com.shalomstore.app.data.local.entidades.CategoriaEntity
import com.shalomstore.app.data.local.entidades.CostoProductoEntity
import com.shalomstore.app.data.local.entidades.IngresoStockEntity
import com.shalomstore.app.data.local.entidades.MovimientoStockEntity
import com.shalomstore.app.data.local.entidades.ProductoEntity
import com.shalomstore.app.data.local.entidades.VarianteEntity
import com.shalomstore.app.data.servicios.Auditor
import com.shalomstore.app.data.servicios.Guardia
import com.shalomstore.app.data.servicios.Sellos
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.Categoria
import com.shalomstore.app.domain.modelo.CostoProducto
import com.shalomstore.app.domain.modelo.DatosProducto
import com.shalomstore.app.domain.modelo.LineaIngreso
import com.shalomstore.app.domain.modelo.MovimientoVista
import com.shalomstore.app.domain.modelo.ProductoDetalle
import com.shalomstore.app.domain.modelo.ProductoResumen
import com.shalomstore.app.domain.modelo.VarianteConStock
import com.shalomstore.app.domain.reglas.ReglasInventario
import com.shalomstore.app.domain.repositorio.InventarioRepositorio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InventarioRepositorioImpl @Inject constructor(
    private val guardia: Guardia,
    private val db: ShalomDatabase,
    private val dao: InventarioDao,
    private val sellos: Sellos,
    private val auditor: Auditor,
) : InventarioRepositorio {

    override fun observarCategorias(): Flow<List<Categoria>> = dao.observarCategorias()

    override suspend fun crearCategoria(nombre: String): Categoria {
        guardia.exigir(Permiso.GESTIONAR_INVENTARIO)
        val limpio = nombre.trim()
        if (limpio.isBlank()) throw ErrorDeNegocio("Escribí el nombre de la categoría.")
        dao.categoriaPorNombre(limpio)?.let { return Categoria(it.id, it.nombre) }
        val categoria = CategoriaEntity(
            id = Ids.nuevo(),
            nombre = limpio,
            orden = dao.cantidadCategorias(),
            sync = sellos.nuevo(),
        )
        dao.guardarCategoria(categoria)
        return Categoria(categoria.id, categoria.nombre)
    }

    override fun observarProductos(texto: String, categoriaId: String?): Flow<List<ProductoResumen>> =
        dao.observarProductos(Textos.normalizar(texto), categoriaId).map { lista -> lista.map(::conTallesOrdenados) }

    /** Los talles llegan de la base sin orden: se muestran como en una tienda (S, M, L… y después los números). */
    private fun conTallesOrdenados(producto: ProductoResumen): ProductoResumen =
        producto.copy(talles = ReglasInventario.ordenarTalles(producto.talles))

    override fun observarProducto(id: String): Flow<ProductoDetalle?> = dao.observarProducto(id)

    override fun observarVariantes(productoId: String): Flow<List<VarianteConStock>> =
        dao.observarVariantes(productoId).map { ReglasInventario.ordenar(it) }

    override fun observarMovimientos(productoId: String): Flow<List<MovimientoVista>> = dao.observarMovimientos(productoId)

    override fun observarCosto(productoId: String): Flow<CostoProducto> = dao.observarCosto(productoId)

    override suspend fun variantes(productoId: String): List<VarianteConStock> =
        ReglasInventario.ordenar(dao.variantes(productoId))

    override suspend fun buscarParaVenta(texto: String): List<ProductoResumen> {
        val normalizado = Textos.normalizar(texto)
        return if (normalizado.isEmpty()) emptyList() else dao.buscarParaVenta(normalizado, texto.trim()).map(::conTallesOrdenados)
    }

    override suspend fun sugerirCodigo(): String = ReglasInventario.sugerirCodigo(dao.cantidadProductos())

    override suspend fun guardarProducto(id: String?, datos: DatosProducto): String {
        guardia.exigir(Permiso.GESTIONAR_INVENTARIO)
        ReglasInventario.validar(datos)?.let { throw ErrorDeNegocio(it) }
        return db.withTransaction {
            val productoId = id ?: Ids.nuevo()
            val codigo = datos.codigo.trim().uppercase()
            if (dao.existeCodigo(codigo, productoId)) throw ErrorDeNegocio("El código $codigo ya lo usa otra prenda.")
            val actual = id?.let { dao.producto(it) }
            if (actual != null && actual.precioVenta != datos.precioVenta) guardia.exigir(Permiso.EDITAR_PRECIOS)

            dao.guardarProducto(
                ProductoEntity(
                    id = productoId,
                    codigo = codigo,
                    nombre = datos.nombre.trim(),
                    categoriaId = datos.categoriaId,
                    descripcion = datos.descripcion.trim().ifBlank { null },
                    precioVenta = datos.precioVenta,
                    fotoId = datos.fotoId,
                    activo = actual?.activo ?: true,
                    textoBusqueda = ReglasInventario.textoBusqueda(codigo, datos.nombre),
                    sync = actual?.let { sellos.modificado(it.sync) } ?: sellos.nuevo(),
                ),
            )
            if (actual != null && actual.precioVenta != datos.precioVenta) {
                auditor.registrar(
                    "PRECIO_CAMBIADO", "productos", productoId,
                    "$codigo: ${Dinero.formatear(actual.precioVenta)} → ${Dinero.formatear(datos.precioVenta)}",
                )
            }
            sincronizarVariantes(productoId, datos)
            if (datos.costo != null) guardarCostoReferencia(productoId, datos.costo)
            productoId
        }
    }

    /** Crea las variantes nuevas, reactiva las que vuelven y pausa las que se sacaron (si no tienen stock). */
    private suspend fun sincronizarVariantes(productoId: String, datos: DatosProducto) {
        val existentes = dao.variantesDeProducto(productoId).associateBy { it.id }
        val deseadas = ReglasInventario.combinaciones(datos.talles, datos.colores)
            .associateBy { (talle, color) -> Ids.variante(productoId, talle, color) }
        val cambios = mutableListOf<VarianteEntity>()
        deseadas.forEach { (varianteId, combinacion) ->
            val existente = existentes[varianteId]
            when {
                existente == null -> cambios += VarianteEntity(
                    id = varianteId,
                    productoId = productoId,
                    talle = combinacion.first,
                    color = combinacion.second,
                    sync = sellos.nuevo(),
                )
                !existente.activo -> cambios += existente.copy(activo = true, sync = sellos.modificado(existente.sync))
            }
        }
        existentes.values.filter { it.activo && it.id !in deseadas }.forEach { variante ->
            val stock = dao.stockDe(variante.id)
            if (stock != 0) {
                throw ErrorDeNegocio(
                    "La variante ${ReglasInventario.textoVariante(variante.talle, variante.color)} todavía tiene $stock en stock. " +
                        "Ajustá el stock a 0 antes de sacarla.",
                )
            }
            cambios += variante.copy(activo = false, sync = sellos.modificado(variante.sync))
        }
        if (cambios.isNotEmpty()) dao.guardarVariantes(cambios)
    }

    private suspend fun guardarCostoReferencia(productoId: String, costo: Long) {
        val actual = dao.costo(productoId)
        if (actual?.costoUnitario == costo) return
        dao.guardarCosto(
            actual?.copy(costoUnitario = costo, sync = sellos.modificado(actual.sync))
                ?: CostoProductoEntity(id = productoId, costoUnitario = costo, sync = sellos.nuevo()),
        )
    }

    override suspend fun registrarIngreso(
        productoId: String,
        lineas: List<LineaIngreso>,
        costoUnitario: Long?,
        proveedor: String,
    ) {
        guardia.exigir(Permiso.GESTIONAR_INVENTARIO)
        val validas = lineas.filter { it.cantidad > 0 }
        if (validas.isEmpty()) throw ErrorDeNegocio("Indicá cuántas prendas entraron.")
        if (costoUnitario != null && costoUnitario < 0) throw ErrorDeNegocio("El costo no puede ser negativo.")
        val nombreProveedor = proveedor.trim().ifBlank { null }
        db.withTransaction {
            val ahora = sellos.ahora()
            val lote = Ids.nuevo()
            validas.forEach { linea ->
                val variante = dao.variante(linea.varianteId) ?: throw ErrorDeNegocio("Una de las variantes ya no existe.")
                dao.insertarMovimiento(
                    MovimientoStockEntity(
                        id = Ids.nuevo(),
                        varianteId = variante.id,
                        productoId = productoId,
                        tipo = TipoMovimiento.INGRESO,
                        cantidad = linea.cantidad,
                        referenciaId = lote,
                        nota = nombreProveedor?.let { "Proveedor: $it" },
                        fecha = ahora,
                        sync = sellos.nuevo(),
                    ),
                )
            }
            if (costoUnitario != null) {
                dao.insertarIngresos(
                    validas.map { linea ->
                        IngresoStockEntity(
                            id = Ids.nuevo(),
                            loteId = lote,
                            fecha = ahora,
                            proveedor = nombreProveedor,
                            productoId = productoId,
                            varianteId = linea.varianteId,
                            cantidad = linea.cantidad,
                            costoUnitario = costoUnitario,
                            sync = sellos.nuevo(),
                        )
                    },
                )
                guardarCostoReferencia(productoId, costoUnitario)
            }
        }
    }

    override suspend fun ajustarStock(varianteId: String, cantidad: Int, motivo: String) {
        guardia.exigir(Permiso.GESTIONAR_INVENTARIO)
        if (cantidad == 0) throw ErrorDeNegocio("La cantidad no puede ser 0.")
        if (motivo.isBlank()) throw ErrorDeNegocio("Escribí el motivo del ajuste.")
        db.withTransaction {
            val variante = dao.variante(varianteId) ?: throw ErrorDeNegocio("La variante ya no existe.")
            dao.insertarMovimiento(
                MovimientoStockEntity(
                    id = Ids.nuevo(),
                    varianteId = varianteId,
                    productoId = variante.productoId,
                    tipo = TipoMovimiento.AJUSTE,
                    cantidad = cantidad,
                    nota = motivo.trim(),
                    fecha = sellos.ahora(),
                    sync = sellos.nuevo(),
                ),
            )
            auditor.registrar(
                "STOCK_AJUSTADO", "variantes", varianteId,
                "${ReglasInventario.textoVariante(variante.talle, variante.color)}: " +
                    "${if (cantidad > 0) "+" else ""}$cantidad · ${motivo.trim()}",
            )
        }
    }

    override suspend fun cambiarActivo(productoId: String, activo: Boolean) {
        guardia.exigir(Permiso.GESTIONAR_INVENTARIO)
        val actual = dao.producto(productoId) ?: throw ErrorDeNegocio("La prenda ya no existe.")
        if (actual.activo == activo) return
        dao.guardarProducto(actual.copy(activo = activo, sync = sellos.modificado(actual.sync)))
    }

    override suspend fun eliminarProducto(productoId: String) {
        guardia.exigir(Permiso.GESTIONAR_INVENTARIO)
        db.withTransaction {
            val actual = dao.producto(productoId)?.takeIf { !it.sync.deleted } ?: throw ErrorDeNegocio("La prenda ya no existe.")
            ReglasInventario.motivoParaNoEliminar(dao.prendasApartadasDeProducto(productoId))?.let { throw ErrorDeNegocio(it) }

            val variantes = dao.variantesDeProducto(productoId).filter { !it.sync.deleted }
            val ajustes = ReglasInventario.ajustesParaEliminar(variantes.associate { it.id to dao.stockDe(it.id) })
            ajustes.forEach { (varianteId, cantidad) ->
                dao.insertarMovimiento(
                    MovimientoStockEntity(
                        id = Ids.nuevo(),
                        varianteId = varianteId,
                        productoId = productoId,
                        tipo = TipoMovimiento.AJUSTE,
                        cantidad = cantidad,
                        nota = "Prenda eliminada",
                        fecha = sellos.ahora(),
                        sync = sellos.nuevo(),
                    ),
                )
            }
            if (variantes.isNotEmpty()) dao.guardarVariantes(variantes.map { it.copy(sync = sellos.borrado(it.sync)) })
            dao.guardarProducto(actual.copy(sync = sellos.borrado(actual.sync)))

            val unidades = -ajustes.values.sum()
            auditor.registrar(
                "PRENDA_ELIMINADA", "productos", productoId,
                "${actual.codigo} · ${actual.nombre}" + if (unidades > 0) " · se dieron de baja $unidades unidades" else "",
            )
        }
    }
}
