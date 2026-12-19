package com.shalomstore.app.ui.componentes

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shalomstore.app.core.util.Pin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// Estructura de pantallas
// ---------------------------------------------------------------------------------------------

/** Pantalla principal (las de la barra de abajo): barra superior con el color de la marca. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPrincipal(
    titulo: String,
    acciones: @Composable RowScope.() -> Unit = {},
    botonFlotante: @Composable () -> Unit = {},
    snackbar: SnackbarHostState? = null,
    contenido: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = titulo, fontWeight = FontWeight.Bold) },
                actions = acciones,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
        floatingActionButton = botonFlotante,
        snackbarHost = { if (snackbar != null) SnackbarHost(hostState = snackbar) },
        content = contenido,
    )
}

/** Pantalla interna: barra superior con flecha para volver. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaInterna(
    titulo: String,
    alVolver: () -> Unit,
    acciones: @Composable RowScope.() -> Unit = {},
    botonFlotante: @Composable () -> Unit = {},
    snackbar: SnackbarHostState? = null,
    contenido: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = titulo, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = alVolver) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = acciones,
            )
        },
        floatingActionButton = botonFlotante,
        snackbarHost = { if (snackbar != null) SnackbarHost(hostState = snackbar) },
        content = contenido,
    )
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
        CircularProgressIndicator()
    }
}

@Composable
fun EstadoVacio(titulo: String, texto: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = titulo, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@Composable
fun FilaDato(etiqueta: String, valor: String, modifier: Modifier = Modifier, destacado: Boolean = false) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = etiqueta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = valor,
            style = if (destacado) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}

/** Etiqueta con el número de caja del cliente. */
@Composable
fun InsigniaCaja(numero: Int, modifier: Modifier = Modifier, grande: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier,
    ) {
        Text(
            text = "Caja $numero",
            style = if (grande) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                horizontal = if (grande) 14.dp else 8.dp,
                vertical = if (grande) 6.dp else 3.dp,
            ),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Campos y selectores
// ---------------------------------------------------------------------------------------------

@Composable
fun CampoTexto(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    teclado: KeyboardType = KeyboardType.Text,
    mayusculas: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    unaLinea: Boolean = true,
    error: String? = null,
    ayuda: String? = null,
    prefijo: String? = null,
    habilitado: Boolean = true,
) {
    val textoAbajo = error ?: ayuda
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        modifier = modifier.fillMaxWidth(),
        enabled = habilitado,
        singleLine = unaLinea,
        minLines = if (unaLinea) 1 else 3,
        isError = error != null,
        prefix = prefijo?.let { texto -> @Composable { Text(texto) } },
        supportingText = textoAbajo?.let { texto -> @Composable { Text(texto) } },
        keyboardOptions = KeyboardOptions(capitalization = mayusculas, keyboardType = teclado),
    )
}

/** Campo para montos en pesos. Guarda el texto tal cual lo escribe la persona; se convierte con Dinero.parsear. */
@Composable
fun CampoDinero(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    ayuda: String? = null,
    habilitado: Boolean = true,
) {
    CampoTexto(
        valor = valor,
        alCambiar = { nuevo -> alCambiar(nuevo.filter { it.isDigit() || it == ',' || it == '.' }) },
        habilitado = habilitado,
        etiqueta = etiqueta,
        modifier = modifier,
        teclado = KeyboardType.Decimal,
        error = error,
        ayuda = ayuda,
        prefijo = "$ ",
    )
}

@Composable
fun CampoBusqueda(valor: String, alCambiar: (String) -> Unit, etiqueta: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        placeholder = { Text(etiqueta) },
        leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (valor.isNotEmpty()) {
                IconButton(onClick = { alCambiar("") }) {
                    Icon(imageVector = Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                }
            }
        },
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Lista desplegable para elegir una opción. */
@Composable
fun <T> SelectorOpciones(
    etiqueta: String,
    opciones: List<T>,
    seleccion: T?,
    texto: (T) -> String,
    alElegir: (T) -> Unit,
    modifier: Modifier = Modifier,
    textoVacio: String = "Elegir",
) {
    var abierto by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = seleccion?.let(texto) ?: textoVacio,
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            trailingIcon = { Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
        )
        // Capa transparente arriba del campo: al tocarla se abre el menú.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { abierto = true },
        )
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(texto(opcion)) },
                    onClick = {
                        alElegir(opcion)
                        abierto = false
                    },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Diálogos
// ---------------------------------------------------------------------------------------------

@Composable
fun DialogoConfirmar(
    titulo: String,
    texto: String,
    textoConfirmar: String,
    alConfirmar: () -> Unit,
    alCancelar: () -> Unit,
    peligroso: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = {
            TextButton(
                onClick = alConfirmar,
                colors = if (peligroso) {
                    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.textButtonColors()
                },
            ) { Text(textoConfirmar) }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}

/** Diálogo con un campo de texto (por ejemplo, el motivo de una anulación). */
@Composable
fun DialogoTexto(
    titulo: String,
    etiqueta: String,
    textoConfirmar: String,
    alConfirmar: (String) -> Unit,
    alCancelar: () -> Unit,
    descripcion: String? = null,
    obligatorio: Boolean = true,
) {
    var texto by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (descripcion != null) Text(descripcion)
                CampoTexto(valor = texto, alCambiar = { texto = it }, etiqueta = etiqueta)
            }
        },
        confirmButton = {
            TextButton(onClick = { alConfirmar(texto.trim()) }, enabled = !obligatorio || texto.isNotBlank()) {
                Text(textoConfirmar)
            }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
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

/** Foto redonda; si no hay foto, muestra las iniciales. */
@Composable
fun FotoRedonda(ruta: String?, nombre: String, modifier: Modifier = Modifier, tamano: Dp = 48.dp) {
    val imagen = rememberImagen(ruta, if (tamano > 64.dp) 512 else 192)
    Box(
        modifier = modifier
            .size(tamano)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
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
            Text(
                text = iniciales(nombre),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
                style = if (tamano > 64.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleSmall,
            )
        }
    }
}

/** Foto cuadrada con bordes redondeados (prendas); si no hay foto, muestra un texto corto. */
@Composable
fun FotoCuadrada(ruta: String?, texto: String, modifier: Modifier = Modifier, tamano: Dp = 56.dp) {
    val imagen = rememberImagen(ruta, if (tamano > 96.dp) 720 else 256)
    Box(
        modifier = modifier
            .size(tamano)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer),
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
            Text(
                text = texto.take(4),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
            )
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
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = {
            galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }) { Text("Galería") }
        OutlinedButton(onClick = {
            val destino = crearDestinoCamara()
            destinoCamara = destino
            camara.launch(Uri.parse(destino))
        }) { Text("Cámara") }
    }
}

/** Ícono + texto, para tarjetas de acceso rápido. */
data class Atajo(val titulo: String, val icono: ImageVector, val alTocar: () -> Unit)

/** Campo para escribir un PIN: solo números y oculto con puntos. */
@Composable
fun CampoPin(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = { nuevo -> alCambiar(nuevo.filter { it.isDigit() }.take(Pin.LARGO_MAXIMO)) },
        label = { Text(etiqueta) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { texto -> @Composable { Text(texto) } },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
    )
}

