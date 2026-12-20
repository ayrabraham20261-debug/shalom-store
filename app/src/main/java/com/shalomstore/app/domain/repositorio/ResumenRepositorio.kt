package com.shalomstore.app.domain.repositorio

import com.shalomstore.app.domain.modelo.Actividad
import com.shalomstore.app.domain.modelo.ResumenTienda
import kotlinx.coroutines.flow.Flow

interface ResumenRepositorio {

    /** Se actualiza solo cada vez que cambia la base de datos del celular. */
    fun observarResumen(): Flow<ResumenTienda>

    /** Clientes distintos que compraron (prendas apartadas o entregadas) entre [desde] y [hasta] (sin incluir [hasta]). */
    fun observarClientesQueCompraron(desde: Long, hasta: Long): Flow<Int>

    /** Lo último que pasó: apartados (sin los cancelados), pagos no anulados y entregas, del más nuevo al más viejo. */
    fun observarActividadReciente(limite: Int): Flow<List<Actividad>>
}
