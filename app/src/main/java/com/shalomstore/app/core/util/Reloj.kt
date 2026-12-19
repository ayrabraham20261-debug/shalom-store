package com.shalomstore.app.core.util

/** Hora actual en milisegundos. Es una interfaz para poder probar la lógica con horas fijas. */
fun interface Reloj {
    fun ahora(): Long
}
