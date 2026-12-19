package com.shalomstore.app.core.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Fechas {

    private val argentina: Locale = Locale.forLanguageTag("es-AR")
    private val formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy", argentina)
    private val formatoFechaHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", argentina)
    private val formatoHora = DateTimeFormatter.ofPattern("HH:mm", argentina)
    private val formatoArchivo = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm", argentina)

    fun fecha(ms: Long, zona: ZoneId = ZoneId.systemDefault()): String =
        formatoFecha.format(Instant.ofEpochMilli(ms).atZone(zona))

    fun fechaHora(ms: Long, zona: ZoneId = ZoneId.systemDefault()): String =
        formatoFechaHora.format(Instant.ofEpochMilli(ms).atZone(zona))

    fun hora(ms: Long, zona: ZoneId = ZoneId.systemDefault()): String =
        formatoHora.format(Instant.ofEpochMilli(ms).atZone(zona))

    /** Para nombres de archivo: 2026-12-19_15-30 */
    fun paraArchivo(ms: Long, zona: ZoneId = ZoneId.systemDefault()): String =
        formatoArchivo.format(Instant.ofEpochMilli(ms).atZone(zona))

    /** Días completos transcurridos entre dos momentos. */
    fun diasEntre(desde: Long, hasta: Long): Long = (hasta - desde) / MS_POR_DIA

    const val MS_POR_DIA: Long = 86_400_000L
}
