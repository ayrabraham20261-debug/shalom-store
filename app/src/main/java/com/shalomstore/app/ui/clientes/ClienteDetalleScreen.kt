package com.shalomstore.app.ui.clientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.shalomstore.app.core.modelo.EstadoCliente
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.modelo.ClienteDetalle
import com.shalomstore.app.domain.modelo.SaldoCliente
import com.shalomstore.app.domain.repositorio.ClientesRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.DialogoConfirmar
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.FilaDato
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.InsigniaCaja
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.navegacion.RutaClienteDetalle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ClienteDetalleViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val clientes: ClientesRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    val puedeGestionar: Boolean = sesion.actual().puede(Permiso.GESTIONAR_CLIENTES)

    val clienteId: String = estadoGuardado.toRoute<RutaClienteDetalle>().clienteId

    val cliente: StateFlow<ClienteDetalle?> = clientes.observarCliente(clienteId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val saldo: StateFlow<SaldoCliente> = clientes.observarSaldo(clienteId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SaldoCliente())

    private val canalCerrar = Channel<Unit>(Channel.BUFFERED)
    val cerrar: Flow<Unit> = canalCerrar.receiveAsFlow()

    fun alternarBloqueo() {
        val actual = cliente.value ?: return
        val nuevo = if (actual.estado == EstadoCliente.ACTIVO) EstadoCliente.BLOQUEADO else EstadoCliente.ACTIVO
        ejecutar {
            clientes.cambiarEstado(clienteId, nuevo)
            avisar(if (nuevo == EstadoCliente.BLOQUEADO) "Cliente bloqueado" else "Cliente desbloqueado")
        }
    }

    fun darDeBaja() {
        ejecutar {
            clientes.darDeBaja(clienteId)
            canalCerrar.send(Unit)
        }
    }
}

@Composable
fun ClienteDetalleScreen(
    alVolver: () -> Unit,
    alEditar: (String) -> Unit,
    viewModel: ClienteDetalleViewModel = hiltViewModel(),
) {
    val cliente by viewModel.cliente.collectAsStateWithLifecycle()
    val saldo by viewModel.saldo.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var menuAbierto by remember { mutableStateOf(false) }
    var confirmarBaja by remember { mutableStateOf(false) }
    EfectoMensajes(viewModel.mensajes, snackbar)
    LaunchedEffect(viewModel) { viewModel.cerrar.collect { alVolver() } }

    val datos = cliente
    PantallaInterna(
        titulo = datos?.let { "Caja ${it.numeroCaja}" } ?: "Cliente",
        alVolver = alVolver,
        snackbar = snackbar,
        acciones = {
            if (viewModel.puedeGestionar) {
                IconButton(onClick = { alEditar(viewModel.clienteId) }) {
                    Icon(imageVector = Icons.Filled.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = { menuAbierto = true }) {
                    Icon(imageVector = Icons.Filled.MoreVert, contentDescription = "Más opciones")
                }
                DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                    DropdownMenuItem(
                        text = { Text(if (datos?.estado == EstadoCliente.BLOQUEADO) "Desbloquear" else "Bloquear (no paga)") },
                        onClick = {
                            menuAbierto = false
                            viewModel.alternarBloqueo()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Dar de baja") },
                        onClick = {
                            menuAbierto = false
                            confirmarBaja = true
                        },
                    )
                }
            }
        },
    ) { relleno ->
        if (datos == null) {
            CargandoCentro(Modifier.padding(relleno))
            return@PantallaInterna
        }
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { EncabezadoCliente(datos) }
            item { TarjetaSaldo(saldo) }
            item { CuentaCliente(cliente = datos, saldo = saldo) }
            item { TarjetaDatosCliente(datos) }
        }
    }

    if (confirmarBaja) {
        DialogoConfirmar(
            titulo = "¿Dar de baja?",
            texto = "El cliente deja de aparecer en las listas. Su número de caja queda reservado y no se vuelve a usar.",
            textoConfirmar = "Dar de baja",
            peligroso = true,
            alConfirmar = {
                confirmarBaja = false
                viewModel.darDeBaja()
            },
            alCancelar = { confirmarBaja = false },
        )
    }
}

@Composable
private fun EncabezadoCliente(cliente: ClienteDetalle) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        FotoRedonda(ruta = cliente.fotoRuta, nombre = cliente.nombre, tamano = 88.dp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = cliente.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            cliente.apodo?.let { Text(text = "“$it”", style = MaterialTheme.typography.bodyMedium) }
            cliente.usuarioTiktok?.let {
                Text(text = "@$it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                InsigniaCaja(numero = cliente.numeroCaja)
                if (cliente.estado == EstadoCliente.BLOQUEADO) {
                    Text(
                        text = "BLOQUEADO",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun TarjetaSaldo(saldo: SaldoCliente, modifier: Modifier = Modifier) {
    val debe = saldo.saldo > 0
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (debe) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            FilaDato("Compras y envíos", Dinero.formatear(saldo.totalCargos))
            FilaDato("Pagado", Dinero.formatear(saldo.totalPagado))
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            FilaDato(
                etiqueta = when {
                    saldo.saldo > 0 -> "Debe"
                    saldo.saldo < 0 -> "Saldo a favor"
                    else -> "Saldo"
                },
                valor = Dinero.formatear(kotlin.math.abs(saldo.saldo)),
                destacado = true,
            )
        }
    }
}

@Composable
private fun TarjetaDatosCliente(cliente: ClienteDetalle) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Datos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FilaDato("Teléfono", cliente.telefono ?: "—")
            FilaDato("Dirección", cliente.direccion ?: "—")
            FilaDato("Localidad", cliente.localidad ?: "—")
            FilaDato("Cliente desde", Fechas.fecha(cliente.creadoEn))
            cliente.notas?.let {
                Text(text = "Notas", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                Text(text = it, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
