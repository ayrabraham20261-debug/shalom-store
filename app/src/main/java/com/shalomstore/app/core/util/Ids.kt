package com.shalomstore.app.core.util

import java.util.UUID

object Ids {

    /** Identificador único creado en el celular (no necesita internet). */
    fun nuevo(): String = UUID.randomUUID().toString()

    /**
     * Identificador FIJO para una variante: el mismo producto + talle + color da el mismo id
     * en cualquier celular. Si dos celulares crean la misma variante sin internet, no se duplica.
     */
    fun variante(productoId: String, talle: String, color: String): String {
        val clave = listOf(productoId, Textos.normalizar(talle), Textos.normalizar(color))
            .joinToString("|")
        return UUID.nameUUIDFromBytes(clave.toByteArray(Charsets.UTF_8)).toString()
    }
}
