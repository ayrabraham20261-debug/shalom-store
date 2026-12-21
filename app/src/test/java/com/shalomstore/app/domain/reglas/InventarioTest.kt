package com.shalomstore.app.domain.reglas

import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.domain.modelo.DatosProducto
import com.shalomstore.app.domain.modelo.EstadoStock
import com.shalomstore.app.domain.modelo.VarianteConStock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InventarioTest {

    private fun datos(talles: List<String> = listOf("M"), colores: List<String> = emptyList(), precio: Long = 1_250_000) =
        DatosProducto("R12", "Remera", null, "", precio, null, null, talles, colores)

    @Test
    fun combinaTallesYColoresSinRepetir() {
        val combinaciones = ReglasInventario.combinaciones(listOf("S", "M", " m "), listOf("Negro", "negro", "Blanco"))
        assertEquals(listOf("S" to "Negro", "S" to "Blanco", "M" to "Negro", "M" to "Blanco"), combinaciones)
    }

    @Test
    fun sinTallesNiColoresEsUnaSolaVarianteUnica() {
        assertEquals(listOf("Único" to "Único"), ReglasInventario.combinaciones(emptyList(), emptyList()))
    }

    @Test
    fun ordenaLosTallesComoEnUnaTienda() {
        fun v(talle: String) = VarianteConStock(talle, "p", talle, "Negro", null, true, 0)
        val ordenados = ReglasInventario.ordenar(listOf(v("XL"), v("40"), v("S"), v("M"), v("38"), v("L"))).map { it.talle }
        assertEquals(listOf("S", "M", "L", "XL", "38", "40"), ordenados)
    }

    @Test
    fun validaLaPrenda() {
        assertNull(ReglasInventario.validar(datos()))
        assertNotNull(ReglasInventario.validar(datos(precio = 0)))
        assertNotNull(ReglasInventario.validar(datos().copy(codigo = " ")))
        assertNotNull(ReglasInventario.validar(datos().copy(nombre = "")))
    }

    @Test
    fun describeVariantesSinRepetirUnico() {
        assertEquals("Remera · M · Negro", ReglasInventario.descripcion("Remera", "M", "Negro"))
        assertEquals("Remera", ReglasInventario.descripcion("Remera", "Único", "Único"))
        assertEquals("M · Negro", ReglasInventario.textoVariante("M", "Negro"))
        assertEquals("Única", ReglasInventario.textoVariante("Único", "Único"))
    }

    @Test
    fun separaElNombreDeLaPrendaDelTalleYElColor() {
        assertEquals("Remera oversize" to "M · Negro", ReglasInventario.partesDescripcion("Remera oversize · M · Negro"))
        assertEquals("Sweater" to "Crudo", ReglasInventario.partesDescripcion("Sweater · Crudo"))
        // Prenda suelta escrita a mano: queda entera, sin segundo renglón.
        assertEquals("Campera de jean talle M" to null, ReglasInventario.partesDescripcion("Campera de jean talle M"))
        assertEquals("Remera" to null, ReglasInventario.partesDescripcion(" Remera · "))
    }

    @Test
    fun calculaMargenYSugiereCodigos() {
        assertEquals(40, ReglasInventario.margen(precio = 1_000_000, costo = 600_000))
        assertEquals("P007", ReglasInventario.sugerirCodigo(6))
    }

    @Test
    fun preparaMontosParaEditarYVuelveALeerlos() {
        assertEquals("1500,50", Dinero.paraEditar(150_050))
        assertEquals("1500", Dinero.paraEditar(150_000))
        assertEquals(150_050L, Dinero.parsear(Dinero.paraEditar(150_050)))
    }

    @Test
    fun eliminarUnaPrendaPideCerrarLasCajasYDejaElStockEnCero() {
        assertNull(ReglasInventario.motivoParaNoEliminar(0))
        assertNotNull(ReglasInventario.motivoParaNoEliminar(1))
        assertEquals(
            "Tiene 3 prendas apartadas en cajas. Entregalas o cancelalas antes de eliminarla.",
            ReglasInventario.motivoParaNoEliminar(3),
        )
        // Solo se ajustan los talles/colores que no están en cero; un stock negativo se corrige hacia arriba.
        assertEquals(
            mapOf("s-negro" to -5, "l-negro" to 2),
            ReglasInventario.ajustesParaEliminar(mapOf("s-negro" to 5, "m-negro" to 0, "l-negro" to -2)),
        )
        assertEquals(emptyMap<String, Int>(), ReglasInventario.ajustesParaEliminar(emptyMap()))
    }

    @Test
    fun ordenaLosTallesDeUnaPrendaSinRepetir() {
        assertEquals(listOf("S", "M", "L", "XL"), ReglasInventario.ordenarTalles(listOf("XL", "M", "S", "L", "m")))
        assertEquals(listOf("36", "38", "40", "42"), ReglasInventario.ordenarTalles(listOf("40", "36", "42", "38")))
        assertEquals(listOf("Único"), ReglasInventario.ordenarTalles(listOf("Único")))
        assertEquals(emptyList<String>(), ReglasInventario.ordenarTalles(listOf(" ", "")))
    }

    @Test
    fun avisaElEstadoDelStockDeCadaPrenda() {
        assertEquals(EstadoStock.DISPONIBLE, ReglasInventario.estadoStock(stockTotal = 9, variantesSinStock = 0, activo = true))
        assertEquals(EstadoStock.INCOMPLETA, ReglasInventario.estadoStock(stockTotal = 9, variantesSinStock = 1, activo = true))
        assertEquals(EstadoStock.ULTIMAS, ReglasInventario.estadoStock(stockTotal = 2, variantesSinStock = 0, activo = true))
        assertEquals(EstadoStock.ULTIMAS, ReglasInventario.estadoStock(stockTotal = 1, variantesSinStock = 3, activo = true))
        assertEquals(EstadoStock.AGOTADA, ReglasInventario.estadoStock(stockTotal = 0, variantesSinStock = 2, activo = true))
        assertEquals(EstadoStock.AGOTADA, ReglasInventario.estadoStock(stockTotal = -1, variantesSinStock = 1, activo = true))
        // Pausada manda: no se vende, aunque tenga stock.
        assertEquals(EstadoStock.PAUSADA, ReglasInventario.estadoStock(stockTotal = 0, variantesSinStock = 0, activo = false))
        assertTrue(ReglasInventario.tienePocoStock(EstadoStock.INCOMPLETA))
        assertTrue(ReglasInventario.tienePocoStock(EstadoStock.AGOTADA))
        assertFalse(ReglasInventario.tienePocoStock(EstadoStock.DISPONIBLE))
        assertFalse(ReglasInventario.tienePocoStock(EstadoStock.PAUSADA))
    }
}
