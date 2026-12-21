package com.shalomstore.app.ui.componentes

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shalomstore.app.ui.tema.Degradados
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// Estructura de pantallas
// ---------------------------------------------------------------------------------------------

/** Pantalla principal (las de la barra de abajo): título grande en Italiana sobre el fondo negro. */
@Composable
fun PantallaPrincipal(
    titulo: String,
    sobretitulo: String = "Shalom Store",
    acciones: @Composable RowScope.() -> Unit = {},
    botonFlotante: @Composable () -> Unit = {},
    snackbar: SnackbarHostState? = null,
    contenido: @Composable (PaddingValues) -> Unit,
) {
    FondoShalom {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 40.dp)) {
                        Rotulo(sobretitulo, color = Paleta.Oro)
                        Spacer(Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically, content = acciones)
                    }
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Paleta.Marfil,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    FileteDorado()
                }
            },
            floatingActionButton = botonFlotante,
            snackbarHost = { if (snackbar != null) SnackbarHost(hostState = snackbar) { datos -> AvisoShalom(datos.visuals.message) } },
            content = contenido,
        )
    }
}

/** Pantalla interna: botón redondo para volver y título en Gloock. */
@Composable
fun PantallaInterna(
    titulo: String,
    alVolver: () -> Unit,
    acciones: @Composable RowScope.() -> Unit = {},
    botonFlotante: @Composable () -> Unit = {},
    snackbar: SnackbarHostState? = null,
    contenido: @Composable (PaddingValues) -> Unit,
) {
    FondoShalom {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BotonRedondo(icono = IconosShalom.Atras, descripcion = "Volver", alTocar = alVolver)
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleLarge,
                        color = Paleta.Marfil,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, content = acciones)
                }
            },
            floatingActionButton = botonFlotante,
            snackbarHost = { if (snackbar != null) SnackbarHost(hostState = snackbar) { datos -> AvisoShalom(datos.visuals.message) } },
            content = contenido,
        )
    }
}

/** Botón redondo con borde dorado sutil (volver, cerrar, acciones de la barra). */
@Composable
fun BotonRedondo(icono: ImageVector, descripcion: String, alTocar: () -> Unit, modifier: Modifier = Modifier, tamano: Dp = 42.dp) {
    Box(
        modifier = modifier
            .size(tamano)
            .clip(CircleShape)
            .background(Paleta.Superficie)
            .border(1.dp, Degradados.bordeTarjeta, CircleShape)
            .clickable(onClick = alTocar),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icono, contentDescription = descripcion, tint = Paleta.OroClaro, modifier = Modifier.size(20.dp))
    }
}

/** Muestra abajo los mensajes que manda el ViewModel. */
@Composable
fun EfectoMensajes(mensajes: Flow<String>, snackbar: SnackbarHostState) {
    LaunchedEffect(mensajes) {
        mensajes.collect { texto -> snackbar.showSnackbar(texto) }
    }
}

@Composable
fun CargandoCentro(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Paleta.Oro, trackColor = Paleta.Borde, strokeWidth = 2.dp, modifier = Modifier.size(36.dp))
    }
}

@Composable
fun EstadoVacio(titulo: String, texto: String, modifier: Modifier = Modifier, icono: ImageVector = IconosShalom.Diamante) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconoEnCirculo(icono, tamano = 68.dp)
        Spacer(Modifier.height(6.dp))
        Text(text = titulo, style = MaterialTheme.typography.titleLarge, color = Paleta.Marfil, textAlign = TextAlign.Center)
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = Paleta.TextoSecundario,
            textAlign = TextAlign.Center,
        )
    }
}

/** Título de sección: rótulo dorado espaciado y un filete que se desvanece. */
@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Rotulo(texto, color = Paleta.OroClaro)
        Spacer(Modifier.width(12.dp))
        Separador(modifier = Modifier.weight(1f))
    }
}

@Composable
fun FilaDato(etiqueta: String, valor: String, modifier: Modifier = Modifier, destacado: Boolean = false) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = etiqueta, style = MaterialTheme.typography.bodyMedium, color = Paleta.TextoSecundario)
        if (destacado) {
            TextoDorado(texto = valor, estilo = Estilos.cifraChica, modifier = Modifier.padding(start = 16.dp), alineacion = TextAlign.End)
        } else {
            Text(
                text = valor,
                style = MaterialTheme.typography.bodyMedium,
                color = Paleta.Marfil,
                textAlign = TextAlign.End,
                modifier = Modifier.padding(start = 16.dp),
            )
        }
    }
}

/** Número de caja: etiqueta con borde dorado, como la de una prenda de diseñador. */
@Composable
fun InsigniaCaja(numero: Int, modifier: Modifier = Modifier, grande: Boolean = false) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Paleta.Superficie)
            .border(1.dp, Degradados.oroHorizontal, CircleShape)
            .padding(horizontal = if (grande) 16.dp else 10.dp, vertical = if (grande) 7.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "CAJA",
            style = Estilos.rotulo.copy(fontSize = if (grande) 11.sp else 9.sp, letterSpacing = if (grande) 2.sp else 1.5.sp),
            color = Paleta.OroClaro,
        )
        Spacer(Modifier.width(if (grande) 8.dp else 5.dp))
        TextoDorado(texto = numero.toString(), estilo = if (grande) Estilos.cifra else Estilos.cifraChica.copy(fontSize = 15.sp, lineHeight = 18.sp))
    }
}

/**
 * Número de caja en grande, como una etiqueta colgante: "CAJA" arriba y el número en oro.
 * Para cuando el número tiene que verse de un vistazo (la ficha del cliente).
 */
@Composable
fun MedallaCaja(numero: Int, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(18.dp)
    val texto = numero.toString()
    Column(
        modifier = modifier
            .widthIn(min = 74.dp)
            .clip(forma)
            .background(Degradados.tarjetaDestacada)
            .border(1.2.dp, Degradados.oro, forma)
            .padding(start = 14.dp, end = 14.dp, top = 9.dp, bottom = 6.dp)
            .clearAndSetSemantics { contentDescription = "Caja $numero" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = "CAJA", style = Estilos.rotulo.copy(fontSize = 10.sp, letterSpacing = 3.sp), color = Paleta.OroClaro)
        TextoDorado(
            texto = texto,
            estilo = Estilos.cifraGrande.copy(
                fontSize = if (texto.length <= 3) 38.sp else 28.sp,
                lineHeight = if (texto.length <= 3) 44.sp else 34.sp,
            ),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Fotos
// ---------------------------------------------------------------------------------------------

private val cacheImagenes = LruCache<String, ImageBitmap>(60)

/** Carga una foto guardada en la app, achicada y en segundo plano. */
@Composable
fun rememberImagen(ruta: String?, ladoPx: Int = 256): ImageBitmap? {
    val clave = ruta?.let { "$it@$ladoPx" }
    val imagen by produceState(initialValue = clave?.let { cacheImagenes.get(it) }, clave) {
        if (ruta == null || clave == null) {
            value = null
            return@produceState
        }
        val enCache = cacheImagenes.get(clave)
        value = enCache ?: withContext(Dispatchers.IO) { cargarImagen(ruta, ladoPx) }?.also { cacheImagenes.put(clave, it) }
    }
    return imagen
}

private fun cargarImagen(ruta: String, ladoPx: Int): ImageBitmap? = runCatching {
    val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(ruta, medidas)
    if (medidas.outWidth <= 0 || medidas.outHeight <= 0) return null
    var escala = 1
    while (maxOf(medidas.outWidth, medidas.outHeight) / (escala * 2) >= ladoPx) escala *= 2
    BitmapFactory.decodeFile(ruta, BitmapFactory.Options().apply { inSampleSize = escala })?.asImageBitmap()
}.getOrNull()

fun iniciales(nombre: String): String =
    nombre.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

/** Foto redonda con anillo dorado; si no hay foto, muestra las iniciales en dorado. */
@Composable
fun FotoRedonda(ruta: String?, nombre: String, modifier: Modifier = Modifier, tamano: Dp = 48.dp) {
    val imagen = rememberImagen(ruta, if (tamano > 64.dp) 512 else 192)
    val anillo = if (tamano > 64.dp) 2.dp else 1.2.dp
    Box(
        modifier = modifier
            .size(tamano)
            .clip(CircleShape)
            .background(Degradados.oro)
            .padding(anillo)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Paleta.SuperficieMasAlta, Paleta.Negro))),
        contentAlignment = Alignment.Center,
    ) {
        if (imagen != null) {
            Image(
                bitmap = imagen,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            TextoDorado(
                texto = iniciales(nombre),
                estilo = if (tamano > 64.dp) Estilos.cifraGrande else Estilos.cifraChica.copy(fontSize = (tamano.value * 0.36f).sp),
            )
        }
    }
}

/** Foto de prenda con bordes redondeados; sin foto, una percha dorada sobre negro. */
@Composable
fun FotoCuadrada(ruta: String?, texto: String, modifier: Modifier = Modifier, tamano: Dp = 56.dp) {
    val imagen = rememberImagen(ruta, if (tamano > 96.dp) 720 else 256)
    val forma = RoundedCornerShape(if (tamano > 96.dp) 22.dp else 14.dp)
    Box(
        modifier = modifier
            .size(tamano)
            .clip(forma)
            .background(Brush.linearGradient(listOf(Paleta.SuperficieMasAlta, Paleta.Negro)))
            .border(1.dp, Degradados.bordeTarjeta, forma),
        contentAlignment = Alignment.Center,
    ) {
        if (imagen != null) {
            Image(
                bitmap = imagen,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconoDorado(IconosShalom.Percha, tamano = tamano * 0.38f)
                if (tamano > 64.dp && texto.isNotBlank()) {
                    Text(
                        text = texto.take(6).uppercase(),
                        style = Estilos.rotulo,
                        color = Paleta.TextoSecundario,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

/**
 * Foto de prenda que ocupa todo el lugar que le den (por ejemplo, una tarjeta 4:5 de la grilla).
 * Sin foto: degradado oscuro con una percha dorada y el código.
 */
@Composable
fun FotoPrenda(ruta: String?, codigo: String, modifier: Modifier = Modifier, ladoPx: Int = 540) {
    val imagen = rememberImagen(ruta, ladoPx)
    Box(
        modifier = modifier.background(Brush.linearGradient(listOf(Paleta.SuperficieMasAlta, Paleta.Negro))),
        contentAlignment = Alignment.Center,
    ) {
        if (imagen != null) {
            Image(bitmap = imagen, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconoDorado(IconosShalom.Percha, tamano = 44.dp)
                if (codigo.isNotBlank()) {
                    Text(
                        text = codigo.take(10).uppercase(),
                        style = Estilos.rotulo,
                        color = Paleta.TextoTenue,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

/** Botones "Galería" y "Cámara". Devuelve la foto elegida como uri de texto. */
@Composable
fun BotonesFoto(
    alElegirFoto: (String) -> Unit,
    crearDestinoCamara: () -> String,
    modifier: Modifier = Modifier,
) {
    var destinoCamara by rememberSaveable { mutableStateOf<String?>(null) }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) alElegirFoto(uri.toString())
    }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { sacada ->
        val destino = destinoCamara
        if (sacada && destino != null) alElegirFoto(destino)
    }
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BotonContorno(
            texto = "Galería",
            icono = IconosShalom.Imagen,
            alTocar = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        )
        BotonContorno(
            texto = "Cámara",
            icono = IconosShalom.Camara,
            alTocar = {
                val destino = crearDestinoCamara()
                destinoCamara = destino
                camara.launch(Uri.parse(destino))
            },
        )
    }
}

/** Ícono + texto, para tarjetas de acceso rápido. */
data class Atajo(val titulo: String, val icono: ImageVector, val alTocar: () -> Unit)
