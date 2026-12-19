package com.shalomstore.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DineroTest {

    @Test
    fun entiendeElFormatoArgentino() {
        assertEquals(150_000L, Dinero.parsear("1500"))
        assertEquals(150_000L, Dinero.parsear("1.500"))
        assertEquals(150_050L, Dinero.parsear("1.500,50"))
        assertEquals(150_050L, Dinero.parsear("1500,5"))
        assertEquals(230_000L, Dinero.parsear("$ 2.300"))
        assertEquals(123_456_700L, Dinero.parsear("1.234.567"))
        assertEquals(99L, Dinero.parsear("0,99"))
        assertEquals(1_250L, Dinero.parsear("12.5"))
    }

    @Test
    fun rechazaMontosInvalidos() {
        assertNull(Dinero.parsear(""))
        assertNull(Dinero.parsear("abc"))
        assertNull(Dinero.parsear("1,234,5"))
        assertNull(Dinero.parsear("1.2345"))
        assertNull(Dinero.parsear("-500"))
    }

    @Test
    fun formateaConSeparadoresArgentinos() {
        val texto = Dinero.formatear(150_050L)
        assertTrue("Formato inesperado: $texto", texto.contains("1.500,50"))
    }
}
