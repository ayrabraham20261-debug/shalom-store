package com.shalomstore.app.domain.modelo

/** Números generales de la tienda para la pantalla de inicio. */
data class ResumenTienda(
    val clientes: Int = 0,
    val productos: Int = 0,
    val apartados: Int = 0,
    val deudaTotalCentavos: Long = 0,
    val cajasAbiertas: Int = 0,
)

/** Qué pasó, para la "Actividad reciente" del inicio. */
enum class TipoActividad { APARTADO, PAGO, REINTEGRO, ENTREGA }

/** Algo que pasó en la tienda: un apartado, un pago, un reintegro o una entrega. */
data class Actividad(
    val tipo: TipoActividad,
    val fecha: Long,
    val clienteId: String,
    val numeroCaja: Int,
    val cliente: String,
    /** Apartado: la prenda. Pago o reintegro: el medio. Entrega: retira, envío o punto de encuentro. */
    val detalle: String,
    /** Centavos (0 en las entregas). */
    val monto: Long,
)
