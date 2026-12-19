package com.shalomstore.app.core.util

/**
 * Arma planillas CSV que se abren bien en Excel en español (separador ";")
 * y en Google Sheets. Incluye la marca UTF-8 para que se vean las tildes.
 */
object Csv {

    const val SEPARADOR = ';'
    private const val MARCA_UTF8 = "\uFEFF"

    fun armar(encabezados: List<String>, filas: List<List<String?>>): String = buildString {
        append(MARCA_UTF8)
        append(encabezados.joinToString(SEPARADOR.toString()) { celda(it) })
        append("\r\n")
        filas.forEach { fila ->
            append(fila.joinToString(SEPARADOR.toString()) { celda(it.orEmpty()) })
            append("\r\n")
        }
    }

    /** Pone comillas si hace falta y duplica las comillas internas. */
    fun celda(texto: String): String {
        val necesitaComillas = texto.any { it == SEPARADOR || it == '"' || it == '\n' || it == '\r' } ||
            texto.startsWith(" ") || texto.endsWith(" ")
        return if (necesitaComillas) "\"" + texto.replace("\"", "\"\"") + "\"" else texto
    }
}
