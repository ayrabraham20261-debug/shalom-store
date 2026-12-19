package com.shalomstore.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TextosEIdsTest {

    @Test
    fun normalizaParaBuscarSinTildesNiMayusculas() {
        assertEquals("remera rosa bebe", Textos.normalizar("  Remera   ROSA Bebé "))
    }

    @Test
    fun guardaElUsuarioDeTiktokSinArrobaYEnMinusculas() {
        assertEquals("maria.perez", Textos.usuarioTiktok(" @Maria.Perez "))
    }

    @Test
    fun laMismaVarianteDaElMismoIdEnCualquierCelular() {
        val a = Ids.variante("producto-1", "M", "Negro")
        val b = Ids.variante("producto-1", " m ", "NEGRO")
        val c = Ids.variante("producto-1", "L", "Negro")
        assertEquals(a, b)
        assertNotEquals(a, c)
    }

    @Test
    fun losIdsNuevosNoSeRepiten() {
        val ids = List(1_000) { Ids.nuevo() }.toSet()
        assertEquals(1_000, ids.size)
    }
}
