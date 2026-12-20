package com.shalomstore.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ColoresDePrendaTest {

    @Test
    fun reconoceLosColoresDeLasPrendas() {
        assertEquals(0xFF141414, ColoresDePrenda.argb("Negro"))
        assertEquals(0xFF6E1E2B, ColoresDePrenda.argb("Bordó"))
        assertEquals(0xFF6E1E2B, ColoresDePrenda.argb("  BORDO "))
        assertEquals(0xFFC19A6B, ColoresDePrenda.argb("Camel"))
    }

    @Test
    fun entiendeNombresDeDosPalabras() {
        assertEquals(0xFF1F2A44, ColoresDePrenda.argb("Azul marino"))
        assertEquals(0xFF8FD3C7, ColoresDePrenda.argb("Verde agua"))
        // "Gris melange", "Negro mate": vale el color de la palabra que lo nombra.
        assertEquals(0xFF8E8E93, ColoresDePrenda.argb("Gris melange"))
        assertEquals(0xFF141414, ColoresDePrenda.argb("Negro mate"))
        assertEquals(0xFF1F2A44, ColoresDePrenda.argb("Campera azul marino oscuro"))
    }

    @Test
    fun loQueNoEsUnColorConocidoNoSeInventa() {
        assertNull(ColoresDePrenda.argb("Animal print"))
        assertNull(ColoresDePrenda.argb("Único"))
        assertNull(ColoresDePrenda.argb(""))
    }
}
