package com.shalomstore.app.data.repositorio

import com.shalomstore.app.core.modelo.MetodoPago
import com.shalomstore.app.core.modelo.TipoEntrega
import com.shalomstore.app.data.local.dao.FilaActividad
import com.shalomstore.app.data.local.dao.ResumenDao
import com.shalomstore.app.domain.modelo.Actividad
import com.shalomstore.app.domain.modelo.ResumenTienda
import com.shalomstore.app.domain.modelo.TipoActividad
import com.shalomstore.app.domain.repositorio.ResumenRepositorio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ResumenRepositorioImpl @Inject constructor(
    private val dao: ResumenDao,
) : ResumenRepositorio {

    override fun observarResumen(): Flow<ResumenTienda> = combine(
        dao.observarCantidadClientes(),
        dao.observarCantidadProductos(),
        dao.observarCantidadApartados(),
        dao.observarDeudaTotal(),
        dao.observarCajasAbiertas(),
    ) { clientes, productos, apartados, deuda, cajas ->
        ResumenTienda(
            clientes = clientes,
            productos = productos,
            apartados = apartados,
            deudaTotalCentavos = deuda,
            cajasAbiertas = cajas,
        )
    }

    override fun observarClientesQueCompraron(desde: Long, hasta: Long): Flow<Int> =
        dao.observarClientesQueCompraron(desde, hasta)

    override fun observarActividadReciente(limite: Int): Flow<List<Actividad>> =
        dao.observarActividad(limite).map { filas -> filas.mapNotNull(::aActividad) }

    companion object {
        /** Traduce un renglón de la base: los tipos y medios se guardan por nombre y se muestran con su etiqueta. */
        internal fun aActividad(fila: FilaActividad): Actividad? {
            val tipo = TipoActividad.entries.firstOrNull { it.name == fila.tipo } ?: return null
            val detalle = when (tipo) {
                TipoActividad.APARTADO -> fila.detalle
                TipoActividad.PAGO, TipoActividad.REINTEGRO -> MetodoPago.entries.firstOrNull { it.name == fila.detalle }?.etiqueta
                TipoActividad.ENTREGA -> TipoEntrega.entries.firstOrNull { it.name == fila.detalle }?.etiqueta
            }
            return Actividad(
                tipo = tipo,
                fecha = fila.fecha,
                clienteId = fila.clienteId,
                numeroCaja = fila.numeroCaja,
                cliente = fila.cliente?.takeIf { it.isNotBlank() } ?: "Caja ${fila.numeroCaja}",
                detalle = detalle.orEmpty(),
                monto = fila.monto,
            )
        }
    }
}
