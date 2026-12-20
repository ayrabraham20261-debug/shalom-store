package com.shalomstore.app.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.shalomstore.app.ui.tema.Degradados
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta

// ---------------------------------------------------------------------------------------------
// Ventanas emergentes, menús y avisos de la casa
// ---------------------------------------------------------------------------------------------

/**
 * Ventana emergente: tarjeta oscura con filo dorado que aparece con un leve acercamiento,
 * título en Gloock y los botones de la casa (dorado para confirmar, coral si no se puede deshacer).
 * El contenido se desliza solo si no entra (por ejemplo, con el teclado abierto).
 * Con [cerrable] en falso no se cierra tocando afuera ni con "atrás" (avisos que hay que leer).
 */
@Composable
fun DialogoShalom(
    titulo: String,
    alCerrar: () -> Unit,
    textoConfirmar: String? = null,
    alConfirmar: () -> Unit = {},
    confirmarHabilitado: Boolean = true,
    peligroso: Boolean = false,
    textoCancelar: String? = "Cancelar",
    cerrable: Boolean = true,
    icono: ImageVector? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = { if (cerrable) alCerrar() },
        properties = DialogProperties(
            dismissOnBackPress = cerrable,
            dismissOnClickOutside = cerrable,
            usePlatformDefaultWidth = false,
        ),
    ) {
        val aparicion = remember { Animatable(0f) }
        LaunchedEffect(Unit) { aparicion.animateTo(1f, tween(260, easing = FastOutSlowInEasing)) }
        val forma = RoundedCornerShape(28.dp)
        Column(
            modifier = Modifier
                .padding(horizontal = 22.dp, vertical = 24.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = aparicion.value
                    val escala = 0.94f + 0.06f * aparicion.value
                    scaleX = escala
                    scaleY = escala
                }
                .shadow(24.dp, forma, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(forma)
                .background(Degradados.ventana)
                .border(1.dp, Degradados.bordeTarjeta, forma)
                .padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 20.dp),
        ) {
            if (icono != null) {
                IconoEnCirculo(icono, tamano = 46.dp, color = if (peligroso) Paleta.Coral else null)
                Spacer(Modifier.height(14.dp))
            }
            Text(text = titulo, style = MaterialTheme.typography.headlineSmall, color = Paleta.Marfil)
            Spacer(Modifier.height(12.dp))
            FileteDorado(ancho = 44.dp)
            Spacer(Modifier.height(16.dp))
            CompositionLocalProvider(LocalContentColor provides Paleta.TextoSecundario) {
                ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        content = contenido,
                    )
                }
            }
            val cancelar = textoCancelar?.takeIf { cerrable }
            if (textoConfirmar != null || cancelar != null) {
                Spacer(Modifier.height(22.dp))
                // Con textos cortos van uno al lado del otro; si no, uno arriba del otro para que no se corten.
                val enFila = listOfNotNull(textoConfirmar, cancelar).all { it.length <= 9 }
                if (enFila) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (cancelar != null) {
                            BotonContorno(texto = cancelar, alTocar = alCerrar, modifier = Modifier.weight(1f).height(50.dp))
                        }
                        if (textoConfirmar != null) {
                            BotonConfirmar(textoConfirmar, alConfirmar, peligroso, confirmarHabilitado, Modifier.weight(1f).height(50.dp))
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (textoConfirmar != null) {
                            BotonConfirmar(textoConfirmar, alConfirmar, peligroso, confirmarHabilitado, Modifier.fillMaxWidth().height(50.dp))
                        }
                        if (cancelar != null) {
                            BotonContorno(texto = cancelar, alTocar = alCerrar, modifier = Modifier.fillMaxWidth().height(50.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BotonConfirmar(texto: String, alTocar: () -> Unit, peligroso: Boolean, habilitado: Boolean, modifier: Modifier) {
    if (peligroso) {
        BotonPeligro(texto = texto, alTocar = alTocar, modifier = modifier, habilitado = habilitado)
    } else {
        BotonDorado(texto = texto, alTocar = alTocar, modifier = modifier, habilitado = habilitado)
    }
}

/** Pregunta antes de hacer algo. Con [peligroso] (no se puede deshacer) muestra el aviso y el botón en coral. */
@Composable
fun DialogoConfirmar(
    titulo: String,
    texto: String,
    textoConfirmar: String,
    alConfirmar: () -> Unit,
    alCancelar: () -> Unit,
    peligroso: Boolean = false,
) {
    DialogoShalom(
        titulo = titulo,
        alCerrar = alCancelar,
        textoConfirmar = textoConfirmar,
        alConfirmar = alConfirmar,
        peligroso = peligroso,
        icono = if (peligroso) IconosShalom.Alerta else null,
    ) {
        Text(texto)
    }
}

/** Ventana con un campo de texto (por ejemplo, el motivo de una anulación). */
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
    DialogoShalom(
        titulo = titulo,
        alCerrar = alCancelar,
        textoConfirmar = textoConfirmar,
        alConfirmar = { alConfirmar(texto.trim()) },
        confirmarHabilitado = !obligatorio || texto.isNotBlank(),
    ) {
        if (descripcion != null) Text(descripcion)
        CampoTexto(valor = texto, alCambiar = { texto = it }, etiqueta = etiqueta)
    }
}

/** Menú desplegable de la casa: fondo oscuro con esquinas redondeadas. */
@Composable
fun MenuShalom(abierto: Boolean, alCerrar: () -> Unit, contenido: @Composable ColumnScope.() -> Unit) {
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(surfaceContainer = Paleta.SuperficieAlta),
        shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(18.dp)),
        typography = MaterialTheme.typography,
    ) {
        DropdownMenu(expanded = abierto, onDismissRequest = alCerrar, content = contenido)
    }
}

/** Opción de un menú: ícono dorado (coral si no se puede deshacer) y una tilde si es la elegida. */
@Composable
fun OpcionMenu(
    texto: String,
    alTocar: () -> Unit,
    icono: ImageVector? = null,
    peligrosa: Boolean = false,
    elegida: Boolean = false,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = texto,
                style = MaterialTheme.typography.bodyLarge,
                color = when {
                    peligrosa -> Paleta.Coral
                    elegida -> Paleta.OroClaro
                    else -> Paleta.Marfil
                },
            )
        },
        onClick = alTocar,
        leadingIcon = icono?.let { imagen ->
            @Composable {
                Icon(
                    imageVector = imagen,
                    contentDescription = null,
                    tint = if (peligrosa) Paleta.Coral else Paleta.Oro,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        trailingIcon = if (elegida) {
            @Composable { Icon(imageVector = IconosShalom.Check, contentDescription = "Elegida", tint = Paleta.Oro, modifier = Modifier.size(18.dp)) }
        } else {
            null
        },
    )
}

/**
 * Aviso que aparece abajo (lo que antes era la barrita de Android): tarjeta oscura que flota con filo dorado.
 * Si el mensaje empieza con ✔ se muestra como algo que salió bien (círculo dorado con tilde).
 */
@Composable
fun AvisoShalom(mensaje: String, modifier: Modifier = Modifier) {
    val exito = mensaje.startsWith("✔")
    val texto = mensaje.removePrefix("✔").trim()
    val forma = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth()
            .shadow(16.dp, forma, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(forma)
            .background(Degradados.ventana)
            .border(1.dp, Degradados.bordeTarjeta, forma)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (exito) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Degradados.oro),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = IconosShalom.Check, contentDescription = null, tint = Paleta.SobreOro, modifier = Modifier.size(16.dp))
            }
        } else {
            IconoEnCirculo(IconosShalom.Diamante, tamano = 30.dp)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = Paleta.Marfil,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
