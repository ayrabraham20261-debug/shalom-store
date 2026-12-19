package com.shalomstore.app.domain.modelo

/** Números generales de la tienda para la pantalla de inicio. */
data class ResumenTienda(
    val clientes: Int = 0,
    val productos: Int = 0,
    val apartados: Int = 0,
    val deudaTotalCentavos: Long = 0,
    val cajasAbiertas: Int = 0,
)
