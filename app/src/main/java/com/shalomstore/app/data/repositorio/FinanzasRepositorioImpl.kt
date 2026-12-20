package com.shalomstore.app.data.repositorio

import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Ids
import com.shalomstore.app.data.local.dao.FinanzasDao
import com.shalomstore.app.data.local.entidades.GastoEntity
import com.shalomstore.app.data.servicios.Auditor
import com.shalomstore.app.data.servicios.Guardia
import com.shalomstore.app.data.servicios.Sellos
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.DatosGasto
import com.shalomstore.app.domain.modelo.GastoPorCategoria
import com.shalomstore.app.domain.modelo.GastoVista
import com.shalomstore.app.domain.modelo.ProductoVendido
import com.shalomstore.app.domain.modelo.ResumenPeriodo
import com.shalomstore.app.domain.modelo.TransmisionResumen
import com.shalomstore.app.domain.modelo.VarianteStockBajo
import com.shalomstore.app.domain.modelo.VentaFechada
import com.shalomstore.app.domain.reglas.ReglasFinanzas
import com.shalomstore.app.domain.repositorio.FinanzasRepositorio
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FinanzasRepositorioImpl @Inject constructor(
    private val guardia: Guardia,
    private val dao: FinanzasDao,
    private val sellos: Sellos,
    private val auditor: Auditor,
) : FinanzasRepositorio {

    override fun observarGastos(desde: Long, hasta: Long): Flow<List<GastoVista>> = dao.observarGastos(desde, hasta)

    override suspend fun guardarGasto(id: String?, datos: DatosGasto) {
        guardia.exigir(Permiso.GESTIONAR_GASTOS)
        ReglasFinanzas.validarGasto(datos)?.let { throw ErrorDeNegocio(it) }
        val actual = id?.let { dao.gasto(it) }
        dao.guardarGasto(
            GastoEntity(
                id = actual?.id ?: Ids.nuevo(),
                fecha = datos.fecha,
                categoria = datos.categoria,
                descripcion = datos.descripcion.trim(),
                monto = datos.monto,
                metodo = datos.metodo,
                comprobanteFotoId = actual?.comprobanteFotoId,
                sync = actual?.let { sellos.modificado(it.sync) } ?: sellos.nuevo(),
            ),
        )
    }

    override suspend fun borrarGasto(id: String) {
        guardia.exigir(Permiso.GESTIONAR_GASTOS)
        val actual = dao.gasto(id) ?: throw ErrorDeNegocio("El gasto ya no existe.")
        dao.guardarGasto(actual.copy(sync = sellos.borrado(actual.sync)))
        auditor.registrar("GASTO_BORRADO", "gastos", id, "${actual.descripcion} · ${Dinero.formatear(actual.monto)}")
    }

    override fun observarResumen(desde: Long, hasta: Long): Flow<ResumenPeriodo> = dao.observarResumen(desde, hasta)

    override fun observarVentasFechadas(desde: Long, hasta: Long): Flow<List<VentaFechada>> =
        dao.observarVentasFechadas(desde, hasta)

    override fun observarTopProductos(desde: Long, hasta: Long): Flow<List<ProductoVendido>> = dao.observarTopProductos(desde, hasta)

    override fun observarGastosPorCategoria(desde: Long, hasta: Long): Flow<List<GastoPorCategoria>> =
        dao.observarGastosPorCategoria(desde, hasta)

    override fun observarLives(desde: Long, hasta: Long): Flow<List<TransmisionResumen>> = dao.observarLives(desde, hasta)

    override fun observarStockBajo(umbral: Int): Flow<List<VarianteStockBajo>> = dao.observarStockBajo(umbral)
}
