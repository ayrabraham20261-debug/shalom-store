package com.shalomstore.app.ui.usuarios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.Rol
import com.shalomstore.app.domain.modelo.DatosUsuario
import com.shalomstore.app.domain.reglas.ReglasUsuarios
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.domain.repositorio.UsuariosRepositorio
import com.shalomstore.app.ui.componentes.BotonDorado
import com.shalomstore.app.ui.componentes.CampoPin
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.InterruptorShalom
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.SelectorOpciones
import com.shalomstore.app.ui.componentes.Separador
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.navegacion.RutaUsuarioForm
import com.shalomstore.app.ui.tema.IconosShalom
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FormUsuario(
    val cargando: Boolean = false,
    val nombre: String = "",
    val rol: Rol = Rol.VENDEDOR,
    val permisos: Set<Permiso> = Rol.VENDEDOR.permisosPorDefecto(),
    val activo: Boolean = true,
    val pin: String = "",
    val confirmacion: String = "",
) {
    /** Rol que queda guardado: si se tocaron permisos sueltos, pasa a "Personalizado". */
    val rolFinal: Rol get() = ReglasUsuarios.rolFinal(rol, permisos)
}

@HiltViewModel
class UsuarioFormViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val usuarios: UsuariosRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    val usuarioId: String? = estadoGuardado.toRoute<RutaUsuarioForm>().usuarioId
    private val editor = sesion.actual()

    private val _form = MutableStateFlow(FormUsuario(cargando = usuarioId != null))
    val form: StateFlow<FormUsuario> = _form.asStateFlow()

    private val canalGuardado = Channel<Unit>(Channel.BUFFERED)
    val guardado: Flow<Unit> = canalGuardado.receiveAsFlow()

    init {
        if (usuarioId != null) {
            viewModelScope.launch {
                val usuario = usuarios.usuario(usuarioId)
                if (usuario == null) {
                    avisar("Ese usuario ya no existe.")
                    canalGuardado.send(Unit)
                } else {
                    _form.value = FormUsuario(
                        nombre = usuario.nombre,
                        rol = usuario.rol,
                        permisos = usuario.permisos,
                        activo = usuario.activo,
                    )
                }
            }
        }
    }

    /** Un permiso se puede dar solo si quien edita también lo tiene. */
    fun puedeDar(permiso: Permiso): Boolean = editor.puede(permiso)

    fun cambiarNombre(texto: String) = _form.update { it.copy(nombre = texto) }
    fun cambiarPin(texto: String) = _form.update { it.copy(pin = texto) }
    fun cambiarConfirmacion(texto: String) = _form.update { it.copy(confirmacion = texto) }
    fun cambiarActivo(activo: Boolean) = _form.update { it.copy(activo = activo) }

    fun elegirRol(rol: Rol) = _form.update {
        it.copy(rol = rol, permisos = if (rol == Rol.PERSONALIZADO) it.permisos else rol.permisosPorDefecto().filter(::puedeDar).toSet())
    }

    fun alternarPermiso(permiso: Permiso) = _form.update {
        if (!puedeDar(permiso)) it else it.copy(permisos = if (permiso in it.permisos) it.permisos - permiso else it.permisos + permiso)
    }

    fun guardar() = ejecutar {
        val actual = _form.value
        val pinNuevo = if (usuarioId == null || actual.pin.isNotEmpty()) {
            ReglasUsuarios.validarPin(actual.pin, actual.confirmacion)
            actual.pin
        } else {
            null
        }
        usuarios.guardar(
            id = usuarioId,
            datos = DatosUsuario(nombre = actual.nombre, rol = actual.rol, permisos = actual.permisos, activo = actual.activo),
            pinNuevo = pinNuevo,
        )
        avisar(if (usuarioId == null) "Empleado agregado" else "Cambios guardados")
        canalGuardado.send(Unit)
    }
}

@Composable
fun UsuarioFormScreen(alVolver: () -> Unit, viewModel: UsuarioFormViewModel = hiltViewModel()) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    EfectoMensajes(viewModel.mensajes, snackbar)
    LaunchedEffect(viewModel) { viewModel.guardado.collect { alVolver() } }
    val esNuevo = viewModel.usuarioId == null

    PantallaInterna(titulo = if (esNuevo) "Nuevo empleado" else "Editar empleado", alVolver = alVolver, snackbar = snackbar) { relleno ->
        if (form.cargando) {
            CargandoCentro(Modifier.padding(relleno))
            return@PantallaInterna
        }
        Column(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CampoTexto(valor = form.nombre, alCambiar = viewModel::cambiarNombre, etiqueta = "Nombre")
            SelectorOpciones(
                etiqueta = "Rol",
                opciones = ReglasUsuarios.ROLES_EMPLEADOS,
                seleccion = form.rolFinal,
                texto = { it.etiqueta },
                alElegir = viewModel::elegirRol,
            )
            Text(
                "El rol marca los permisos de base. Podés prender o apagar cada permiso; si lo hacés, el rol queda como “Personalizado”.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TituloSeccion("Permisos")
            TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(vertical = 6.dp)) {
                Column {
                    Permiso.entries.forEachIndexed { indice, permiso ->
                        if (indice > 0) Separador(Modifier.padding(horizontal = 16.dp))
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                permiso.descripcion,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (viewModel.puedeDar(permiso)) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(12.dp))
                            InterruptorShalom(
                                activado = permiso in form.permisos,
                                alCambiar = { viewModel.alternarPermiso(permiso) },
                                habilitado = viewModel.puedeDar(permiso),
                            )
                        }
                    }
                }
            }

            TituloSeccion(if (esNuevo) "PIN para entrar" else "Cambiar PIN (opcional)")
            CampoPin(valor = form.pin, alCambiar = viewModel::cambiarPin, etiqueta = "PIN (4 a 6 números)")
            CampoPin(valor = form.confirmacion, alCambiar = viewModel::cambiarConfirmacion, etiqueta = "Repetí el PIN")

            if (!esNuevo) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Activo", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Si lo desactivás, no puede entrar más, pero todo lo que hizo queda registrado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    InterruptorShalom(activado = form.activo, alCambiar = viewModel::cambiarActivo)
                }
            }

            BotonDorado(
                texto = if (esNuevo) "Agregar empleado" else "Guardar cambios",
                alTocar = viewModel::guardar,
                icono = IconosShalom.Check,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
