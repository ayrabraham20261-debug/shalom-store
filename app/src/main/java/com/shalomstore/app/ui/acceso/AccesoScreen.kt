package com.shalomstore.app.ui.acceso

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.ViewModelBase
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

    Scaffold { relleno ->
        val lista = perfiles
        if (lista == null) {
            CargandoCentro(Modifier.padding(relleno))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(nombreTienda, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            val usuario = elegido?.takeIf { e -> lista.any { it.id == e.id } }
            if (usuario == null) {
                Text("¿Quién usa el celular?", style = MaterialTheme.typography.titleMedium)
                lista.chunked(2).forEach { fila ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        fila.forEach { perfil ->
                            TarjetaPerfil(perfil, Modifier.weight(1f)) {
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
    ElevatedCard(modifier = modifier.clickable(onClick = alTocar)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FotoRedonda(ruta = null, nombre = perfil.nombre, tamano = 56.dp)
            Text(perfil.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(perfil.rol.etiqueta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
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
    FotoRedonda(ruta = null, nombre = usuario.nombre, tamano = 64.dp)
    Text("Hola, ${usuario.nombre}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Text("Poné tu PIN", style = MaterialTheme.typography.bodyMedium)
    Text(
        text = if (pin.isEmpty()) "· · · ·" else "●".repeat(pin.length),
        fontSize = 28.sp,
        letterSpacing = 6.sp,
        modifier = Modifier.height(40.dp),
    )
    if (error != null) {
        Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
    }
    Column(
        modifier = Modifier.widthIn(max = 320.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val teclas = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "Borrar", "0", "Entrar")
        teclas.chunked(3).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fila.forEach { tecla ->
                    FilledTonalButton(
                        onClick = {
                            when (tecla) {
                                "Borrar" -> pin = pin.dropLast(1)
                                "Entrar" -> if (Pin.esValido(pin)) {
                                    alEntrar(pin)
                                    pin = ""
                                }
                                else -> if (pin.length < Pin.LARGO_MAXIMO) pin += tecla
                            }
                        },
                        enabled = !verificando && (tecla != "Entrar" || Pin.esValido(pin)),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                    ) {
                        Text(tecla, fontSize = if (tecla.length == 1) 22.sp else 14.sp)
                    }
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Text(codigo, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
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
