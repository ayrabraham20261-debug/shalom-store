package com.shalomstore.app.core.util

import com.shalomstore.app.domain.modelo.Periodo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class TelefonosYFechasTest {

    private val zona: ZoneId = ZoneId.of("America/Argentina/Buenos_Aires")

    private fun ms(texto: String): Long = LocalDateTime.parse(texto).atZone(zona).toInstant().toEpochMilli()

    @Test
    fun preparaCelularesArgentinosParaWhatsApp() {
        assertEquals("5491123456789", Telefonos.paraWhatsApp("11 2345-6789"))
        assertEquals("5491123456789", Telefonos.paraWhatsApp("+54 9 11 2345 6789"))
        assertEquals("5491123456789", Telefonos.paraWhatsApp("011 15 2345-6789"))
        assertEquals("5493514567890", Telefonos.paraWhatsApp("0351 15 456-7890"))
        assertNull(Telefonos.paraWhatsApp("123"))
        assertNull(Telefonos.paraWhatsApp(null))
    }

    @Test
    fun calculaLosPeriodos() {
        val ahora = ms("2026-12-19T15:30:00") // sábado
        assertEquals(ms("2026-12-19T00:00:00") to ms("2026-12-20T00:00:00"), Periodo.HOY.rango(ahora, zona))
        assertEquals(ms("2026-12-14T00:00:00") to ms("2026-12-21T00:00:00"), Periodo.SEMANA.rango(ahora, zona))
        assertEquals(ms("2026-12-01T00:00:00") to ms("2027-01-01T00:00:00"), Periodo.MES.rango(ahora, zona))
        assertEquals(ms("2026-11-01T00:00:00") to ms("2026-12-01T00:00:00"), Periodo.MES_ANTERIOR.rango(ahora, zona))
    }

    @Test
    fun formateaFechas() {
        val momento = ms("2026-12-19T15:30:00")
        assertEquals("19/12/2026", Fechas.fecha(momento, zona))
        assertEquals("19/12/2026 15:30", Fechas.fechaHora(momento, zona))
        assertEquals("2026-12-19_15-30", Fechas.paraArchivo(momento, zona))
    }

    @Test
    fun diceHaceCuantoPasoAlgo() {
        val ahora = ms("2026-12-20T10:30:00")
        assertEquals("recién", Fechas.haceCuanto(ms("2026-12-20T10:29:40"), ahora, zona))
        assertEquals("recién", Fechas.haceCuanto(ms("2026-12-20T10:31:00"), ahora, zona)) // reloj adelantado
        assertEquals("hace 5 min", Fechas.haceCuanto(ms("2026-12-20T10:25:00"), ahora, zona))
        assertEquals("hace 59 min", Fechas.haceCuanto(ms("2026-12-20T09:31:00"), ahora, zona))
        assertEquals("hoy 08:15", Fechas.haceCuanto(ms("2026-12-20T08:15:00"), ahora, zona))
        assertEquals("ayer 23:50", Fechas.haceCuanto(ms("2026-12-19T23:50:00"), ahora, zona))
        assertEquals("12/12", Fechas.haceCuanto(ms("2026-12-12T18:00:00"), ahora, zona))
        assertEquals("30/12/2025", Fechas.haceCuanto(ms("2025-12-30T18:00:00"), ahora, zona))
    }
}
