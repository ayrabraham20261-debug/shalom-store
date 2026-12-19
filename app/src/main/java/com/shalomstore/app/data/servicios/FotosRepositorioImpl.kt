package com.shalomstore.app.data.servicios

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import com.shalomstore.app.core.modelo.TipoFoto
import com.shalomstore.app.core.util.Ids
import com.shalomstore.app.data.local.dao.SistemaDao
import com.shalomstore.app.data.local.entidades.FotoEntity
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.repositorio.FotoGuardada
import com.shalomstore.app.domain.repositorio.FotosRepositorio
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

/** Carpeta privada donde la app guarda las fotos comprimidas. */
fun carpetaFotos(contexto: Context): File = File(contexto.filesDir, "fotos").apply { mkdirs() }

@Singleton
class FotosRepositorioImpl @Inject constructor(
    @ApplicationContext private val contexto: Context,
    private val sistemaDao: SistemaDao,
    private val sellos: Sellos,
) : FotosRepositorio {

    override fun nuevoDestinoCamara(): String {
        val archivo = File(contexto.cacheDir, "camara/${Ids.nuevo()}.jpg")
        archivo.parentFile?.mkdirs()
        return FileProvider.getUriForFile(contexto, "${contexto.packageName}.archivos", archivo).toString()
    }

    override suspend fun guardarDesdeUri(uri: String, tipo: TipoFoto): FotoGuardada = withContext(Dispatchers.IO) {
        val ladoMaximo = if (tipo == TipoFoto.CLIENTE) 640 else 1080
        val imagen = decodificar(Uri.parse(uri), ladoMaximo) ?: throw ErrorDeNegocio("No se pudo leer la foto.")
        val id = Ids.nuevo()
        val archivo = File(carpetaFotos(contexto), "$id.jpg")
        FileOutputStream(archivo).use { salida -> imagen.compress(Bitmap.CompressFormat.JPEG, 85, salida) }
        sistemaDao.insertarFoto(
            FotoEntity(
                id = id,
                tipo = tipo,
                rutaLocal = archivo.absolutePath,
                ancho = imagen.width,
                alto = imagen.height,
                bytes = archivo.length(),
                sync = sellos.nuevo(),
            ),
        )
        imagen.recycle()
        FotoGuardada(id, archivo.absolutePath)
    }

    /** Lee la foto achicada (para no gastar memoria) y la endereza según cómo se sacó. */
    private fun decodificar(uri: Uri, ladoMaximo: Int): Bitmap? {
        val resolver = contexto.contentResolver
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, medidas) }
        if (medidas.outWidth <= 0 || medidas.outHeight <= 0) return null

        var escala = 1
        while (maxOf(medidas.outWidth, medidas.outHeight) / (escala * 2) >= ladoMaximo) escala *= 2
        val opciones = BitmapFactory.Options().apply { inSampleSize = escala }
        val cruda = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) } ?: return null

        val rotacion = resolver.openInputStream(uri)?.use { leerRotacion(it) } ?: 0
        val factor = ladoMaximo.toFloat() / maxOf(cruda.width, cruda.height)
        val matriz = Matrix()
        if (factor < 1f) matriz.postScale(factor, factor)
        if (rotacion != 0) matriz.postRotate(rotacion.toFloat())
        if (matriz.isIdentity) return cruda

        val final = Bitmap.createBitmap(cruda, 0, 0, cruda.width, cruda.height, matriz, true)
        if (final !== cruda) cruda.recycle()
        return final
    }

    private fun leerRotacion(entrada: InputStream): Int =
        when (ExifInterface(entrada).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
}
