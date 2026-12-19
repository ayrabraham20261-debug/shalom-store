package com.shalomstore.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvTest {

    @Test
    fun celdasSimplesQuedanIguales() {
        assertEquals("Remera", Csv.celda("Remera"))
        assertEquals("1500,50", Csv.celda("1500,50"))
    }

    @Test
    fun celdasConSeparadorComillasOSaltosVanEntreComillas() {
        assertEquals("\"Talle M; azul\"", Csv.celda("Talle M; azul"))
        assertEquals("\"Le dicen \"\"Pocha\"\"\"", Csv.celda("Le dicen \"Pocha\""))
        assertEquals("\"Calle 1\nDepto 2\"", Csv.celda("Calle 1\nDepto 2"))
        assertEquals("\" con espacio\"", Csv.celda(" con espacio"))
    }

    @Test
    fun planillaTieneMarcaUtf8EncabezadoYFilasConFinDeLineaDeWindows() {
        val texto = Csv.armar(listOf("Caja", "Nombre"), listOf(listOf("1", "Ana"), listOf("2", null)))
        assertTrue(texto.startsWith("\uFEFF"))
        assertEquals("Caja;Nombre\r\n1;Ana\r\n2;\r\n", texto.removePrefix("\uFEFF"))
    }
}
