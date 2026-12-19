package com.shalomstore.app.ui.usuarios

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.domain.modelo.Usuario
import com.shalomstore.app.domain.reglas.ReglasUsuarios
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.domain.repositorio.UsuariosRepositorio
import com.shalomstore.app.ui.acceso.DialogoCodigoRecuperacion
import com.shalomstore.app.ui.componentes.CampoPin
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class UsuariosViewModel @Inject constructor(
    private val usuarios: UsuariosRepositorio,
    private val sesion: SesionRepositorio,
) : ViewModelBase() {

    val lista: StateFlow<List<Usuario>?> = usuarios.observarUsuarios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val puedeGestionar: Boolean get() = sesion.actual().puede(Permiso.GESTIONAR_USUARIOS)
    val usuarioActualId: String? get() = sesion.actual().usuarioId

    private val _codigo = MutableStateFlow<String?>(null)
    val codigo: StateFlow<String?> = _codigo.asStateFlow()

    fun activar(nombre: String, pin: String, confirmacion: String, alTerminar: () -> Unit) = ejecutar {
        ReglasUsuarios.validarPin(pin, confirmacion)
        _codigo.value = usuarios.activarPerfiles(nombre, pin)
        alTerminar()
    }

    fun codigoAnotado() {
        _codigo.value = null
        avisar("Perfiles activados. Ahora podés agregar a tu equipo.")
    }

    fun cambiarPin(usuario: Usuario, pin: String, confirmacion: String, alTerminar: () -> Unit) = ejecutar {
        ReglasUsuarios.validarPin(pin, confirmacion)
        usuarios.cambiarPin(usuario.id, pin)
        avisar("PIN de ${usuario.nombre} cambiado")
        alTerminar()
    }
}

@Composable
fun UsuariosScreen(
    alVolver: () -> Unit,
    alNuevo: () -> Unit,
    alEditar: (String) -> Unit,
    viewModel: UsuariosViewModel = hiltViewModel(),
) {
    val lista by viewModel.lista.collectAsStateWithLifecycle()
    val codigo by viewModel.codigo.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var activando by remember { mutableStateOf(false) }
    var cambiandoPin by remember { mutableStateOf<Usuario?>(null) }
    EfectoMensajes(viewModel.mensajes, snackbar)

    val usuarios = lista
    val dueno = usuarios?.firstOrNull { it.esDueno && it.tienePin }
    val perfilesActivos = dueno != null

    PantallaInterna(
        titulo = "Usuarios y permisos",
        alVolver = alVolver,
        snackbar = snackbar,
        botonFlotante = {
            if (perfilesActivos && viewModel.puedeGestionar) {
                ExtendedFloatingActionButton(
                    onClick = alNuevo,
                    icon = { Icon(imageVector = Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Agregar empleado") },
                )
            }
        },
    ) { relleno ->
        if (usuarios == null) {
            CargandoCentro(Modifier.padding(relleno))
            return@PantallaInterna
        }
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!perfilesActivos) {
                item { TarjetaActivar(alActivar = { activando = true }) }
                return@LazyColumn
            }
            item {
                Text(
                    "Cada persona entra con su PIN. Lo que puede hacer depende de sus permisos: por ejemplo, " +
                        "una vendedora puede apartar y cobrar pero no ve costos ni ganancias.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item { TituloSeccion("Equipo") }
            items(usuarios, key = { it.id }) { usuario ->
                val esYo = usuario.id == viewModel.usuarioActualId
                val editable = viewModel.puedeGestionar && (!usuario.esDueno || esYo)
                Card(modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = {
                            Text(
                                usuario.nombre + if (esYo) " (vos)" else "",
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        supportingContent = {
                            Text(
                                buildString {
                                    append(usuario.rol.etiqueta)
                                    if (!usuario.activo) append(" · desactivado")
                                    if (!usuario.tienePin) append(" · sin PIN en este celular")
                                },
                            )
                        },
                        leadingContent = { FotoRedonda(ruta = null, nombre = usuario.nombre, tamano = 40.dp) },
                        trailingContent = {
                            if (esYo || (viewModel.puedeGestionar && !usuario.esDueno)) {
                                TextButton(onClick = { cambiandoPin = usuario }) { Text("PIN") }
                            }
                        },
                        modifier = if (editable && !usuario.esDueno) Modifier.clickable { alEditar(usuario.id) } else Modifier,
                    )
                }
            }
            if (usuarios.size == 1) {
                item {
                    EstadoVacio(
                        titulo = "Todavía no hay empleados",
                        texto = "Tocá “Agregar empleado” para que tu equipo entre con su propio PIN.",
                    )
                }
            }
        }
    }

    if (activando) {
        DialogoActivar(
            alConfirmar = { nombre, pin, confirmacion -> viewModel.activar(nombre, pin, confirmacion) { activando = false } },
            alCancelar = { activando = false },
        )
    }
    codigo?.let { DialogoCodigoRecuperacion(codigo = it, alAceptar = viewModel::codigoAnotado) }
    cambiandoPin?.let { usuario ->
        DialogoCambiarPin(
            usuario = usuario,
            alConfirmar = { pin, confirmacion -> viewModel.cambiarPin(usuario, pin, confirmacion) { cambiandoPin = null } },
            alCancelar = { cambiandoPin = null },
        )
    }
}

@Composable
private fun TarjetaActivar(alActivar: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Perfiles con PIN", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Si otras personas usan este celular (por ejemplo, para anotar en el live), activá los perfiles: " +
                    "vos ponés tu PIN de dueño/a y después agregás a cada empleado con su PIN y sus permisos.",
            )
            Text(
                "Desde ese momento, al abrir la app se elige quién la usa. Cada cambio queda registrado con su nombre.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            Button(onClick = alActivar, modifier = Modifier.fillMaxWidth()) { Text("Activar perfiles") }
        }
    }
}

@Composable
private fun DialogoActivar(alConfirmar: (String, String, String) -> Unit, alCancelar: () -> Unit) {
    var nombre by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Tu perfil de dueño/a") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoTexto(valor = nombre, alCambiar = { nombre = it }, etiqueta = "Tu nombre")
                CampoPin(valor = pin, alCambiar = { pin = it }, etiqueta = "PIN (4 a 6 números)")
                CampoPin(valor = confirmacion, alCambiar = { confirmacion = it }, etiqueta = "Repetí el PIN")
            }
        },
        confirmButton = {
            TextButton(onClick = { alConfirmar(nombre, pin, confirmacion) }, enabled = nombre.isNotBlank() && pin.isNotEmpty()) {
                Text("Activar")
            }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}

@Composable
private fun DialogoCambiarPin(usuario: Usuario, alConfirmar: (String, String) -> Unit, alCancelar: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("PIN de ${usuario.nombre}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoPin(valor = pin, alCambiar = { pin = it }, etiqueta = "PIN nuevo")
                CampoPin(valor = confirmacion, alCambiar = { confirmacion = it }, etiqueta = "Repetí el PIN nuevo")
            }
        },
        confirmButton = { TextButton(onClick = { alConfirmar(pin, confirmacion) }, enabled = pin.isNotEmpty()) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}
