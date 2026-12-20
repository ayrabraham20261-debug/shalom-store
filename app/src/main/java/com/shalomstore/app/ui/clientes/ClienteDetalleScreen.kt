package com.shalomstore.app.ui.clientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.TextAlign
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
import com.shalomstore.app.ui.componentes.BarraAvance
import com.shalomstore.app.ui.componentes.BotonRedondo
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.DialogoConfirmar
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.FilaDato
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.InsigniaCaja
import com.shalomstore.app.ui.componentes.MenuShalom
import com.shalomstore.app.ui.componentes.OpcionMenu
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.Pildora
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.Separador
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TextoDorado
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.aparecer
import com.shalomstore.app.ui.navegacion.RutaClienteDetalle
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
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
                BotonRedondo(icono = IconosShalom.Editar, descripcion = "Editar", alTocar = { alEditar(viewModel.clienteId) })
                Spacer(Modifier.width(8.dp))
                Box {
                    BotonRedondo(icono = IconosShalom.Opciones, descripcion = "Más opciones", alTocar = { menuAbierto = true })
                    MenuShalom(abierto = menuAbierto, alCerrar = { menuAbierto = false }) {
                        OpcionMenu(
                            texto = if (datos?.estado == EstadoCliente.BLOQUEADO) "Desbloquear" else "Bloquear (no paga)",
                            icono = IconosShalom.Candado,
                            alTocar = {
                                menuAbierto = false
                                viewModel.alternarBloqueo()
                            },
                        )
                        OpcionMenu(
                            texto = "Dar de baja",
                            icono = IconosShalom.Borrar,
                            peligrosa = true,
                            alTocar = {
                                menuAbierto = false
                                confirmarBaja = true
                            },
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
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
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { EncabezadoCliente(datos, Modifier.aparecer(0)) }
            item { TarjetaSaldo(saldo, Modifier.aparecer(1)) }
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
private fun EncabezadoCliente(cliente: ClienteDetalle, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FotoRedonda(ruta = cliente.fotoRuta, nombre = cliente.nombre, tamano = 96.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            text = cliente.nombre,
            style = MaterialTheme.typography.headlineMedium,
            color = Paleta.Marfil,
            textAlign = TextAlign.Center,
        )
        cliente.apodo?.let {
            Text(text = "“$it”", style = MaterialTheme.typography.bodyMedium, color = Paleta.TextoSecundario)
        }
        cliente.usuarioTiktok?.let {
            Text(text = "@$it", style = MaterialTheme.typography.bodyLarge, color = Paleta.OroClaro)
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            InsigniaCaja(numero = cliente.numeroCaja, grande = true)
            if (cliente.estado == EstadoCliente.BLOQUEADO) {
                Pildora(texto = "Bloqueado", color = Paleta.Coral, icono = IconosShalom.Candado)
            }
        }
    }
}

/** Saldo de la caja: lo que debe en grande, lo comprado y lo pagado, y cuánto ya pagó. */
@Composable
fun TarjetaSaldo(saldo: SaldoCliente, modifier: Modifier = Modifier) {
    val debe = saldo.saldo > 0
    val aFavor = saldo.saldo < 0
    TarjetaShalom(modifier = modifier.fillMaxWidth(), destacada = debe, relleno = PaddingValues(20.dp)) {
        Rotulo(
            texto = when {
                debe -> "Debe"
                aFavor -> "Saldo a favor"
                else -> "Saldo"
            },
            color = if (debe) Paleta.OroClaro else Paleta.TextoSecundario,
        )
        Spacer(Modifier.height(4.dp))
        val monto = Dinero.formatear(kotlin.math.abs(saldo.saldo))
        when {
            debe -> Text(monto, style = Estilos.cifraGrande, color = Paleta.Coral)
            aFavor -> Text(monto, style = Estilos.cifraGrande, color = Paleta.Jade)
            else -> TextoDorado(texto = monto, estilo = Estilos.cifraGrande)
        }
        if (saldo.totalCargos > 0) {
            Spacer(Modifier.height(14.dp))
            val pagado = (saldo.totalPagado.toFloat() / saldo.totalCargos).coerceIn(0f, 1f)
            BarraAvance(fraccion = pagado)
            Spacer(Modifier.height(6.dp))
            Rotulo("Pagado ${(pagado * 100).toInt()} %", color = Paleta.TextoTenue)
        }
        Spacer(Modifier.height(10.dp))
        Separador()
        Spacer(Modifier.height(6.dp))
        FilaDato("Compras y envíos", Dinero.formatear(saldo.totalCargos))
        FilaDato("Pagado", Dinero.formatear(saldo.totalPagado))
    }
}

@Composable
private fun TarjetaDatosCliente(cliente: ClienteDetalle) {
    TituloSeccion("Datos")
    TarjetaShalom(modifier = Modifier.fillMaxWidth()) {
        FilaDato("Teléfono", cliente.telefono ?: "—")
        FilaDato("Dirección", cliente.direccion ?: "—")
        FilaDato("Localidad", cliente.localidad ?: "—")
        FilaDato("Cliente desde", Fechas.fecha(cliente.creadoEn))
        cliente.notas?.let {
            Spacer(Modifier.height(8.dp))
            Rotulo("Notas", color = Paleta.OroClaro)
            Spacer(Modifier.height(4.dp))
            Text(text = it, style = MaterialTheme.typography.bodyMedium, color = Paleta.Marfil)
        }
    }
}
