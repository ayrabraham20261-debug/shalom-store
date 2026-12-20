package com.shalomstore.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertidoresTest {

    private val convertidores = Convertidores()

    @Test
    fun losTallesQueJuntaLaBaseVuelvenComoLista() {
        assertEquals(listOf("S", "M", "L"), convertidores.textoALista("S,M, L"))
        assertEquals(listOf("Gris melange"), convertidores.textoALista("Gris melange"))
        assertEquals(emptyList<String>(), convertidores.textoALista(null))
        assertEquals(emptyList<String>(), convertidores.textoALista(""))
        assertEquals("S,M,L", convertidores.listaATexto(listOf("S", "M", "L")))
    }
}
