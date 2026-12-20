package com.shalomstore.app.ui.acceso

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.util.Pin
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.Usuario
import com.shalomstore.app.domain.reglas.ReglasUsuarios
import com.shalomstore.app.domain.repositorio.AccesoRepositorio
import com.shalomstore.app.domain.repositorio.TiendaRepositorio
import com.shalomstore.app.ui.componentes.CampoPin
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.FileteDorado
import com.shalomstore.app.ui.componentes.FondoShalom
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TextoDorado
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.aparecer
import com.shalomstore.app.ui.tema.Degradados
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Monograma
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Código de recuperación nuevo que hay que mostrar, y con qué PIN entrar después. */
data class CodigoNuevo(val codigo: String, val usuarioId: String, val pin: String)

@HiltViewModel
class AccesoViewModel @Inject constructor(
    private val acceso: AccesoRepositorio,
    tienda: TiendaRepositorio,
) : ViewModelBase() {

    val perfiles: StateFlow<List<Usuario>?> = acceso.observarPerfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val nombreTienda: StateFlow<String> = tienda.observarConfig().map { it.nombre }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _verificando = MutableStateFlow(false)
    val verificando: StateFlow<Boolean> = _verificando.asStateFlow()

    private val _codigoNuevo = MutableStateFlow<CodigoNuevo?>(null)
    val codigoNuevo: StateFlow<CodigoNuevo?> = _codigoNuevo.asStateFlow()

    private fun intentar(bloque: suspend () -> Unit) {
        if (_verificando.value) return
        viewModelScope.launch {
            _verificando.value = true
            // Se limpia antes de probar: si el PIN vuelve a estar mal, el aviso aparece de nuevo (y los puntos tiemblan).
            _error.value = null
            try {
                bloque()
                _error.value = null
            } catch (e: ErrorDeNegocio) {
                _error.value = e.message
            } catch (e: Exception) {
                _error.value = "No se pudo entrar. Probá de nuevo."
            } finally {
                _verificando.value = false
            }
        }
    }

    fun ingresar(usuarioId: String, pin: String) = intentar { acceso.ingresar(usuarioId, pin) }

    fun recuperar(usuarioId: String, codigo: String, pin: String, confirmacion: String) = intentar {
        ReglasUsuarios.validarPin(pin, confirmacion)
        _codigoNuevo.value = CodigoNuevo(acceso.recuperarDueno(codigo, pin), usuarioId, pin)
    }

    /** Después de anotar el código nuevo, entra con el PIN que acaba de poner. */
    fun codigoAnotado() {
        val pendiente = _codigoNuevo.value ?: return
        _codigoNuevo.value = null
        ingresar(pendiente.usuarioId, pendiente.pin)
    }

    fun limpiarError() {
        _error.value = null
    }
}

/** "¿Quién usa el celular?": se elige el perfil y se pone el PIN. */
@Composable
fun AccesoScreen(viewModel: AccesoViewModel = hiltViewModel()) {
    val perfiles by viewModel.perfiles.collectAsStateWithLifecycle()
    val nombreTienda by viewModel.nombreTienda.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val verificando by viewModel.verificando.collectAsStateWithLifecycle()
    val codigoNuevo by viewModel.codigoNuevo.collectAsStateWithLifecycle()
    var elegido by remember { mutableStateOf<Usuario?>(null) }
    var recuperando by remember { mutableStateOf(false) }

    FondoShalom {
        val lista = perfiles
        if (lista == null) {
            CargandoCentro(Modifier.fillMaxSize())
            return@FondoShalom
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Monograma(tamano = 62.dp)
            Text(
                text = nombreTienda.uppercase(),
                style = Estilos.marca.copy(fontSize = 24.sp, letterSpacing = 6.sp),
                color = Paleta.Champagne,
                textAlign = TextAlign.Center,
            )
            FileteDorado()
            val usuario = elegido?.takeIf { e -> lista.any { it.id == e.id } }
            if (usuario == null) {
                Spacer(Modifier.height(6.dp))
                Text("¿Quién usa el celular?", style = MaterialTheme.typography.titleLarge, color = Paleta.Marfil)
                Rotulo("Elegí tu perfil para entrar")
                Spacer(Modifier.height(4.dp))
                lista.chunked(2).forEachIndexed { numeroFila, fila ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                        fila.forEachIndexed { columna, perfil ->
                            TarjetaPerfil(perfil, Modifier.weight(1f).aparecer(numeroFila * 2 + columna)) {
                                viewModel.limpiarError()
                                elegido = perfil
                            }
                        }
                        if (fila.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                TecladoPin(
                    usuario = usuario,
                    error = error,
                    verificando = verificando,
                    alEntrar = { pin -> viewModel.ingresar(usuario.id, pin) },
                    alVolver = {
                        viewModel.limpiarError()
                        elegido = null
                    },
                    alOlvidar = if (usuario.esDueno) ({ viewModel.limpiarError(); recuperando = true }) else null,
                )
            }
        }
    }

    val dueno = elegido
    if (recuperando && dueno != null && codigoNuevo == null) {
        DialogoRecuperar(
            error = error,
            verificando = verificando,
            alConfirmar = { codigo, pin, confirmacion -> viewModel.recuperar(dueno.id, codigo, pin, confirmacion) },
            alCancelar = {
                viewModel.limpiarError()
                recuperando = false
            },
        )
    }
    codigoNuevo?.let { nuevo ->
        DialogoCodigoRecuperacion(
            codigo = nuevo.codigo,
            alAceptar = {
                recuperando = false
                viewModel.codigoAnotado()
            },
        )
    }
}

@Composable
private fun TarjetaPerfil(perfil: Usuario, modifier: Modifier = Modifier, alTocar: () -> Unit) {
    TarjetaShalom(
        modifier = modifier,
        alTocar = alTocar,
        destacada = perfil.esDueno,
        relleno = PaddingValues(horizontal = 12.dp, vertical = 20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FotoRedonda(ruta = null, nombre = perfil.nombre, tamano = 60.dp)
            Text(
                text = perfil.nombre,
                style = MaterialTheme.typography.titleMedium,
                color = Paleta.Marfil,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Rotulo(perfil.rol.etiqueta, color = if (perfil.esDueno) Paleta.Oro else Paleta.TextoSecundario)
        }
    }
}

/** Puntos del PIN: se llenan de oro a medida que se escribe; tiemblan si el PIN está mal. */
@Composable
private fun PuntosPin(cantidad: Int, error: String?) {
    val sacudida = remember { Animatable(0f) }
    LaunchedEffect(error) {
        if (error != null) {
            for (x in listOf(16f, -13f, 10f, -7f, 4f, 0f)) sacudida.animateTo(x, tween(45))
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(36.dp)
            .graphicsLayer { translationX = sacudida.value.dp.toPx() },
    ) {
        val total = maxOf(Pin.LARGO_MINIMO, cantidad)
        repeat(total) { i ->
            val lleno = i < cantidad
            val escala by animateFloatAsState(if (lleno) 1f else 0.72f, tween(180), label = "punto")
            Box(
                Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        scaleX = escala
                        scaleY = escala
                    }
                    .clip(CircleShape)
                    .then(
                        if (lleno) {
                            Modifier.background(Degradados.oro)
                        } else {
                            Modifier.border(1.2.dp, Paleta.Oro.copy(alpha = 0.55f), CircleShape)
                        },
                    ),
            )
        }
    }
}

/** Tecla redonda del teclado: número en Gloock con borde dorado finito. */
@Composable
private fun TeclaPin(
    modifier: Modifier = Modifier,
    habilitada: Boolean = true,
    dorada: Boolean = false,
    descripcion: String? = null,
    alTocar: () -> Unit,
    contenido: @Composable () -> Unit,
) {
    val interaccion = remember { MutableInteractionSource() }
    val presionada by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionada) 0.92f else 1f, tween(120), label = "tecla")
    // La tecla dorada (Entrar) solo se enciende cuando el PIN está completo; si no, queda oscura.
    val enOro = dorada && habilitada
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(74.dp)
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
                alpha = if (habilitada || dorada) 1f else 0.35f
            }
            .clip(CircleShape)
            .background(if (enOro) Degradados.oro else Degradados.tarjeta)
            .border(1.dp, if (enOro) Degradados.oro else Degradados.bordeTarjeta, CircleShape)
            .clickable(
                enabled = habilitada,
                interactionSource = interaccion,
                indication = ripple(color = if (enOro) Paleta.SobreOro else Paleta.Oro),
                role = Role.Button,
                onClickLabel = descripcion,
                onClick = alTocar,
            ),
    ) {
        contenido()
    }
}

@Composable
private fun TecladoPin(
    usuario: Usuario,
    error: String?,
    verificando: Boolean,
    alEntrar: (String) -> Unit,
    alVolver: () -> Unit,
    alOlvidar: (() -> Unit)?,
) {
    var pin by remember(usuario.id) { mutableStateOf("") }
    val vibracion = LocalHapticFeedback.current
    Spacer(Modifier.height(4.dp))
    FotoRedonda(ruta = null, nombre = usuario.nombre, tamano = 72.dp)
    Text("Hola, ${usuario.nombre}", style = MaterialTheme.typography.headlineSmall, color = Paleta.Marfil, textAlign = TextAlign.Center)
    Rotulo("Ingresá tu PIN")
    PuntosPin(cantidad = pin.length, error = error)
    Text(
        text = error.orEmpty(),
        color = Paleta.Coral,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.heightIn(min = 20.dp),
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                fila.forEach { numero ->
                    TeclaPin(habilitada = !verificando, alTocar = {
                        if (pin.length < Pin.LARGO_MAXIMO) {
                            vibracion.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            pin += numero
                        }
                    }) {
                        Text(numero, style = Estilos.cifra.copy(fontSize = 28.sp), color = Paleta.Marfil)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
            TeclaPin(habilitada = !verificando && pin.isNotEmpty(), descripcion = "Borrar", alTocar = { pin = pin.dropLast(1) }) {
                Text("BORRAR", style = Estilos.rotulo.copy(fontSize = 10.sp, letterSpacing = 1.4.sp), color = Paleta.TextoSecundario)
            }
            TeclaPin(habilitada = !verificando, alTocar = {
                if (pin.length < Pin.LARGO_MAXIMO) {
                    vibracion.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    pin += "0"
                }
            }) {
                Text("0", style = Estilos.cifra.copy(fontSize = 28.sp), color = Paleta.Marfil)
            }
            TeclaPin(
                habilitada = !verificando && Pin.esValido(pin),
                dorada = true,
                descripcion = "Entrar",
                alTocar = {
                    if (Pin.esValido(pin)) {
                        alEntrar(pin)
                        pin = ""
                    }
                },
            ) {
                Icon(
                    imageVector = IconosShalom.Check,
                    contentDescription = "Entrar",
                    tint = if (!verificando && Pin.esValido(pin)) Paleta.SobreOro else Paleta.TextoTenue,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
    Spacer(Modifier.height(4.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = alVolver) { Text("Elegir otro usuario") }
        if (alOlvidar != null) TextButton(onClick = alOlvidar) { Text("¿Olvidaste el PIN?") }
    }
    Spacer(Modifier.size(8.dp))
}

@Composable
private fun DialogoRecuperar(
    error: String?,
    verificando: Boolean,
    alConfirmar: (codigo: String, pin: String, confirmacion: String) -> Unit,
    alCancelar: () -> Unit,
) {
    var codigo by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Recuperar acceso") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Escribí el código de recuperación que anotaste cuando pusiste tu PIN (por ejemplo K7MQ-3XPA).")
                CampoTexto(valor = codigo, alCambiar = { codigo = it.uppercase() }, etiqueta = "Código de recuperación")
                CampoPin(valor = pin, alCambiar = { pin = it }, etiqueta = "PIN nuevo")
                CampoPin(valor = confirmacion, alCambiar = { confirmacion = it }, etiqueta = "Repetí el PIN nuevo")
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = { alConfirmar(codigo, pin, confirmacion) }, enabled = !verificando && codigo.isNotBlank()) {
                Text("Cambiar PIN")
            }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}

/** Muestra el código de recuperación del dueño/a para que lo anote en papel. */
@Composable
fun DialogoCodigoRecuperacion(codigo: String, alAceptar: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Anotá este código") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Si algún día te olvidás tu PIN, con este código vas a poder entrar y poner uno nuevo. Anotalo en papel y guardalo.")
                TextoDorado(codigo, Estilos.cifra.copy(letterSpacing = 3.sp))
                Text(
                    "No se vuelve a mostrar. Sin el código ni el PIN no se puede entrar como dueño/a.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        confirmButton = { TextButton(onClick = alAceptar) { Text("Ya lo anoté") } },
    )
}
