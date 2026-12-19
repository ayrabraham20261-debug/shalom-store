package com.shalomstore.app.domain

/** Error esperable con un mensaje claro para mostrarle a la persona (ej.: "Ese número de caja ya existe"). */
open class ErrorDeNegocio(mensaje: String) : Exception(mensaje)

/** No alcanza el stock para apartar. La pantalla puede preguntar si se aparta igual. */
class ErrorSinStock(val disponible: Int) : ErrorDeNegocio(
    if (disponible <= 0) "No queda stock de esa prenda." else "Solo quedan $disponible de esa prenda.",
)
