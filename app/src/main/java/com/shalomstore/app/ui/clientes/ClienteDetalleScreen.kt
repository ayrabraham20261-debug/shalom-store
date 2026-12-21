package com.shalomstore.app.ui.clientes

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.shalomstore.app.domain.modelo.ResumenCompras
import com.shalomstore.app.domain.modelo.SaldoCliente
import com.shalomstore.app.domain.repositorio.ClientesRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.BarraAvance
import com.shalomstore.app.ui.componentes.BotonContorno
import com.shalomstore.app.ui.componentes.BotonRedondo
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.DialogoConfirmar
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.FilaDato
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.IconoEnCirculo
import com.shalomstore.app.ui.componentes.MedallaCaja
import com.shalomstore.app.ui.componentes.MenuShalom
import com.shalomstore.app.ui.componentes.OpcionMenu
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.Separador
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TextoDorado
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.abrirPerfilTiktok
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
    cuenta: CuentaClienteViewModel = hiltViewModel(),
) {
    val cliente by viewModel.cliente.collectAsStateWithLifecycle()
    val saldo by viewModel.saldo.collectAsStateWithLifecycle()
    val resumen by cuenta.resumen.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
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
            item {
                CarnetCliente(
                    cliente = datos,
                    resumen = resumen,
                    alAbrirTiktok = { usuario -> abrirPerfilTiktok(contexto, usuario) },
                    modifier = Modifier.aparecer(0),
                )
            }
            if (datos.estado == EstadoCliente.BLOQUEADO) {
                item {
                    AvisoBloqueado(
                        alDesbloquear = if (viewModel.puedeGestionar) ({ viewModel.alternarBloqueo() }) else null,
                        modifier = Modifier.aparecer(1),
                    )
                }
            }
            item { TarjetaSaldo(saldo, Modifier.aparecer(1)) }
            item { CuentaCliente(cliente = datos, saldo = saldo, viewModel = cuenta) }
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

/**
 * La ficha del cliente: arriba la foto y el número de caja en grande; abajo el nombre, el apodo,
 * el @ de TikTok (se toca para abrir su perfil) y cómo compra: prendas, lives y última compra.
 */
@Composable
private fun CarnetCliente(
    cliente: ClienteDetalle,
    resumen: ResumenCompras,
    alAbrirTiktok: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ahora = remember { System.currentTimeMillis() }
    TarjetaShalom(modifier = modifier.fillMaxWidth(), relleno = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FotoRedonda(ruta = cliente.fotoRuta, nombre = cliente.nombre, tamano = 88.dp)
            Spacer(Modifier.weight(1f))
            MedallaCaja(numero = cliente.numeroCaja)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = cliente.nombre,
            style = MaterialTheme.typography.headlineMedium,
            color = Paleta.Marfil,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        cliente.apodo?.let {
            Text(text = "“$it”", style = MaterialTheme.typography.bodyMedium, color = Paleta.TextoSecundario)
        }
        cliente.usuarioTiktok?.let { usuario ->
            Row(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClickLabel = "Abrir su perfil de TikTok") { alAbrirTiktok(usuario) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "@$usuario", style = MaterialTheme.typography.bodyLarge, color = Paleta.OroClaro)
                Spacer(Modifier.width(4.dp))
                Icon(imageVector = IconosShalom.Adelante, contentDescription = null, tint = Paleta.OroClaro, modifier = Modifier.size(14.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Separador()
        Spacer(Modifier.height(12.dp))
        Row {
            DatoDelCarnet("Prendas", resumen.prendas.toString(), Modifier.weight(1f))
            DatoDelCarnet("Lives", resumen.lives.toString(), Modifier.weight(1f))
            DatoDelCarnet(
                titulo = "Última compra",
                valor = resumen.ultimaCompra?.let { Fechas.haceCuanto(it, ahora) } ?: "—",
                modifier = Modifier.weight(1.4f),
            )
        }
    }
}

@Composable
private fun DatoDelCarnet(titulo: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = titulo.uppercase(),
            style = Estilos.rotulo.copy(fontSize = 9.sp, letterSpacing = 1.6.sp),
            color = Paleta.TextoTenue,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = valor,
            style = Estilos.cifraChica.copy(fontSize = 17.sp, lineHeight = 22.sp),
            color = Paleta.Champagne,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Si está bloqueado: qué significa y, para quien puede, el botón para desbloquearlo. */
@Composable
private fun AvisoBloqueado(alDesbloquear: (() -> Unit)?, modifier: Modifier = Modifier) {
    TarjetaShalom(modifier = modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoEnCirculo(IconosShalom.Candado, tamano = 40.dp, color = Paleta.Coral)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Cliente bloqueado", style = MaterialTheme.typography.titleSmall, color = Paleta.Marfil)
                Text(
                    text = "No se le pueden apartar prendas en el live hasta desbloquearlo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Paleta.TextoSecundario,
                )
            }
        }
        if (alDesbloquear != null) {
            Spacer(Modifier.height(12.dp))
            BotonContorno(texto = "Desbloquear", alTocar = alDesbloquear, icono = IconosShalom.Candado, modifier = Modifier.fillMaxWidth())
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
