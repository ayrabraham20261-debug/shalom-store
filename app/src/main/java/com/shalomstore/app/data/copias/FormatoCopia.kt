package com.shalomstore.app.data.copias

import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.TipoCopia
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Datos que van dentro de cada copia, en "info.properties". */
data class InfoCopia(
    /** Versión del formato del archivo de copia (no de la app). */
    val formato: Int,
    /** Versión de la base de datos con la que se hizo la copia. */
    val versionBase: Int,
    val fecha: Long,
    val versionApp: String,
    val clientes: Int,
    val productos: Int,
    val prendas: Int,
    val pagos: Int,
    val fotos: Int,
)

/**
 * Formato del archivo de copia de seguridad (un .zip):
 *  - info.properties: qué contiene y con qué versión se hizo.
 *  - shalom_store.db: la base de datos completa (todas las tablas).
 *  - fotos/…: las fotos de clientes y prendas.
 *
 * Es Kotlin puro (sin Android) para poder probarlo con pruebas automáticas.
 */
object FormatoCopia {

    const val FORMATO = 1
    const val ENTRADA_INFO = "info.properties"
    const val ENTRADA_BASE = "shalom_store.db"
    const val CARPETA_FOTOS = "fotos"

    private const val SUFIJO_AUTOMATICA = "_auto"
    private const val SUFIJO_PREVIA = "_antes-de-restaurar"

    /** Cuántas copias de cada tipo se guardan en el celular (cada copia lleva las fotos). */
    val CONSERVAR = mapOf(
        TipoCopia.AUTOMATICA to 7,
        TipoCopia.MANUAL to 10,
        TipoCopia.PREVIA_A_RESTAURAR to 3,
    )

    private val formatoNombre = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
    private val nombreFotoValido = Regex("[A-Za-z0-9_-][A-Za-z0-9._-]*")

    fun nombreArchivo(fecha: Long, tipo: TipoCopia, zona: ZoneId = ZoneId.systemDefault()): String {
        val sufijo = when (tipo) {
            TipoCopia.MANUAL -> ""
            TipoCopia.AUTOMATICA -> SUFIJO_AUTOMATICA
            TipoCopia.PREVIA_A_RESTAURAR -> SUFIJO_PREVIA
        }
        return "SHALOM-STORE_${formatoNombre.format(Instant.ofEpochMilli(fecha).atZone(zona))}$sufijo.zip"
    }

    fun tipoDe(nombreArchivo: String): TipoCopia = when {
        nombreArchivo.contains(SUFIJO_AUTOMATICA) -> TipoCopia.AUTOMATICA
        nombreArchivo.contains(SUFIJO_PREVIA) -> TipoCopia.PREVIA_A_RESTAURAR
        else -> TipoCopia.MANUAL
    }

    /** De una lista de copias (nombre, fecha), devuelve las que sobran según [CONSERVAR]. */
    fun sobrantes(copias: List<Pair<String, Long>>): List<String> =
        copias.groupBy { tipoDe(it.first) }.flatMap { (tipo, lista) ->
            lista.sortedByDescending { it.second }.drop(CONSERVAR.getValue(tipo)).map { it.first }
        }

    /** Escribe la copia. Primero en un archivo aparte, así nunca queda una copia a medio hacer. */
    fun escribir(destino: File, info: InfoCopia, base: File, fotos: List<File>) {
        val parcial = File(destino.path + ".parcial")
        try {
            ZipOutputStream(FileOutputStream(parcial)).use { zip ->
                zip.putNextEntry(ZipEntry(ENTRADA_INFO))
                val texto = OutputStreamWriter(zip, Charsets.UTF_8)
                aPropiedades(info).store(texto, "SHALOM STORE - copia de seguridad")
                texto.flush()
                zip.closeEntry()

                zip.putNextEntry(ZipEntry(ENTRADA_BASE))
                copiarBase(base, zip)
                zip.closeEntry()

                fotos.filter { it.isFile && nombreFotoValido.matches(it.name) }.forEach { foto ->
                    zip.putNextEntry(ZipEntry("$CARPETA_FOTOS/${foto.name}"))
                    foto.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
            if (!parcial.renameTo(destino)) {
                parcial.copyTo(destino, overwrite = true)
                parcial.delete()
            }
        } catch (e: Exception) {
            parcial.delete()
            throw e
        }
    }

    /** Lee y valida una copia: que sea de SHALOM STORE, esté completa y sea compatible con esta versión. */
    fun leer(archivo: File, versionBaseActual: Int): InfoCopia {
        var propiedades: Properties? = null
        var tieneBase = false
        try {
            ZipInputStream(archivo.inputStream().buffered()).use { zip ->
                generateSequence { zip.nextEntry }.forEach { entrada ->
                    when (entrada.name) {
                        ENTRADA_INFO -> propiedades = Properties().apply { load(InputStreamReader(zip, Charsets.UTF_8)) }
                        ENTRADA_BASE -> tieneBase = true
                    }
                }
            }
        } catch (e: Exception) {
            throw ErrorDeNegocio("El archivo no es una copia de SHALOM STORE válida.")
        }
        val datos = propiedades ?: throw ErrorDeNegocio("El archivo no es una copia de SHALOM STORE.")
        val info = desdePropiedades(datos) ?: throw ErrorDeNegocio("La copia está dañada: le falta información.")
        if (!tieneBase) throw ErrorDeNegocio("La copia está incompleta: no tiene la base de datos.")
        if (info.formato > FORMATO || info.versionBase > versionBaseActual) {
            throw ErrorDeNegocio("La copia es de una versión más nueva de la app. Actualizá la app y probá de nuevo.")
        }
        return info
    }

    /**
     * Extrae la base de datos y las fotos en [destino]. Ignora cualquier otra cosa
     * y cualquier nombre raro, así un archivo armado a propósito no puede escribir fuera de esa carpeta.
     */
    fun extraer(archivo: File, destino: File) {
        destino.mkdirs()
        ZipInputStream(archivo.inputStream().buffered()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entrada ->
                val salida = when {
                    entrada.isDirectory -> null
                    entrada.name == ENTRADA_BASE -> File(destino, ENTRADA_BASE)
                    entrada.name.startsWith("$CARPETA_FOTOS/") -> {
                        val nombre = entrada.name.removePrefix("$CARPETA_FOTOS/")
                        if (nombreFotoValido.matches(nombre)) File(File(destino, CARPETA_FOTOS).apply { mkdirs() }, nombre) else null
                    }
                    else -> null
                }
                if (salida != null) FileOutputStream(salida).use { zip.copyTo(it) }
            }
        }
    }

    /**
     * Copia la base marcándola como "sin WAL" (bytes 18 y 19 de la cabecera en 1), así el archivo
     * se puede abrir solo, sin los archivos -wal/-shm. Al abrirla, la app vuelve a activar WAL.
     */
    private fun copiarBase(base: File, salida: OutputStream) {
        base.inputStream().use { entrada ->
            val cabecera = ByteArray(100)
            var leidos = 0
            while (leidos < cabecera.size) {
                val n = entrada.read(cabecera, leidos, cabecera.size - leidos)
                if (n < 0) break
                leidos += n
            }
            if (leidos == cabecera.size && String(cabecera, 0, 15, Charsets.US_ASCII) == "SQLite format 3") {
                cabecera[18] = 1
                cabecera[19] = 1
            }
            salida.write(cabecera, 0, leidos)
            entrada.copyTo(salida)
        }
    }

    /** True si el archivo empieza como una base de datos SQLite. */
    fun pareceSqlite(archivo: File): Boolean {
        if (!archivo.isFile || archivo.length() < 100) return false
        val cabecera = ByteArray(16)
        archivo.inputStream().use { it.read(cabecera) }
        return String(cabecera, Charsets.US_ASCII).startsWith("SQLite format 3")
    }

    private fun aPropiedades(info: InfoCopia) = Properties().apply {
        setProperty("formato", info.formato.toString())
        setProperty("versionBase", info.versionBase.toString())
        setProperty("fecha", info.fecha.toString())
        setProperty("versionApp", info.versionApp)
        setProperty("clientes", info.clientes.toString())
        setProperty("productos", info.productos.toString())
        setProperty("prendas", info.prendas.toString())
        setProperty("pagos", info.pagos.toString())
        setProperty("fotos", info.fotos.toString())
    }

    private fun desdePropiedades(p: Properties): InfoCopia? {
        fun entero(clave: String): Int? = p.getProperty(clave)?.trim()?.toIntOrNull()
        return InfoCopia(
            formato = entero("formato") ?: return null,
            versionBase = entero("versionBase") ?: return null,
            fecha = p.getProperty("fecha")?.trim()?.toLongOrNull() ?: return null,
            versionApp = p.getProperty("versionApp").orEmpty(),
            clientes = entero("clientes") ?: 0,
            productos = entero("productos") ?: 0,
            prendas = entero("prendas") ?: 0,
            pagos = entero("pagos") ?: 0,
            fotos = entero("fotos") ?: 0,
        )
    }
}
