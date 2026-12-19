package com.shalomstore.app.data.copias

import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.TipoCopia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.time.ZoneOffset
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class FormatoCopiaTest {

    private val info = InfoCopia(
        formato = 1, versionBase = 1, fecha = 1_766_158_205_000, versionApp = "0.6.0",
        clientes = 12, productos = 30, prendas = 45, pagos = 20, fotos = 2,
    )

    private fun carpeta(): File = Files.createTempDirectory("copia").toFile()

    /** Cabecera SQLite en modo WAL (bytes 18 y 19 en 2), como la de la app en el celular. */
    private fun baseFalsa(dir: File): File = File(dir, "base.db").apply {
        writeBytes("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII) + ByteArray(300) { if (it == 2 || it == 3) 2 else (it % 7).toByte() })
    }

    private fun zip(destino: File, vararg entradas: Pair<String, String>) {
        ZipOutputStream(FileOutputStream(destino)).use { z ->
            entradas.forEach { (nombre, contenido) ->
                z.putNextEntry(ZipEntry(nombre))
                z.write(contenido.toByteArray())
                z.closeEntry()
            }
        }
    }

    private inline fun fallaConErrorDeNegocio(bloque: () -> Unit): String {
        try {
            bloque()
        } catch (e: ErrorDeNegocio) {
            return e.message.orEmpty()
        }
        throw AssertionError("Se esperaba un ErrorDeNegocio")
    }

    @Test
    fun nombreDeArchivoIndicaFechaYTipo() {
        val nombre = FormatoCopia.nombreArchivo(info.fecha, TipoCopia.AUTOMATICA, ZoneOffset.UTC)
        assertEquals("SHALOM-STORE_2025-12-19_15-30-05_auto.zip", nombre)
        TipoCopia.entries.forEach { tipo ->
            assertEquals(tipo, FormatoCopia.tipoDe(FormatoCopia.nombreArchivo(info.fecha, tipo)))
        }
    }

    @Test
    fun seBorranSoloLasCopiasViejasDeCadaTipo() {
        val copias = (1..9).map { "auto$it" + "_auto.zip" to it.toLong() } +
            (1..12).map { "manual$it.zip" to it.toLong() } +
            (1..4).map { "previa$it" + "_antes-de-restaurar.zip" to it.toLong() }
        val sobrantes = FormatoCopia.sobrantes(copias).toSet()
        assertEquals(
            setOf("auto1_auto.zip", "auto2_auto.zip", "manual1.zip", "manual2.zip", "previa1_antes-de-restaurar.zip"),
            sobrantes,
        )
    }

    @Test
    fun copiaSeEscribeLeeYExtraeCompleta() {
        val dir = carpeta()
        val base = baseFalsa(dir)
        val fotos = listOf(
            File(dir, "a1b2.jpg").apply { writeText("foto A") },
            File(dir, "c3d4.jpg").apply { writeText("foto B") },
            File(dir, ".oculta").apply { writeText("no va") },
        )
        val archivo = File(dir, "copia.zip")
        FormatoCopia.escribir(archivo, info, base, fotos)
        assertTrue(archivo.isFile)
        assertFalse(File(dir, "copia.zip.parcial").exists())

        assertEquals(info, FormatoCopia.leer(archivo, versionBaseActual = 1))

        val destino = File(dir, "extraida")
        FormatoCopia.extraer(archivo, destino)
        // La base sale igual, salvo la marca de WAL de la cabecera (queda en modo normal).
        val original = base.readBytes()
        val extraida = File(destino, FormatoCopia.ENTRADA_BASE).readBytes()
        assertEquals(2, original[18].toInt())
        assertEquals(1, extraida[18].toInt())
        assertEquals(1, extraida[19].toInt())
        assertTrue(original.copyOf().also { it[18] = 1; it[19] = 1 }.contentEquals(extraida))
        assertEquals("foto A", File(destino, "fotos/a1b2.jpg").readText())
        assertEquals("foto B", File(destino, "fotos/c3d4.jpg").readText())
        assertFalse(File(destino, "fotos/.oculta").exists())
        assertTrue(FormatoCopia.pareceSqlite(File(destino, FormatoCopia.ENTRADA_BASE)))
        dir.deleteRecursively()
    }

    @Test
    fun copiaDeUnaVersionMasNuevaSeRechaza() {
        val dir = carpeta()
        val archivo = File(dir, "nueva.zip")
        FormatoCopia.escribir(archivo, info.copy(versionBase = 2), baseFalsa(dir), emptyList())
        assertTrue(fallaConErrorDeNegocio { FormatoCopia.leer(archivo, versionBaseActual = 1) }.contains("más nueva"))
        // La misma copia sí se acepta en una app que ya tiene esa versión de base.
        assertEquals(2, FormatoCopia.leer(archivo, versionBaseActual = 2).versionBase)
        dir.deleteRecursively()
    }

    @Test
    fun archivosQueNoSonCopiasSeRechazan() {
        val dir = carpeta()
        val texto = File(dir, "nota.txt").apply { writeText("hola, esto no es un zip") }
        fallaConErrorDeNegocio { FormatoCopia.leer(texto, 1) }

        val sinInfo = File(dir, "sin-info.zip").also { zip(it, "shalom_store.db" to "x") }
        fallaConErrorDeNegocio { FormatoCopia.leer(sinInfo, 1) }

        val sinBase = File(dir, "sin-base.zip").also { zip(it, "info.properties" to "formato=1\nversionBase=1\nfecha=5\n") }
        assertTrue(fallaConErrorDeNegocio { FormatoCopia.leer(sinBase, 1) }.contains("base de datos"))

        val infoRota = File(dir, "info-rota.zip").also { zip(it, "info.properties" to "formato=uno\n", "shalom_store.db" to "x") }
        fallaConErrorDeNegocio { FormatoCopia.leer(infoRota, 1) }
        dir.deleteRecursively()
    }

    @Test
    fun alExtraerSeIgnoranRutasPeligrosas() {
        val dir = carpeta()
        val archivo = File(dir, "trampa.zip")
        zip(
            archivo,
            "../afuera.txt" to "malo",
            "fotos/../../afuera.jpg" to "malo",
            "fotos/sub/x.jpg" to "malo",
            "/absoluta.txt" to "malo",
            "fotos/..jpg" to "malo",
            "fotos/bien.jpg" to "bien",
        )
        val destino = File(dir, "destino")
        FormatoCopia.extraer(archivo, destino)
        assertEquals("bien", File(destino, "fotos/bien.jpg").readText())
        assertEquals(listOf("bien.jpg"), File(destino, "fotos").list()!!.toList())
        assertFalse(File(dir, "afuera.txt").exists())
        assertFalse(File(dir, "afuera.jpg").exists())
        assertEquals(listOf("fotos"), destino.list()!!.toList())
        dir.deleteRecursively()
    }

    @Test
    fun reconoceArchivosSqlite() {
        val dir = carpeta()
        assertTrue(FormatoCopia.pareceSqlite(baseFalsa(dir)))
        assertFalse(FormatoCopia.pareceSqlite(File(dir, "corto.db").apply { writeText("SQLite format 3") }))
        assertFalse(FormatoCopia.pareceSqlite(File(dir, "otro.db").apply { writeBytes(ByteArray(500)) }))
        assertFalse(FormatoCopia.pareceSqlite(File(dir, "no-existe.db")))
        dir.deleteRecursively()
    }
}
