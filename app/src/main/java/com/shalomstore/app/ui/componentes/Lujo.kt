package com.shalomstore.app.ui.componentes

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shalomstore.app.ui.tema.Degradados
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.Paleta

// ---------------------------------------------------------------------------------------------
// Fondo, tarjetas y textos de la identidad SHALOM STORE (negro profundo + dorado)
// ---------------------------------------------------------------------------------------------

/** Fondo de todas las pantallas: negro profundo con un resplandor dorado muy suave. */
@Composable
fun FondoShalom(modifier: Modifier = Modifier, contenido: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Paleta.Negro)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(Paleta.Oro.copy(alpha = 0.11f), Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.02f),
                        radius = size.width * 0.95f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(Paleta.Champagne.copy(alpha = 0.05f), Color.Transparent),
                        center = Offset(0f, size.height * 0.55f),
                        radius = size.width * 0.8f,
                    ),
                )
            },
        content = contenido,
    )
}

/** Se achica apenas al tocarlo, como un botón físico. */
@Composable
internal fun escalaAlPresionar(interaccion: MutableInteractionSource, minima: Float = 0.97f): Float {
    val presionado by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionado) minima else 1f, tween(140), label = "presion")
    return escala
}

/**
 * Tarjeta premium: negro con luz arriba y un filo dorado que se apaga hacia abajo.
 * [destacada] la pinta con el brillo dorado de las tarjetas importantes.
 */
@Composable
fun TarjetaShalom(
    modifier: Modifier = Modifier,
    alTocar: (() -> Unit)? = null,
    destacada: Boolean = false,
    forma: Shape = RoundedCornerShape(24.dp),
    relleno: PaddingValues = PaddingValues(18.dp),
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val interaccion = remember { MutableInteractionSource() }
    val escala = escalaAlPresionar(interaccion)
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .clip(forma)
            .background(if (destacada) Degradados.tarjetaDestacada else Degradados.tarjeta)
            .border(if (destacada) 1.2.dp else 1.dp, if (destacada) Degradados.oro else Degradados.bordeTarjeta, forma)
            .then(
                if (alTocar != null) {
                    Modifier.clickable(interactionSource = interaccion, indication = ripple(color = Paleta.Oro), onClick = alTocar)
                } else {
                    Modifier
                },
            )
            .padding(relleno),
        content = contenido,
    )
}

/** Tarjeta toda dorada, para la acción más importante de una pantalla. */
@Composable
fun TarjetaOro(
    modifier: Modifier = Modifier,
    alTocar: (() -> Unit)? = null,
    relleno: PaddingValues = PaddingValues(20.dp),
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val interaccion = remember { MutableInteractionSource() }
    val escala = escalaAlPresionar(interaccion)
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .clip(RoundedCornerShape(26.dp))
            .background(Degradados.oro)
            .then(
                if (alTocar != null) {
                    Modifier.clickable(interactionSource = interaccion, indication = ripple(color = Paleta.SobreOro), onClick = alTocar)
                } else {
                    Modifier
                },
            )
            .padding(relleno),
        content = contenido,
    )
}

/** Botón principal: píldora dorada con letra oscura en mayúsculas espaciadas. */
@Composable
fun BotonDorado(
    texto: String,
    alTocar: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true,
) {
    val interaccion = remember { MutableInteractionSource() }
    val escala = escalaAlPresionar(interaccion, 0.96f)
    val colorContenido = if (habilitado) Paleta.SobreOro else Paleta.TextoTenue
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .heightIn(min = 52.dp)
            .clip(CircleShape)
            .then(
                if (habilitado) {
                    Modifier.background(Degradados.oroHorizontal)
                } else {
                    Modifier
                        .background(Paleta.SuperficieAlta)
                        .border(1.dp, Paleta.Borde, CircleShape)
                },
            )
            .clickable(
                enabled = habilitado,
                interactionSource = interaccion,
                indication = ripple(color = Paleta.SobreOro),
                onClick = alTocar,
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icono != null) {
            Icon(imageVector = icono, contentDescription = null, tint = colorContenido, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = texto.uppercase(),
            style = Estilos.rotulo.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.8.sp),
            color = colorContenido,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Botón secundario: píldora transparente con borde dorado. */
@Composable
fun BotonContorno(
    texto: String,
    alTocar: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true,
) {
    val interaccion = remember { MutableInteractionSource() }
    val escala = escalaAlPresionar(interaccion, 0.96f)
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
                alpha = if (habilitado) 1f else 0.4f
            }
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .border(1.dp, Degradados.oroHorizontal, CircleShape)
            .clickable(
                enabled = habilitado,
                interactionSource = interaccion,
                indication = ripple(color = Paleta.Oro),
                onClick = alTocar,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icono != null) {
            Icon(imageVector = icono, contentDescription = null, tint = Paleta.Oro, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = texto.uppercase(),
            style = Estilos.rotulo.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.6.sp),
            color = Paleta.OroClaro,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Botón para algo que no se deshace (eliminar, dar de baja): píldora coral suave, sin gritar. */
@Composable
fun BotonPeligro(
    texto: String,
    alTocar: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true,
) {
    val interaccion = remember { MutableInteractionSource() }
    val escala = escalaAlPresionar(interaccion, 0.96f)
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
                alpha = if (habilitado) 1f else 0.4f
            }
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(Paleta.Coral.copy(alpha = 0.14f))
            .border(1.dp, Paleta.Coral.copy(alpha = 0.7f), CircleShape)
            .clickable(
                enabled = habilitado,
                interactionSource = interaccion,
                indication = ripple(color = Paleta.Coral),
                onClick = alTocar,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icono != null) {
            Icon(imageVector = icono, contentDescription = null, tint = Paleta.Coral, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = texto.uppercase(),
            style = Estilos.rotulo.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.6.sp),
            color = Paleta.Coral,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Pinta lo que tenga adentro (texto o ícono) con el dorado metálico. */
fun Modifier.dorado(degradado: Brush = Degradados.oroHorizontal): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        onDrawWithContent {
            drawContent()
            drawRect(brush = degradado, blendMode = BlendMode.SrcIn)
        }
    }

/** Texto en dorado metálico (cifras, títulos destacados). */
@Composable
fun TextoDorado(
    texto: String,
    estilo: TextStyle,
    modifier: Modifier = Modifier,
    maxLineas: Int = 1,
    alineacion: TextAlign? = null,
) {
    Text(
        text = texto,
        style = estilo,
        color = Color.White,
        maxLines = maxLineas,
        overflow = TextOverflow.Ellipsis,
        textAlign = alineacion,
        modifier = modifier.dorado(),
    )
}

/** Rótulo chico en mayúsculas espaciadas (VENDIDO HOY, CAJA, etc.). */
@Composable
fun Rotulo(texto: String, modifier: Modifier = Modifier, color: Color = Paleta.TextoSecundario) {
    Text(text = texto.uppercase(), style = Estilos.rotulo, color = color, modifier = modifier, maxLines = 1)
}

/** Ícono pintado en dorado. */
@Composable
fun IconoDorado(icono: ImageVector, modifier: Modifier = Modifier, tamano: Dp = 24.dp) {
    Icon(imageVector = icono, contentDescription = null, tint = Color.White, modifier = modifier.size(tamano).dorado(Degradados.oro))
}

/** Ícono dentro de un círculo oscuro con borde dorado. */
@Composable
fun IconoEnCirculo(icono: ImageVector, modifier: Modifier = Modifier, tamano: Dp = 42.dp, color: Color? = null) {
    Box(
        modifier = modifier
            .size(tamano)
            .clip(CircleShape)
            .background(Paleta.SuperficieAlta)
            .border(1.dp, Degradados.bordeTarjeta, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (color == null) {
            IconoDorado(icono, tamano = tamano * 0.5f)
        } else {
            Icon(imageVector = icono, contentDescription = null, tint = color, modifier = Modifier.size(tamano * 0.5f))
        }
    }
}

/** Línea fina dorada que se desvanece a los costados. */
@Composable
fun FileteDorado(modifier: Modifier = Modifier, ancho: Dp = 56.dp) {
    Box(
        modifier = modifier
            .width(ancho)
            .height(1.dp)
            .background(
                Brush.horizontalGradient(listOf(Color.Transparent, Paleta.Oro, Paleta.Champagne, Paleta.Oro, Color.Transparent)),
            ),
    )
}

/** Separador horizontal muy sutil. */
@Composable
fun Separador(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(listOf(Color.Transparent, Paleta.Borde, Paleta.Borde, Color.Transparent)),
            ),
    )
}

// ---------------------------------------------------------------------------------------------
// Animaciones
// ---------------------------------------------------------------------------------------------

/** Entrada suave: aparece y sube un poco. Con [indice] se escalonan los elementos de una lista. */
fun Modifier.aparecer(indice: Int = 0): Modifier = composed {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val progreso by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 460, delayMillis = indice.coerceIn(0, 8) * 55, easing = FastOutSlowInEasing),
        label = "aparecer",
    )
    graphicsLayer {
        alpha = progreso
        translationY = (1f - progreso) * 18.dp.toPx()
    }
}

/** Cifra que "cuenta" hasta el valor nuevo (por ejemplo, la plata vendida). */
@Composable
fun CifraAnimada(
    valor: Long,
    formato: (Long) -> String,
    estilo: TextStyle,
    modifier: Modifier = Modifier,
    dorada: Boolean = true,
    color: Color = Paleta.Marfil,
) {
    var mostrado by remember { mutableLongStateOf(0L) }
    LaunchedEffect(valor) {
        val inicio = mostrado
        animate(0f, 1f, animationSpec = tween(900, easing = FastOutSlowInEasing)) { fraccion, _ ->
            mostrado = inicio + ((valor - inicio) * fraccion).toLong()
        }
        mostrado = valor
    }
    if (dorada) {
        TextoDorado(texto = formato(mostrado), estilo = estilo, modifier = modifier)
    } else {
        Text(text = formato(mostrado), style = estilo, color = color, modifier = modifier, maxLines = 1)
    }
}

/** Punto rojo que late, con una onda que se expande: "en vivo". */
@Composable
fun PulsoEnVivo(modifier: Modifier = Modifier, tamano: Dp = 12.dp, color: Color = Paleta.RojoLive) {
    val transicion = rememberInfiniteTransition(label = "vivo")
    val onda by transicion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "onda",
    )
    Canvas(modifier = modifier.size(tamano * 2)) {
        val radio = size.minDimension / 4f
        drawCircle(color = color.copy(alpha = 0.35f * (1f - onda)), radius = radio * (1f + 1.6f * onda))
        drawCircle(color = color, radius = radio)
    }
}

/** Barra de avance dorada (por ejemplo, cuánto de la caja ya está pagado). */
@Composable
fun BarraAvance(fraccion: Float, modifier: Modifier = Modifier, color: Brush = Degradados.oroHorizontal, alto: Dp = 6.dp) {
    val animada by animateFloatAsState(fraccion.coerceIn(0f, 1f), tween(800, easing = FastOutSlowInEasing), label = "avance")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(alto)
            .clip(CircleShape)
            .background(Paleta.SuperficieMasAlta),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animada)
                .height(alto)
                .clip(CircleShape)
                .background(color),
        )
    }
}

/** Indicador para el tablero: ícono, rótulo y cifra. */
@Composable
fun TarjetaIndicador(
    titulo: String,
    valor: String,
    icono: ImageVector,
    modifier: Modifier = Modifier,
    detalle: String? = null,
    colorValor: Color? = null,
    alTocar: (() -> Unit)? = null,
) {
    TarjetaShalom(modifier = modifier, alTocar = alTocar, relleno = PaddingValues(16.dp)) {
        IconoEnCirculo(icono, tamano = 38.dp)
        Spacer(Modifier.height(14.dp))
        Rotulo(titulo)
        Spacer(Modifier.height(4.dp))
        if (colorValor == null) {
            TextoDorado(texto = valor, estilo = Estilos.cifra)
        } else {
            Text(text = valor, style = Estilos.cifra, color = colorValor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (detalle != null) {
            Text(
                text = detalle,
                style = Estilos.rotulo.copy(letterSpacing = 0.4.sp, fontSize = 12.sp),
                color = Paleta.TextoTenue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** Acceso rápido: círculo con borde dorado y el nombre abajo. */
@Composable
fun AtajoRedondo(titulo: String, icono: ImageVector, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    val interaccion = remember { MutableInteractionSource() }
    val escala = escalaAlPresionar(interaccion, 0.93f)
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = interaccion, indication = ripple(color = Paleta.Oro), onClick = alTocar)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconoEnCirculo(icono, tamano = 54.dp)
        Text(
            text = titulo,
            style = Estilos.rotulo.copy(fontSize = 10.sp, letterSpacing = 1.2.sp),
            color = Paleta.TextoSecundario,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

/** Botón flotante: píldora dorada con brillo, para la acción principal de una lista. */
@Composable
fun BotonFlotanteDorado(texto: String, icono: ImageVector, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    BotonDorado(
        texto = texto,
        alTocar = alTocar,
        icono = icono,
        modifier = modifier.shadow(
            elevation = 14.dp,
            shape = CircleShape,
            ambientColor = Paleta.Oro,
            spotColor = Paleta.Oro,
        ),
    )
}

/** Etiqueta chiquita tipo píldora (stock, estado, cantidad de prendas). */
@Composable
fun Pildora(texto: String, modifier: Modifier = Modifier, color: Color = Paleta.OroClaro, icono: ImageVector? = null, solida: Boolean = false) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (solida) Paleta.Negro.copy(alpha = 0.72f) else color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.38f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icono != null) {
            Icon(imageVector = icono, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = texto.uppercase(),
            style = Estilos.rotulo.copy(fontSize = 9.sp, lineHeight = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1,
        )
    }
}

/**
 * Filtro elegible (categorías, períodos): dorado lleno si está elegido, contorno fino si no.
 * Puede llevar un [icono] chico (por ejemplo, el aviso de "Poco stock") o un [punto] de color (los colores de una prenda),
 * y una [cantidad] al final (cuántos hay en ese filtro).
 */
@Composable
fun ChipFiltro(
    texto: String,
    elegido: Boolean,
    alTocar: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    colorIcono: Color = Paleta.Ambar,
    punto: Color? = null,
    cantidad: Int? = null,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .then(
                if (elegido) {
                    Modifier.background(Degradados.oroHorizontal)
                } else {
                    Modifier
                        .background(Paleta.Superficie)
                        .border(1.dp, Paleta.Borde, CircleShape)
                },
            )
            .clickable(onClick = alTocar)
            .padding(start = if (icono != null || punto != null) 12.dp else 16.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (punto != null) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(punto)
                    .border(1.dp, if (elegido) Paleta.SobreOro.copy(alpha = 0.5f) else Paleta.Marfil.copy(alpha = 0.3f), CircleShape),
            )
            Spacer(Modifier.width(7.dp))
        } else if (icono != null) {
            Icon(imageVector = icono, contentDescription = null, tint = if (elegido) Paleta.SobreOro else colorIcono, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = texto,
            style = Estilos.rotulo.copy(fontSize = 12.sp, letterSpacing = 0.8.sp, fontWeight = if (elegido) FontWeight.Bold else FontWeight.Normal),
            color = if (elegido) Paleta.SobreOro else Paleta.TextoSecundario,
            maxLines = 1,
        )
        if (cantidad != null) {
            Spacer(Modifier.width(7.dp))
            Text(
                text = cantidad.toString(),
                style = Estilos.rotulo.copy(fontSize = 12.sp, letterSpacing = 0.4.sp, fontWeight = FontWeight.Bold),
                color = if (elegido) Paleta.SobreOro.copy(alpha = 0.62f) else Paleta.TextoTenue,
                maxLines = 1,
            )
        }
    }
}

/** Selector de pestañas en forma de píldora: la elegida se marca con una cápsula dorada que se desliza. */
@Composable
fun SelectorSegmentos(opciones: List<String>, elegido: Int, alElegir: (Int) -> Unit, modifier: Modifier = Modifier) {
    val desplazamiento by animateFloatAsState(elegido.toFloat(), tween(320, easing = FastOutSlowInEasing), label = "segmento")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(CircleShape)
            .background(Paleta.Superficie)
            .border(1.dp, Paleta.Borde, CircleShape)
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(1f / opciones.size.coerceAtLeast(1))
                .fillMaxHeight()
                .graphicsLayer { translationX = size.width * desplazamiento }
                .clip(CircleShape)
                .background(Degradados.oroHorizontal),
        )
        Row(modifier = Modifier.fillMaxSize()) {
            opciones.forEachIndexed { i, opcion ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable { alElegir(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = opcion,
                        style = Estilos.rotulo.copy(fontSize = 12.sp, letterSpacing = 0.6.sp, fontWeight = FontWeight.Bold),
                        color = if (i == elegido) Paleta.SobreOro else Paleta.TextoSecundario,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
