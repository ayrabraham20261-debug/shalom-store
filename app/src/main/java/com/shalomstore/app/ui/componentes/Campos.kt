package com.shalomstore.app.ui.componentes

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shalomstore.app.core.util.Pin
import com.shalomstore.app.ui.tema.Degradados
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta

// ---------------------------------------------------------------------------------------------
// Campos de texto de la casa: rótulo arriba en mayúsculas espaciadas y una caja oscura
// que se enciende con un filo dorado mientras se escribe.
// ---------------------------------------------------------------------------------------------

private val formaCampo = RoundedCornerShape(16.dp)

/** Rótulo de un campo: chico, espaciado; dorado mientras se escribe y coral si hay un error. */
@Composable
private fun RotuloCampo(texto: String, activo: Boolean, conError: Boolean) {
    Text(
        text = texto.uppercase(),
        style = Estilos.rotulo.copy(fontSize = 10.sp, letterSpacing = 1.8.sp),
        color = when {
            conError -> Paleta.Coral
            activo -> Paleta.OroClaro
            else -> Paleta.TextoSecundario
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

/** La caja del campo: negro con borde fino; al usarla se aclara un poco y el borde pasa a oro (o a coral si hay error). */
private fun Modifier.cajaCampo(activo: Float, enfocado: Boolean, conError: Boolean, forma: Shape): Modifier = this
    .fillMaxWidth()
    .heightIn(min = 52.dp)
    .clip(forma)
    .drawBehind {
        drawRect(Paleta.Superficie)
        drawRect(Paleta.SuperficieAlta, alpha = activo)
    }
    .border(1.dp, Paleta.Borde, forma)
    .then(
        when {
            conError -> Modifier.border(1.dp, Paleta.Coral, forma)
            enfocado -> Modifier.border(1.dp, Degradados.oroHorizontal, forma)
            else -> Modifier
        },
    )

@Composable
private fun TextoAbajo(error: String?, ayuda: String?) {
    val texto = error ?: ayuda ?: return
    Text(
        text = texto,
        style = MaterialTheme.typography.bodySmall,
        color = if (error != null) Paleta.Coral else Paleta.TextoTenue,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
    )
}

/**
 * Base de todos los campos. El rótulo, la caja y el texto de ayuda son un solo elemento:
 * tocar el rótulo también abre el teclado (y así lo lee TalkBack).
 */
@Composable
private fun CampoBase(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier,
    teclado: KeyboardOptions,
    unaLinea: Boolean = true,
    error: String? = null,
    ayuda: String? = null,
    prefijo: String? = null,
    habilitado: Boolean = true,
    transformacion: VisualTransformation = VisualTransformation.None,
    guia: String? = null,
    icono: ImageVector? = null,
    forma: Shape = formaCampo,
    alFinal: (@Composable () -> Unit)? = null,
) {
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    val activo by animateFloatAsState(if (enfocado) 1f else 0f, tween(220, easing = FastOutSlowInEasing), label = "foco")
    val conError = error != null
    val mensajeError = error
    BasicTextField(
        value = valor,
        onValueChange = alCambiar,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (habilitado) 1f else 0.5f }
            .semantics { if (mensajeError != null) this.error(mensajeError) },
        enabled = habilitado,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Paleta.Marfil),
        keyboardOptions = teclado,
        singleLine = unaLinea,
        minLines = if (unaLinea) 1 else 3,
        visualTransformation = transformacion,
        interactionSource = interaccion,
        cursorBrush = SolidColor(Paleta.Oro),
        decorationBox = { campo ->
            Column {
                if (etiqueta.isNotEmpty()) RotuloCampo(etiqueta, enfocado, conError)
                Row(
                    modifier = Modifier
                        .cajaCampo(activo, enfocado, conError, forma)
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = if (unaLinea) Alignment.CenterVertically else Alignment.Top,
                ) {
                    if (icono != null) {
                        Icon(
                            imageVector = icono,
                            contentDescription = null,
                            tint = if (enfocado) Paleta.Oro else Paleta.TextoSecundario,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    if (prefijo != null) {
                        Text(text = prefijo.trim(), style = Estilos.cifraChica.copy(fontSize = 17.sp, lineHeight = 22.sp), color = Paleta.Oro)
                        Spacer(Modifier.width(8.dp))
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = if (unaLinea) Alignment.CenterStart else Alignment.TopStart,
                    ) {
                        if (valor.isEmpty() && guia != null) {
                            Text(
                                text = guia,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Paleta.TextoTenue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        campo()
                    }
                    if (alFinal != null) {
                        Spacer(Modifier.width(8.dp))
                        alFinal()
                    }
                }
                TextoAbajo(error, ayuda)
            }
        },
    )
}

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
    CampoBase(
        valor = valor,
        alCambiar = alCambiar,
        etiqueta = etiqueta,
        modifier = modifier,
        teclado = KeyboardOptions(capitalization = mayusculas, keyboardType = teclado),
        unaLinea = unaLinea,
        error = error,
        ayuda = ayuda,
        prefijo = prefijo,
        habilitado = habilitado,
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
        prefijo = "$",
    )
}

/** Buscador: píldora con la lupa dorada y una cruz para borrar lo escrito. */
@Composable
fun CampoBusqueda(valor: String, alCambiar: (String) -> Unit, etiqueta: String, modifier: Modifier = Modifier) {
    CampoBase(
        valor = valor,
        alCambiar = alCambiar,
        etiqueta = "",
        modifier = modifier,
        teclado = KeyboardOptions(capitalization = KeyboardCapitalization.None),
        guia = etiqueta,
        icono = IconosShalom.Buscar,
        forma = CircleShape,
        alFinal = if (valor.isNotEmpty()) {
            @Composable {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Borrar búsqueda") { alCambiar("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = IconosShalom.Cerrar,
                        contentDescription = "Borrar búsqueda",
                        tint = Paleta.TextoSecundario,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        } else {
            null
        },
    )
}

/** Campo para escribir un PIN: solo números y oculto con puntos. */
@Composable
fun CampoPin(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    CampoBase(
        valor = valor,
        alCambiar = { nuevo -> alCambiar(nuevo.filter { it.isDigit() }.take(Pin.LARGO_MAXIMO)) },
        etiqueta = etiqueta,
        modifier = modifier,
        teclado = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        error = error,
        transformacion = PasswordVisualTransformation(),
    )
}

/** Lista desplegable para elegir una opción: se ve como un campo y abre el menú de la casa. */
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
    val activo by animateFloatAsState(if (abierto) 1f else 0f, tween(220, easing = FastOutSlowInEasing), label = "selector")
    Box(modifier = modifier.fillMaxWidth()) {
        Column {
            if (etiqueta.isNotEmpty()) RotuloCampo(etiqueta, abierto, conError = false)
            Row(
                modifier = Modifier
                    .cajaCampo(activo, abierto, conError = false, forma = formaCampo)
                    .clickable(onClickLabel = etiqueta.ifEmpty { null }) { abierto = true }
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = seleccion?.let(texto) ?: textoVacio,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (seleccion != null) Paleta.Marfil else Paleta.TextoTenue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = IconosShalom.Abajo,
                    contentDescription = null,
                    tint = Paleta.Oro,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = 180f * activo },
                )
            }
        }
        MenuShalom(abierto = abierto, alCerrar = { abierto = false }) {
            opciones.forEach { opcion ->
                OpcionMenu(
                    texto = texto(opcion),
                    elegida = opcion == seleccion,
                    alTocar = {
                        alElegir(opcion)
                        abierto = false
                    },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Interruptores, casillas y opciones
// ---------------------------------------------------------------------------------------------

/** Interruptor de la casa: cápsula oscura que se llena de oro al prenderse. */
@Composable
fun InterruptorShalom(
    activado: Boolean,
    alCambiar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
) {
    val avance by animateFloatAsState(if (activado) 1f else 0f, tween(220, easing = FastOutSlowInEasing), label = "interruptor")
    Box(
        modifier = modifier
            .graphicsLayer { alpha = if (habilitado) 1f else 0.4f }
            .size(width = 50.dp, height = 30.dp)
            .clip(CircleShape)
            .toggleable(value = activado, enabled = habilitado, role = Role.Switch, onValueChange = alCambiar)
            .drawBehind {
                drawRect(Paleta.SuperficieMasAlta)
                drawRect(brush = Degradados.oroHorizontal, alpha = avance)
            }
            .border(1.dp, Paleta.Borde.copy(alpha = 1f - avance), CircleShape)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = avance * 20.dp.toPx() }
                .size(24.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .drawBehind { drawRect(lerp(Paleta.TextoSecundario, Paleta.NegroProfundo, avance)) },
        )
    }
}

/** Casilla para marcar: cuadradito con borde fino que se llena de oro con una tilde. */
@Composable
fun CasillaShalom(marcada: Boolean, alCambiar: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val avance by animateFloatAsState(if (marcada) 1f else 0f, tween(180, easing = FastOutSlowInEasing), label = "casilla")
    val forma = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .clip(CircleShape)
            .then(
                if (alCambiar != null) {
                    Modifier.toggleable(value = marcada, role = Role.Checkbox, onValueChange = alCambiar)
                } else {
                    Modifier
                },
            )
            .padding(12.dp)
            .size(22.dp)
            .clip(forma)
            .drawBehind {
                drawRect(Paleta.Superficie)
                drawRect(brush = Degradados.oro, alpha = avance)
            }
            .border(1.5.dp, Paleta.TextoTenue.copy(alpha = 1f - avance), forma),
        contentAlignment = Alignment.Center,
    ) {
        if (avance > 0f) {
            Icon(
                imageVector = IconosShalom.Check,
                contentDescription = null,
                tint = Paleta.SobreOro,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        alpha = avance
                        scaleX = 0.6f + 0.4f * avance
                        scaleY = 0.6f + 0.4f * avance
                    },
            )
        }
    }
}

/** Opción única (como un botón de radio): aro fino que, al elegirlo, se vuelve dorado con un punto de oro. */
@Composable
fun OpcionShalom(elegida: Boolean, alElegir: (() -> Unit)?, modifier: Modifier = Modifier) {
    val avance by animateFloatAsState(if (elegida) 1f else 0f, tween(180, easing = FastOutSlowInEasing), label = "opcion")
    Box(
        modifier = modifier
            .clip(CircleShape)
            .then(
                if (alElegir != null) {
                    Modifier.selectable(selected = elegida, role = Role.RadioButton, onClick = alElegir)
                } else {
                    Modifier
                },
            )
            .padding(12.dp)
            .size(22.dp)
            .border(1.5.dp, lerp(Paleta.TextoTenue, Paleta.Oro, avance), CircleShape)
            .padding(5.dp)
            .graphicsLayer {
                scaleX = avance
                scaleY = avance
            }
            .clip(CircleShape)
            .drawBehind { drawRect(Degradados.oro) },
    )
}

/** Renglón con una opción única y su texto: se elige tocando cualquier parte. */
@Composable
fun FilaOpcion(texto: String, elegida: Boolean, alElegir: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .selectable(selected = elegida, role = Role.RadioButton, onClick = alElegir)
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OpcionShalom(elegida = elegida, alElegir = null)
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = if (elegida) Paleta.Marfil else Paleta.TextoSecundario,
        )
    }
}

/** Renglón con una casilla y su texto: se marca tocando cualquier parte. */
@Composable
fun FilaCasilla(texto: String, marcada: Boolean, alCambiar: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .toggleable(value = marcada, role = Role.Checkbox, onValueChange = alCambiar)
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CasillaShalom(marcada = marcada, alCambiar = null)
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = if (marcada) Paleta.Marfil else Paleta.TextoSecundario,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Contador con − y + (stock, ingresos de mercadería)
// ---------------------------------------------------------------------------------------------

/** Contador con − y +, para cantidades (stock, ingresos). El número también se puede escribir. */
@Composable
fun ContadorShalom(
    valor: Int,
    alCambiar: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minimo: Int = 0,
    maximo: Int = 9_999,
    descripcion: String = "Cantidad",
) {
    // Lo que se ve escrito; vuelve al valor cuando cambia desde afuera (por ejemplo, con los botones).
    var texto by remember(valor) { mutableStateOf(valor.toString()) }
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    val forma = RoundedCornerShape(14.dp)
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        BotonContador(IconosShalom.Menos, "Restar uno ($descripcion)", habilitado = valor > minimo) {
            alCambiar((valor - 1).coerceIn(minimo, maximo))
        }
        BasicTextField(
            value = texto,
            onValueChange = { nuevo ->
                val digitos = nuevo.filter(Char::isDigit).take(4)
                texto = digitos
                digitos.toIntOrNull()?.let { alCambiar(it.coerceIn(minimo, maximo)) }
            },
            singleLine = true,
            textStyle = Estilos.cifraChica.copy(fontSize = 21.sp, lineHeight = 26.sp, color = Paleta.Marfil, textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            interactionSource = interaccion,
            cursorBrush = SolidColor(Paleta.Oro),
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .width(62.dp),
            decorationBox = { campo ->
                Box(
                    modifier = Modifier
                        .height(46.dp)
                        .clip(forma)
                        .background(if (enfocado) Paleta.SuperficieAlta else Paleta.Superficie)
                        .border(1.dp, if (enfocado) Degradados.oroHorizontal else SolidColor(Paleta.Borde), forma),
                    contentAlignment = Alignment.Center,
                ) { campo() }
            },
        )
        BotonContador(IconosShalom.Agregar, "Sumar uno ($descripcion)", habilitado = valor < maximo) {
            alCambiar((valor + 1).coerceIn(minimo, maximo))
        }
    }
}

@Composable
private fun BotonContador(icono: ImageVector, descripcion: String, habilitado: Boolean, alTocar: () -> Unit) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .graphicsLayer { alpha = if (habilitado) 1f else 0.35f }
            .clip(CircleShape)
            .background(Paleta.Superficie)
            .border(1.dp, Degradados.bordeTarjeta, CircleShape)
            .clickable(enabled = habilitado, onClickLabel = descripcion, onClick = alTocar)
            .semantics { contentDescription = descripcion },
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icono, contentDescription = null, tint = Paleta.OroClaro, modifier = Modifier.size(20.dp))
    }
}
