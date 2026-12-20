package com.shalomstore.app.data.sync

import com.shalomstore.app.data.local.entidades.EstadoSync
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasSyncTest {

    private val clientes = TablaSync("clientes", TipoMezcla.ULTIMO_GANA)
    private val movimientos = TablaSync("movimientos_stock", TipoMezcla.SOLO_AGREGAR)
    private val prendas = TablaSync("items_caja", TipoMezcla.PRENDA)

    private fun fila(version: Long, actualizado: Long, hora: Long?, vararg datos: Pair<String, Any?>): Fila = mapOf(
        Columnas.ID to "x",
        Columnas.VERSION to version,
        Columnas.ACTUALIZADO to actualizado,
        Columnas.DISPOSITIVO to "celu",
        Columnas.BORRADO to 0L,
        Columnas.ESTADO_SYNC to EstadoSync.PENDIENTE.name,
        Columnas.HORA_SERVIDOR to hora,
    ) + datos

    @Test
    fun filaNuevaSeGuardaSinLosDatosLocales() {
        val mezcla = ReglasSync.mezclar(clientes, null, fila(1, 10, null, "nombre" to "Ana"))
        val guardar = mezcla.guardar!!
        assertFalse(Columnas.ESTADO_SYNC in guardar)
        assertFalse(Columnas.HORA_SERVIDOR in guardar)
        assertEquals("Ana", guardar["nombre"])
    }

    @Test
    fun siNadieLaCambioMientrasTantoElCambioAvanza() {
        val servidor = fila(5, 50, 900, "nombre" to "Ana")
        val local = fila(2, 20, 900, "nombre" to "Ana María")
        // Aunque la versión local sea menor, se hizo sobre la última versión del servidor (misma hora).
        assertEquals("Ana María", ReglasSync.mezclar(clientes, servidor, local).guardar!!["nombre"])
    }

    @Test
    fun cambiosConcurrentesGanaElDeMasCambiosYLuegoElMasReciente() {
        val servidor = fila(3, 50, 900, "nombre" to "Servidor")
        assertNull(ReglasSync.mezclar(clientes, servidor, fila(2, 99, 800, "nombre" to "Local")).guardar)
        val ganaLocal = ReglasSync.mezclar(clientes, servidor, fila(4, 10, 800, "nombre" to "Local")).guardar!!
        assertEquals("Local", ganaLocal["nombre"])
        assertEquals(5L, ganaLocal[Columnas.VERSION])
        assertEquals("Local", ReglasSync.mezclar(clientes, servidor, fila(3, 60, 800, "nombre" to "Local")).guardar!!["nombre"])
    }

    @Test
    fun unBorradoNoSeDeshace() {
        val servidor = fila(3, 50, 900, "nombre" to "Ana") + (Columnas.BORRADO to 1L)
        val local = fila(9, 99, 800, "nombre" to "Ana M.")
        val guardar = ReglasSync.mezclar(clientes, servidor, local).guardar!!
        assertEquals(1L, guardar[Columnas.BORRADO])
        assertEquals("Ana M.", guardar["nombre"])
    }

    @Test
    fun loQueSoloSeAgregaNoSeModifica() {
        assertNull(ReglasSync.mezclar(movimientos, fila(1, 1, 900, "cantidad" to -1L), fila(2, 2, 800, "cantidad" to -5L)).guardar)
    }

    @Test
    fun estadoDePrendaSoloAvanza() {
        val entregada = fila(2, 50, 900, "estado" to "ENTREGADO")
        val devuelta = fila(3, 60, 800, "estado" to "DEVUELTO", "motivo" to "Talle chico")
        val mezcla = ReglasSync.mezclar(prendas, entregada, devuelta).guardar!!
        assertEquals("DEVUELTO", mezcla["estado"])
        assertEquals("Talle chico", mezcla["motivo"])
        // Una vieja "apartada" no hace retroceder a una entregada.
        assertNull(ReglasSync.mezclar(prendas, entregada, fila(9, 99, 800, "estado" to "APARTADO")).guardar)
        // Entregada contra cancelada: conflicto.
        val conflicto = ReglasSync.mezclar(prendas, entregada, fila(2, 60, 800, "estado" to "CANCELADO"))
        assertTrue(conflicto.conflicto)
        assertNull(conflicto.guardar)
    }

    @Test
    fun alBajarNoSePisanCambiosPendientesNiConflictos() {
        val nueva = fila(3, 50, 900, "nombre" to "Nube") + (Columnas.ESTADO_SYNC to EstadoSync.SINCRONIZADO.name)
        assertEquals(AccionAlBajar.INSERTAR, ReglasSync.accionAlBajar(null, nueva))
        assertEquals(AccionAlBajar.NADA, ReglasSync.accionAlBajar(fila(2, 20, 800), nueva))
        assertEquals(AccionAlBajar.NADA, ReglasSync.accionAlBajar(fila(2, 20, 800) + (Columnas.ESTADO_SYNC to EstadoSync.CONFLICTO.name), nueva))
        val sincronizada = fila(2, 20, 800, "nombre" to "Viejo") + (Columnas.ESTADO_SYNC to EstadoSync.SINCRONIZADO.name)
        assertEquals(AccionAlBajar.ACTUALIZAR, ReglasSync.accionAlBajar(sincronizada, nueva))
        assertEquals(AccionAlBajar.NADA, ReglasSync.accionAlBajar(nueva, nueva))
    }

    @Test
    fun filaSeGuardaYSeLeeComoTextoSinPerderTipos() {
        val original = mapOf("id" to "x", "monto" to 150050L, "nota" to "Pagó \"todo\"", "foto" to null, "anulado" to 0L)
        assertEquals(original, JsonFila.desdeTexto(JsonFila.aTexto(original)))
    }
}
