package com.shalomstore.app.domain.reglas

import com.shalomstore.app.core.modelo.CategoriaGasto
import com.shalomstore.app.core.modelo.MetodoPago
import com.shalomstore.app.domain.modelo.DatosGasto
import com.shalomstore.app.domain.modelo.ResumenPeriodo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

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
}
