package com.shalomstore.app.data.repositorio

import androidx.room.withTransaction
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.EstadoCliente
import com.shalomstore.app.core.modelo.EstadoEntrega
import com.shalomstore.app.core.modelo.EstadoItem
import com.shalomstore.app.core.modelo.EstadoTransmision
import com.shalomstore.app.core.modelo.MetodoPago
import com.shalomstore.app.core.modelo.TipoMovimiento
import com.shalomstore.app.core.modelo.TipoPago
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Ids
import com.shalomstore.app.data.local.ShalomDatabase
import com.shalomstore.app.data.local.dao.ClienteDao
import com.shalomstore.app.data.local.dao.InventarioDao
import com.shalomstore.app.data.local.dao.VentasDao
import com.shalomstore.app.data.local.entidades.EntregaEntity
import com.shalomstore.app.data.local.entidades.ItemCajaEntity
import com.shalomstore.app.data.local.entidades.MovimientoStockEntity
import com.shalomstore.app.data.local.entidades.PagoEntity
import com.shalomstore.app.data.local.entidades.TransmisionEntity
import com.shalomstore.app.data.servicios.Auditor
import com.shalomstore.app.data.servicios.Guardia
import com.shalomstore.app.data.servicios.Sellos
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.ErrorSinStock
import com.shalomstore.app.domain.modelo.CajaAbierta
import com.shalomstore.app.domain.modelo.DatosEntrega
import com.shalomstore.app.domain.modelo.Deudor
import com.shalomstore.app.domain.modelo.EntregaVista
import com.shalomstore.app.domain.modelo.ItemCajaVista
import com.shalomstore.app.domain.modelo.PagoVista
import com.shalomstore.app.domain.modelo.SolicitudApartado
import com.shalomstore.app.domain.modelo.TransmisionResumen
import com.shalomstore.app.domain.reglas.ReglasVentas
import com.shalomstore.app.domain.repositorio.VentasRepositorio
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VentasRepositorioImpl @Inject constructor(
    private val guardia: Guardia,
    private val db: ShalomDatabase,
    private val ventasDao: VentasDao,
    private val clienteDao: ClienteDao,
    private val inventarioDao: InventarioDao,
    private val sellos: Sellos,
    private val auditor: Auditor,
) : VentasRepositorio {

    // ---------------------------------------------------------------------------------------------
    // Lives
    // ---------------------------------------------------------------------------------------------

    override fun observarLiveActivo(): Flow<TransmisionResumen?> = ventasDao.observarLiveActivo()
    override fun observarTransmisiones(): Flow<List<TransmisionResumen>> = ventasDao.observarTransmisiones()
    override fun observarTransmision(id: String): Flow<TransmisionResumen?> = ventasDao.observarTransmision(id)

    override suspend fun iniciarLive(titulo: String): String = db.withTransaction {
        guardia.exigir(Permiso.VENDER)
        if (ventasDao.idLiveActivo() != null) throw ErrorDeNegocio("Ya hay un live en curso. Finalizalo antes de empezar otro.")
        val transmision = TransmisionEntity(
            id = Ids.nuevo(),
            titulo = titulo.trim().ifBlank { ReglasVentas.tituloLive(sellos.ahora()) },
            inicio = sellos.ahora(),
            sync = sellos.nuevo(),
        )
        ventasDao.guardarTransmision(transmision)
        transmision.id
    }

    override suspend fun finalizarLive(id: String) {
        guardia.exigir(Permiso.VENDER)
        val actual = ventasDao.transmision(id) ?: throw ErrorDeNegocio("El live ya no existe.")
        if (actual.estado == EstadoTransmision.FINALIZADA) return
        ventasDao.guardarTransmision(
            actual.copy(estado = EstadoTransmision.FINALIZADA, fin = sellos.ahora(), sync = sellos.modificado(actual.sync)),
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Cajas
    // ---------------------------------------------------------------------------------------------

    override fun observarItemsDeTransmision(transmisionId: String): Flow<List<ItemCajaVista>> =
        ventasDao.observarItemsDeTransmision(transmisionId)

    override fun observarItemsDeCliente(clienteId: String): Flow<List<ItemCajaVista>> =
        ventasDao.observarItemsDeCliente(clienteId)

    override fun observarCajasAbiertas(): Flow<List<CajaAbierta>> = ventasDao.observarCajasAbiertas()

    override suspend fun apartar(solicitud: SolicitudApartado): String = db.withTransaction {
        guardia.exigir(Permiso.VENDER)
        val cliente = clienteDao.obtener(solicitud.clienteId)
        if (cliente == null || cliente.sync.deleted) throw ErrorDeNegocio("El cliente ya no existe.")
        ReglasVentas.validarApartado(solicitud, cliente.estado == EstadoCliente.BLOQUEADO)?.let { throw ErrorDeNegocio(it) }
        val stock = solicitud.varianteId?.let { inventarioDao.stockDe(it) }
        if (ReglasVentas.faltaStock(stock, solicitud.cantidad, solicitud.forzarSinStock)) throw ErrorSinStock(stock ?: 0)

        val ahora = sellos.ahora()
        val item = ItemCajaEntity(
            id = Ids.nuevo(),
            clienteId = cliente.id,
            numeroCaja = cliente.numeroCaja,
            productoId = solicitud.productoId,
            varianteId = solicitud.varianteId,
            descripcion = solicitud.descripcion.trim(),
            cantidad = solicitud.cantidad,
            precioUnitario = solicitud.precioUnitario,
            descuento = solicitud.descuento,
            transmisionId = solicitud.transmisionId,
            fechaApartado = ahora,
            sync = sellos.nuevo(),
        )
        ventasDao.insertarItem(item)
        val varianteId = solicitud.varianteId
        val productoId = solicitud.productoId
        if (varianteId != null && productoId != null) {
            inventarioDao.insertarMovimiento(
                MovimientoStockEntity(
                    id = Ids.nuevo(),
                    varianteId = varianteId,
                    productoId = productoId,
                    tipo = TipoMovimiento.APARTADO,
                    cantidad = -solicitud.cantidad,
                    referenciaId = item.id,
                    fecha = ahora,
                    sync = sellos.nuevo(),
                ),
            )
        }
        if (stock != null && stock < solicitud.cantidad) {
            auditor.registrar("APARTADO_SIN_STOCK", "items_caja", item.id, "Caja ${cliente.numeroCaja} · ${item.descripcion} (stock: $stock)")
        }
        item.id
    }

    override suspend fun cancelarApartado(itemId: String, motivo: String) {
        guardia.exigir(Permiso.CANCELAR_APARTADOS)
        db.withTransaction {
            val item = ventasDao.item(itemId) ?: throw ErrorDeNegocio("La prenda ya no está en la caja.")
            if (item.estado != EstadoItem.APARTADO) throw ErrorDeNegocio("Solo se pueden cancelar prendas apartadas.")
            val ahora = sellos.ahora()
            ventasDao.guardarItem(
                item.copy(
                    estado = EstadoItem.CANCELADO,
                    fechaCierre = ahora,
                    motivo = motivo.trim().ifBlank { null },
                    sync = sellos.modificado(item.sync),
                ),
            )
            devolverAlStock(item, TipoMovimiento.CANCELACION, ahora)
            auditor.registrar(
                "APARTADO_CANCELADO", "items_caja", itemId,
                "Caja ${item.numeroCaja} · ${item.descripcion}" + motivo.trim().takeIf { it.isNotEmpty() }?.let { " · $it" }.orEmpty(),
            )
        }
    }

    private suspend fun devolverAlStock(item: ItemCajaEntity, tipo: TipoMovimiento, ahora: Long) {
        val varianteId = item.varianteId ?: return
        val productoId = item.productoId ?: return
        inventarioDao.insertarMovimiento(
            MovimientoStockEntity(
                id = Ids.nuevo(),
                varianteId = varianteId,
                productoId = productoId,
                tipo = tipo,
                cantidad = item.cantidad,
                referenciaId = item.id,
                fecha = ahora,
                sync = sellos.nuevo(),
            ),
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Pagos
    // ---------------------------------------------------------------------------------------------

    override fun observarPagos(clienteId: String): Flow<List<PagoVista>> = ventasDao.observarPagos(clienteId)

    override fun observarDeudores(): Flow<List<Deudor>> = ventasDao.observarDeudores()

    override suspend fun registrarPago(
        clienteId: String,
        tipo: TipoPago,
        monto: Long,
        metodo: MetodoPago,
        referencia: String,
        nota: String,
    ): String {
        guardia.exigir(Permiso.REGISTRAR_PAGOS)
        ReglasVentas.validarPago(monto)?.let { throw ErrorDeNegocio(it) }
        val cliente = clienteDao.obtener(clienteId) ?: throw ErrorDeNegocio("El cliente ya no existe.")
        val pago = PagoEntity(
            id = Ids.nuevo(),
            clienteId = clienteId,
            numeroCaja = cliente.numeroCaja,
            tipo = tipo,
            monto = monto,
            metodo = metodo,
            fecha = sellos.ahora(),
            referencia = referencia.trim().ifBlank { null },
            nota = nota.trim().ifBlank { null },
            sync = sellos.nuevo(),
        )
        ventasDao.insertarPago(pago)
        if (tipo == TipoPago.REINTEGRO) {
            auditor.registrar("REINTEGRO", "pagos", pago.id, "Caja ${cliente.numeroCaja} · ${Dinero.formatear(monto)}")
        }
        return pago.id
    }

    override suspend fun anularPago(pagoId: String, motivo: String) {
        guardia.exigir(Permiso.ANULAR_PAGOS)
        if (motivo.isBlank()) throw ErrorDeNegocio("Escribí el motivo de la anulación.")
        val pago = ventasDao.pago(pagoId) ?: throw ErrorDeNegocio("El pago ya no existe.")
        if (pago.anulado) throw ErrorDeNegocio("Ese pago ya estaba anulado.")
        ventasDao.guardarPago(pago.copy(anulado = true, motivoAnulacion = motivo.trim(), sync = sellos.modificado(pago.sync)))
        auditor.registrar(
            "PAGO_ANULADO", "pagos", pagoId,
            "Caja ${pago.numeroCaja} · ${Dinero.formatear(pago.monto)} · ${motivo.trim()}",
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Entregas y devoluciones
    // ---------------------------------------------------------------------------------------------

    override fun observarEntregas(clienteId: String): Flow<List<EntregaVista>> = ventasDao.observarEntregas(clienteId)

    override suspend fun crearEntrega(clienteId: String, itemIds: List<String>, datos: DatosEntrega): String {
        guardia.exigir(Permiso.GESTIONAR_ENTREGAS)
        ReglasVentas.validarEntrega(itemIds.size, datos)?.let { throw ErrorDeNegocio(it) }
        return db.withTransaction {
            val cliente = clienteDao.obtener(clienteId) ?: throw ErrorDeNegocio("El cliente ya no existe.")
            val items = itemIds.distinct().map { id -> ventasDao.item(id) ?: throw ErrorDeNegocio("Una prenda ya no está en la caja.") }
            if (items.any { it.clienteId != clienteId || it.estado != EstadoItem.APARTADO }) {
                throw ErrorDeNegocio("Solo se pueden entregar prendas apartadas de este cliente.")
            }
            val ahora = sellos.ahora()
            val entrega = EntregaEntity(
                id = Ids.nuevo(),
                clienteId = clienteId,
                numeroCaja = cliente.numeroCaja,
                fecha = ahora,
                tipo = datos.tipo,
                costoEnvio = datos.costoEnvio,
                empresa = datos.empresa.trim().ifBlank { null },
                codigoSeguimiento = datos.codigoSeguimiento.trim().ifBlank { null },
                direccion = datos.direccion.trim().ifBlank { null },
                estado = ReglasVentas.estadoInicial(datos.tipo),
                nota = datos.nota.trim().ifBlank { null },
                sync = sellos.nuevo(),
            )
            ventasDao.insertarEntrega(entrega)
            ventasDao.guardarItems(
                items.map { item ->
                    item.copy(
                        estado = EstadoItem.ENTREGADO,
                        entregaId = entrega.id,
                        fechaCierre = ahora,
                        sync = sellos.modificado(item.sync),
                    )
                },
            )
            entrega.id
        }
    }

    override suspend fun marcarEntregada(entregaId: String) {
        guardia.exigir(Permiso.GESTIONAR_ENTREGAS)
        val entrega = ventasDao.entrega(entregaId) ?: throw ErrorDeNegocio("La entrega ya no existe.")
        if (entrega.estado == EstadoEntrega.ENTREGADA) return
        ventasDao.guardarEntrega(entrega.copy(estado = EstadoEntrega.ENTREGADA, sync = sellos.modificado(entrega.sync)))
    }

    override suspend fun registrarDevolucion(itemId: String, volverAlStock: Boolean, motivo: String) {
        guardia.exigir(Permiso.CANCELAR_APARTADOS)
        if (motivo.isBlank()) throw ErrorDeNegocio("Escribí el motivo de la devolución.")
        db.withTransaction {
            val item = ventasDao.item(itemId) ?: throw ErrorDeNegocio("La prenda ya no existe.")
            if (item.estado != EstadoItem.ENTREGADO) throw ErrorDeNegocio("Solo se pueden devolver prendas entregadas.")
            val ahora = sellos.ahora()
            ventasDao.guardarItem(
                item.copy(estado = EstadoItem.DEVUELTO, fechaCierre = ahora, motivo = motivo.trim(), sync = sellos.modificado(item.sync)),
            )
            if (volverAlStock) devolverAlStock(item, TipoMovimiento.DEVOLUCION, ahora)
            auditor.registrar(
                "DEVOLUCION", "items_caja", itemId,
                "Caja ${item.numeroCaja} · ${item.descripcion} · ${motivo.trim()}" + if (volverAlStock) " · vuelve al stock" else "",
            )
        }
    }
}
