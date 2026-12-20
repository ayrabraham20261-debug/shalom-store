package com.shalomstore.app.domain.reglas

import com.shalomstore.app.domain.modelo.DatosGasto
import com.shalomstore.app.domain.modelo.EscalaGrafico
import com.shalomstore.app.domain.modelo.Periodo
import com.shalomstore.app.domain.modelo.PuntoVentas
import com.shalomstore.app.domain.modelo.ResumenPeriodo
import com.shalomstore.app.domain.modelo.VentaFechada
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

object ReglasFinanzas {

    fun validarGasto(datos: DatosGasto): String? = when {
        datos.descripcion.isBlank() -> "Escribí en qué se gastó."
        datos.monto <= 0 -> "Escribí el monto del gasto."
        datos.fecha <= 0 -> "Revisá la fecha."
        else -> null
    }

    /** Porcentaje de ganancia sobre lo vendido (null si no hubo ventas). */
    fun margenSobreVentas(resumen: ResumenPeriodo): Int? =
        if (resumen.ventas <= 0) null else ((resumen.ganancia() * 100) / resumen.ventas).toInt()

    /** Lo vendido que todavía no se cobró en el período (puede ser negativo si se cobraron deudas viejas). */
    fun pendienteDeCobro(resumen: ResumenPeriodo): Long = resumen.ventas - resumen.cobrado

    /** Medianoche de hace [dias] - 1 días: los últimos [dias] días contando hoy. */
    fun inicioUltimosDias(ahora: Long, dias: Int, zona: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(ahora).atZone(zona).toLocalDate()
            .minusDays((dias - 1).toLong())
            .atStartOfDay(zona).toInstant().toEpochMilli()

    /**
     * Rango y escala del gráfico de ventas para un período de los reportes.
     * "Todo" muestra los últimos 12 meses, mes por mes.
     */
    fun rangoGrafico(periodo: Periodo, ahora: Long, zona: ZoneId = ZoneId.systemDefault()): Triple<Long, Long, EscalaGrafico> {
        val (desde, hasta) = periodo.rango(ahora, zona)
        return when (periodo) {
            Periodo.HOY -> Triple(desde, hasta, EscalaGrafico.HORA)
            Periodo.SEMANA, Periodo.MES, Periodo.MES_ANTERIOR -> Triple(desde, hasta, EscalaGrafico.DIA)
            Periodo.TODO -> {
                val mes = Instant.ofEpochMilli(ahora).atZone(zona).toLocalDate().withDayOfMonth(1)
                Triple(
                    mes.minusMonths(11).atStartOfDay(zona).toInstant().toEpochMilli(),
                    mes.plusMonths(1).atStartOfDay(zona).toInstant().toEpochMilli(),
                    EscalaGrafico.MES,
                )
            }
        }
    }

    /**
     * Agrupa las ventas por hora, día o mes entre [desde] y [hasta].
     * Hay un punto por cada hora/día/mes aunque no se haya vendido nada (queda en cero).
     */
    fun serieVentas(
        ventas: List<VentaFechada>,
        desde: Long,
        hasta: Long,
        escala: EscalaGrafico,
        zona: ZoneId = ZoneId.systemDefault(),
    ): List<PuntoVentas> {
        if (hasta <= desde) return emptyList()
        val unidad = when (escala) {
            EscalaGrafico.HORA -> ChronoUnit.HOURS
            EscalaGrafico.DIA -> ChronoUnit.DAYS
            EscalaGrafico.MES -> ChronoUnit.MONTHS
        }
        fun truncar(ms: Long): LocalDateTime {
            val fecha = Instant.ofEpochMilli(ms).atZone(zona).toLocalDateTime()
            return when (escala) {
                EscalaGrafico.HORA -> fecha.truncatedTo(ChronoUnit.HOURS)
                EscalaGrafico.DIA -> fecha.truncatedTo(ChronoUnit.DAYS)
                EscalaGrafico.MES -> fecha.truncatedTo(ChronoUnit.DAYS).withDayOfMonth(1)
            }
        }
        val primero = truncar(desde)
        val cantidad = unidad.between(primero, truncar(hasta - 1)).toInt() + 1
        val totales = LongArray(cantidad)
        val prendas = IntArray(cantidad)
        for (venta in ventas) {
            if (venta.fecha < desde || venta.fecha >= hasta) continue
            val indice = unidad.between(primero, truncar(venta.fecha)).toInt()
            if (indice in 0 until cantidad) {
                totales[indice] += venta.monto
                prendas[indice] += venta.prendas
            }
        }
        return (0 until cantidad).map { i ->
            val inicio = ZonedDateTime.of(primero.plus(i.toLong(), unidad), zona).toInstant().toEpochMilli()
            PuntoVentas(inicio = inicio, total = totales[i], prendas = prendas[i])
        }
    }
}
