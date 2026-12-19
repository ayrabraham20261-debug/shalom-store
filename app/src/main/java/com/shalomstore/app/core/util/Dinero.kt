package com.shalomstore.app.core.util

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/**
 * Todo el dinero de la app se maneja en CENTAVOS con Long (nunca Double):
 * $ 1.500,50 se guarda como 150050. Así no hay errores de redondeo en saldos y deudas.
 */
object Dinero {

    private val argentina: Locale = Locale.forLanguageTag("es-AR")

    /** 150050 → "$ 1.500,50" */
    fun formatear(centavos: Long): String =
        NumberFormat.getCurrencyInstance(argentina).format(BigDecimal.valueOf(centavos, 2))

    /** 150050 → "1500,50" y 150000 → "1500" (para precargar un campo editable). */
    fun paraEditar(centavos: Long): String {
        val pesos = centavos / 100
        val resto = kotlin.math.abs(centavos % 100)
        return if (resto == 0L) "$pesos" else "$pesos," + resto.toString().padStart(2, '0')
    }

    /**
     * Convierte lo que escribe una persona a centavos. Entiende el formato argentino:
     * "1500", "1.500", "1.500,50", "1500,5", "$ 2.300" y también "12.5".
     * Devuelve null si el texto no es un monto válido.
     */
    fun parsear(texto: String): Long? {
        val limpio = texto.filterNot { it == '$' || it.isWhitespace() }
        if (limpio.isEmpty()) return null

        val (entera, decimales) = when {
            limpio.count { it == ',' } > 1 -> return null
            ',' in limpio -> {
                val partes = limpio.split(',')
                partes[0].replace(".", "") to partes[1]
            }
            '.' in limpio -> {
                val grupos = limpio.split('.')
                when {
                    // "1.500" o "1.234.567": los puntos separan miles.
                    grupos.drop(1).all { it.length == 3 } -> grupos.joinToString("") to ""
                    // "12.5" o "12.50": un solo punto seguido de 1 o 2 decimales.
                    grupos.size == 2 && grupos[1].length in 1..2 -> grupos[0] to grupos[1]
                    else -> return null
                }
            }
            else -> limpio to ""
        }

        if (entera.isEmpty() || entera.any { !it.isDigit() }) return null
        if (decimales.length > 2 || decimales.any { !it.isDigit() }) return null
        return (entera + decimales.padEnd(2, '0')).toLongOrNull()
    }
}
