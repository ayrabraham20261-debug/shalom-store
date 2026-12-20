package com.shalomstore.app.domain.reglas

import com.shalomstore.app.core.modelo.CategoriaGasto
import com.shalomstore.app.core.modelo.MetodoPago
import com.shalomstore.app.domain.modelo.DatosGasto
import com.shalomstore.app.domain.modelo.EscalaGrafico
import com.shalomstore.app.domain.modelo.Periodo
import com.shalomstore.app.domain.modelo.ResumenPeriodo
import com.shalomstore.app.domain.modelo.VentaFechada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class FinanzasTest {

    @Test
    fun calculaGananciaYMargen() {
        val resumen = ResumenPeriodo(ventas = 1_400_000, prendas = 4, cobrado = 450_000, gastos = 200_000, costoVendido = 350_000)
        assertEquals(850_000L, resumen.ganancia())
        assertEquals(60, ReglasFinanzas.margenSobreVentas(resumen))
        assertEquals(950_000L, ReglasFinanzas.pendienteDeCobro(resumen))
        assertNull(ReglasFinanzas.margenSobreVentas(ResumenPeriodo()))
    }

    @Test
    fun validaLosGastos() {
        val gasto = DatosGasto(fecha = 1, categoria = CategoriaGasto.ENVIOS, descripcion = "Correo", monto = 150_000, metodo = MetodoPago.EFECTIVO)
        assertNull(ReglasFinanzas.validarGasto(gasto))
        assertNotNull(ReglasFinanzas.validarGasto(gasto.copy(descripcion = " ")))
        assertNotNull(ReglasFinanzas.validarGasto(gasto.copy(monto = 0)))
    }

    private val zona: ZoneId = ZoneId.of("America/Argentina/Buenos_Aires")

    private fun ms(anio: Int, mes: Int, dia: Int, hora: Int = 0, minuto: Int = 0): Long =
        LocalDateTime.of(anio, mes, dia, hora, minuto).atZone(zona).toInstant().toEpochMilli()

    @Test
    fun agrupaLasVentasPorDiaConCeros() {
        val desde = ReglasFinanzas.inicioUltimosDias(ms(2026, 12, 19, 15, 30), 7, zona)
        assertEquals(ms(2026, 12, 13), desde)
        val ventas = listOf(
            VentaFechada(ms(2026, 12, 13, 21, 10), 4_500_000, 1),
            VentaFechada(ms(2026, 12, 13, 23, 59), 1_000_000, 2),
            VentaFechada(ms(2026, 12, 19, 0, 0), 700_000, 1),
            VentaFechada(ms(2026, 12, 12, 23, 59), 9_999_999, 9), // antes del rango: no cuenta
            VentaFechada(ms(2026, 12, 20, 0, 0), 9_999_999, 9), // después del rango: no cuenta
        )
        val serie = ReglasFinanzas.serieVentas(ventas, desde, ms(2026, 12, 20), EscalaGrafico.DIA, zona)
        assertEquals(7, serie.size)
        assertEquals(listOf(5_500_000L, 0, 0, 0, 0, 0, 700_000), serie.map { it.total })
        assertEquals(3, serie.first().prendas)
        assertEquals(ms(2026, 12, 19), serie.last().inicio)
    }

    @Test
    fun agrupaPorHoraYPorMes() {
        val (desdeHoy, hastaHoy, escalaHoy) = ReglasFinanzas.rangoGrafico(Periodo.HOY, ms(2026, 12, 19, 22, 0), zona)
        assertEquals(EscalaGrafico.HORA, escalaHoy)
        val porHora = ReglasFinanzas.serieVentas(
            listOf(VentaFechada(ms(2026, 12, 19, 21, 5), 100, 1), VentaFechada(ms(2026, 12, 19, 21, 55), 50, 1)),
            desdeHoy, hastaHoy, escalaHoy, zona,
        )
        assertEquals(24, porHora.size)
        assertEquals(150L, porHora[21].total)

        val (desdeTodo, hastaTodo, escalaTodo) = ReglasFinanzas.rangoGrafico(Periodo.TODO, ms(2026, 12, 19), zona)
        assertEquals(EscalaGrafico.MES, escalaTodo)
        assertEquals(ms(2026, 1, 1), desdeTodo)
        assertEquals(ms(2027, 1, 1), hastaTodo)
        val porMes = ReglasFinanzas.serieVentas(
            listOf(VentaFechada(ms(2026, 2, 28, 23, 0), 300, 1), VentaFechada(ms(2026, 12, 1), 200, 2)),
            desdeTodo, hastaTodo, escalaTodo, zona,
        )
        assertEquals(12, porMes.size)
        assertEquals(300L, porMes[1].total)
        assertEquals(200L, porMes[11].total)
        assertEquals(ms(2026, 12, 1), porMes[11].inicio)
    }
}
