package com.shalomstore.app.core.util

object Telefonos {

    /**
     * Prepara un celular argentino para WhatsApp (formato internacional, sin "+").
     * "11 2345-6789", "011 15 2345-6789" o "+54 9 11 2345 6789" → "5491123456789".
     * Devuelve null si no se puede armar un número válido de 10 dígitos.
     */
    fun paraWhatsApp(texto: String?): String? {
        var digitos = texto?.filter { it.isDigit() }.orEmpty()
        if (digitos.startsWith("00")) digitos = digitos.drop(2)
        if (digitos.startsWith("54")) digitos = digitos.drop(2).removePrefix("9")
        digitos = digitos.removePrefix("0")
        if (digitos.length == 12) {
            // Saca el "15" de celular que va después del código de área (2, 3 o 4 dígitos).
            val posicion = listOf(2, 3, 4).firstOrNull { digitos.startsWith("15", it) }
            if (posicion != null) digitos = digitos.removeRange(posicion, posicion + 2)
        }
        return if (digitos.length == 10) "549$digitos" else null
    }
}
