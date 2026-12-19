package com.shalomstore.app.domain.reglas

import com.shalomstore.app.core.util.Textos
import com.shalomstore.app.domain.modelo.DatosCliente

object ReglasClientes {

    private val formatoTiktok = Regex("^@?[A-Za-z0-9._]{2,24}$")

    /** Devuelve el problema a corregir, o null si los datos están bien. */
    fun validar(datos: DatosCliente): String? = when {
        datos.nombre.isBlank() -> "Escribí el nombre del cliente."
        datos.nombre.trim().length > 60 -> "El nombre es muy largo (máximo 60 letras)."
        datos.usuarioTiktok.isNotBlank() && !formatoTiktok.matches(datos.usuarioTiktok.trim()) ->
            "El usuario de TikTok solo puede tener letras, números, puntos y guiones bajos."
        datos.telefono.isNotBlank() && datos.telefono.count { it.isDigit() } < 6 -> "Revisá el teléfono."
        else -> null
    }

    /** Texto sin tildes ni mayúsculas con nombre, apodo y usuario, para el buscador. */
    fun textoBusqueda(datos: DatosCliente): String =
        Textos.normalizar(listOf(datos.nombre, datos.apodo, Textos.usuarioTiktok(datos.usuarioTiktok)).joinToString(" "))
}
