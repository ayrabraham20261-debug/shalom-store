package com.shalomstore.app.data.copias

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.core.content.FileProvider
import com.shalomstore.app.BuildConfig
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.core.util.Reloj
import com.shalomstore.app.data.local.ShalomDatabase
import com.shalomstore.app.data.local.dao.ExportacionDao
import com.shalomstore.app.data.servicios.Auditor
import com.shalomstore.app.data.servicios.Guardia
import com.shalomstore.app.data.servicios.carpetaFotos
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.CopiaInfo
import com.shalomstore.app.domain.modelo.ResumenCopia
import com.shalomstore.app.domain.modelo.TipoCopia
import com.shalomstore.app.domain.repositorio.CopiasRepositorio
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Copias de seguridad: un .zip con el archivo de la base de datos (con todas las tablas),
 * las fotos y un info.properties (ver [FormatoCopia]). Restaurar reemplaza todo y reinicia la app.
 */
@Singleton
class GestorCopias @Inject constructor(
    @ApplicationContext private val contexto: Context,
    private val db: ShalomDatabase,
    private val exportacionDao: ExportacionDao,
    private val reloj: Reloj,
    private val auditor: Auditor,
    private val guardia: Guardia,
) : CopiasRepositorio {

    private val candado = Mutex()
    private val copias = MutableStateFlow<List<CopiaInfo>>(emptyList())

    private val carpeta: File get() = File(contexto.filesDir, CARPETA).apply { mkdirs() }
    private val marcaRestauracion: File get() = File(contexto.filesDir, "restauracion_pendiente.txt")

    override fun observarCopias(): Flow<List<CopiaInfo>> {
        if (copias.value.isEmpty()) refrescar()
        return copias.asStateFlow()
    }

    override suspend fun crearCopia(automatica: Boolean): CopiaInfo = withContext(Dispatchers.IO) {
        // La copia automática la hace la app sola, sin importar quién esté usando el celular.
        if (!automatica) guardia.exigir(Permiso.HACER_COPIAS)
        candado.withLock { crearSinBloquear(if (automatica) TipoCopia.AUTOMATICA else TipoCopia.MANUAL) }
    }

    private suspend fun crearSinBloquear(tipo: TipoCopia): CopiaInfo {
        // Pasa al archivo principal todo lo que SQLite tenga pendiente, así la copia queda completa.
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        val conteos = exportacionDao.conteos()
        val ahora = reloj.ahora()
        val fotos = carpetaFotos(contexto).listFiles().orEmpty().filter { it.isFile }
        val info = InfoCopia(
            formato = FormatoCopia.FORMATO,
            versionBase = ShalomDatabase.VERSION,
            fecha = ahora,
            versionApp = BuildConfig.VERSION_NAME,
            clientes = conteos.clientes,
            productos = conteos.productos,
            prendas = conteos.prendas,
            pagos = conteos.pagos,
            fotos = fotos.size,
        )
        val destino = File(carpeta, FormatoCopia.nombreArchivo(ahora, tipo))
        FormatoCopia.escribir(destino, info, contexto.getDatabasePath(ShalomDatabase.NOMBRE_ARCHIVO), fotos)
        // Borra las copias viejas para no llenar el celular.
        val existentes = carpeta.listFiles().orEmpty().filter { it.isFile && it.name.endsWith(".zip") }
        FormatoCopia.sobrantes(existentes.map { it.name to it.lastModified() }).forEach { File(carpeta, it).delete() }
        refrescar()
        return aInfo(destino)
    }

    override suspend fun exportarA(copia: CopiaInfo, uriDestino: String) {
        guardia.exigir(Permiso.HACER_COPIAS)
        withContext(Dispatchers.IO) {
            val salida = contexto.contentResolver.openOutputStream(Uri.parse(uriDestino))
                ?: throw ErrorDeNegocio("No se pudo abrir el lugar elegido.")
            salida.use { destino -> File(copia.ruta).inputStream().use { it.copyTo(destino) } }
        }
    }

    override fun uriParaCompartir(copia: CopiaInfo): String =
        FileProvider.getUriForFile(contexto, "${contexto.packageName}.archivos", File(copia.ruta)).toString()

    override suspend fun leerResumen(uriOrigen: String): ResumenCopia = withContext(Dispatchers.IO) {
        guardia.exigir(Permiso.HACER_COPIAS)
        val temporal = copiarATemporal(uriOrigen)
        try {
            val info = FormatoCopia.leer(temporal, ShalomDatabase.VERSION)
            ResumenCopia(
                fecha = info.fecha,
                versionApp = info.versionApp,
                clientes = info.clientes,
                productos = info.productos,
                prendas = info.prendas,
                pagos = info.pagos,
                fotos = info.fotos,
            )
        } finally {
            temporal.delete()
        }
    }

    override suspend fun restaurar(uriOrigen: String) {
        guardia.exigir(Permiso.HACER_COPIAS)
        withContext(Dispatchers.IO) { candado.withLock { restaurarSinBloquear(uriOrigen) } }
    }

    private suspend fun restaurarSinBloquear(uriOrigen: String) {
        val temporal = copiarATemporal(uriOrigen)
        val carpetaTemporal = File(contexto.cacheDir, "restaurar").apply { deleteRecursively(); mkdirs() }
        try {
            // 1. Se revisa todo antes de tocar nada.
            val info = FormatoCopia.leer(temporal, ShalomDatabase.VERSION)
            FormatoCopia.extraer(temporal, carpetaTemporal)
            val baseNueva = File(carpetaTemporal, FormatoCopia.ENTRADA_BASE)
            revisarBase(baseNueva)

            // 2. Por las dudas, se guarda una copia de lo que hay ahora.
            crearSinBloquear(TipoCopia.PREVIA_A_RESTAURAR)

            // 3. Se reemplaza la base de datos (primero se copia al lado y después se cambia de nombre).
            val baseActual = contexto.getDatabasePath(ShalomDatabase.NOMBRE_ARCHIVO)
            val preparada = File(baseActual.path + ".restaurada")
            baseNueva.copyTo(preparada, overwrite = true)
            db.close()
            listOf("-wal", "-shm", "-journal").forEach { File(baseActual.path + it).delete() }
            if (!preparada.renameTo(baseActual)) {
                preparada.delete()
                throw ErrorDeNegocio("No se pudo reemplazar la base de datos. Cerrá la app y probá de nuevo.")
            }

            // 4. Se reemplazan las fotos.
            val fotos = carpetaFotos(contexto)
            fotos.listFiles().orEmpty().forEach { it.delete() }
            File(carpetaTemporal, FormatoCopia.CARPETA_FOTOS).listFiles().orEmpty()
                .forEach { it.copyTo(File(fotos, it.name), overwrite = true) }

            // 5. Al reiniciar, queda anotado en el registro de cambios de la base restaurada.
            marcaRestauracion.writeText(Fechas.fechaHora(info.fecha))
        } finally {
            temporal.delete()
            carpetaTemporal.deleteRecursively()
        }
    }

    override suspend fun completarRestauracionPendiente() {
        withContext(Dispatchers.IO) {
            val marca = marcaRestauracion
            if (!marca.exists()) return@withContext
            auditor.registrar("COPIA_RESTAURADA", "copias", null, "Copia del ${marca.readText()}")
            marca.delete()
        }
    }

    // ---------------------------------------------------------------------------------------------

    private fun refrescar() {
        copias.value = carpeta.listFiles().orEmpty()
            .filter { it.isFile && it.name.endsWith(".zip") }
            .sortedByDescending { it.lastModified() }
            .map(::aInfo)
    }

    private fun aInfo(archivo: File) = CopiaInfo(
        nombre = archivo.name,
        fecha = archivo.lastModified(),
        bytes = archivo.length(),
        ruta = archivo.absolutePath,
        tipo = FormatoCopia.tipoDe(archivo.name),
    )

    private fun copiarATemporal(uri: String): File {
        val temporal = File(contexto.cacheDir, "copia_entrante.zip")
        val entrada = contexto.contentResolver.openInputStream(Uri.parse(uri)) ?: throw ErrorDeNegocio("No se pudo abrir el archivo.")
        entrada.use { origen -> FileOutputStream(temporal).use { origen.copyTo(it) } }
        return temporal
    }

    /** Comprueba que la base de la copia sea SQLite, esté sana y no sea de una versión más nueva. */
    private fun revisarBase(archivo: File) {
        if (!FormatoCopia.pareceSqlite(archivo)) throw ErrorDeNegocio("La base de datos de la copia está dañada.")
        val base = try {
            SQLiteDatabase.openDatabase(archivo.path, null, SQLiteDatabase.OPEN_READONLY)
        } catch (e: Exception) {
            throw ErrorDeNegocio("La base de datos de la copia está dañada.")
        }
        base.use {
            if (it.version > ShalomDatabase.VERSION) {
                throw ErrorDeNegocio("La copia es de una versión más nueva de la app. Actualizá la app y probá de nuevo.")
            }
            val resultado = it.rawQuery("PRAGMA quick_check", null).use { c -> if (c.moveToFirst()) c.getString(0) else null }
            if (resultado != "ok") throw ErrorDeNegocio("La base de datos de la copia está dañada.")
        }
    }

    companion object {
        private const val CARPETA = "copias"
    }
}
