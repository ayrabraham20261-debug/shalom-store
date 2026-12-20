package com.shalomstore.app.ui.live

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.EstadoCliente
import com.shalomstore.app.core.modelo.EstadoItem
import com.shalomstore.app.core.modelo.EstadoTransmision
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.ErrorSinStock
import com.shalomstore.app.domain.modelo.ClienteResumen
import com.shalomstore.app.domain.modelo.DatosCliente
import com.shalomstore.app.domain.modelo.ItemCajaVista
import com.shalomstore.app.domain.modelo.ProductoResumen
import com.shalomstore.app.domain.modelo.SolicitudApartado
import com.shalomstore.app.domain.modelo.TransmisionResumen
import com.shalomstore.app.domain.modelo.VarianteConStock
import com.shalomstore.app.domain.reglas.ReglasInventario
import com.shalomstore.app.domain.reglas.ReglasVentas
import com.shalomstore.app.domain.repositorio.ClientesRepositorio
import com.shalomstore.app.domain.repositorio.InventarioRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.domain.repositorio.VentasRepositorio
import com.shalomstore.app.ui.componentes.BotonDorado
import com.shalomstore.app.ui.componentes.BotonRedondo
import com.shalomstore.app.ui.componentes.CampoDinero
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.ChipFiltro
import com.shalomstore.app.ui.componentes.DialogoConfirmar
import com.shalomstore.app.ui.componentes.DialogoTexto
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.FotoCuadrada
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.IconoEnCirculo
import com.shalomstore.app.ui.componentes.InsigniaCaja
import com.shalomstore.app.ui.componentes.PantallaPrincipal
import com.shalomstore.app.ui.componentes.Pildora
import com.shalomstore.app.ui.componentes.PulsoEnVivo
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TextoDorado
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.tema.Degradados
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Estado del formulario de apartado rápido. */
data class FormularioLive(
    val textoCliente: String = "",
    val cliente: ClienteResumen? = null,
    val sugerenciasCliente: List<ClienteResumen> = emptyList(),
    val numeroNoEncontrado: Int? = null,
    val textoPrenda: String = "",
    val sugerenciasPrenda: List<ProductoResumen> = emptyList(),
    val producto: ProductoResumen? = null,
    val variantes: List<VarianteConStock> = emptyList(),
    val variante: VarianteConStock? = null,
    val prendaSuelta: Boolean = false,
    val descripcionSuelta: String = "",
    val precio: String = "",
    val cantidad: String = "1",
    val apartando: Boolean = false,
    /** Si no es null, hay que preguntar si se aparta igual (es el stock que queda). */
    val stockParaConfirmar: Int? = null,
)

/** null mientras carga; [transmision] null = no hay live en curso. */
data class EstadoLive(val transmision: TransmisionResumen?)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LiveViewModel @Inject constructor(
    private val ventas: VentasRepositorio,
    private val clientes: ClientesRepositorio,
    private val inventario: InventarioRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    val puedeVender: Boolean = sesion.actual().puede(Permiso.VENDER)

    val live: StateFlow<EstadoLive?> = ventas.observarLiveActivo().map { EstadoLive(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val historial: StateFlow<List<TransmisionResumen>> = ventas.observarTransmisiones()
        .map { lista -> lista.filter { it.estado == EstadoTransmision.FINALIZADA } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val apartados: StateFlow<List<ItemCajaVista>> = ventas.observarLiveActivo()
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else ventas.observarItemsDeTransmision(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _formulario = MutableStateFlow(FormularioLive())
    val formulario: StateFlow<FormularioLive> = _formulario.asStateFlow()

    private var busquedaCliente: Job? = null
    private var busquedaPrenda: Job? = null

    fun iniciar(titulo: String) {
        ejecutar {
            ventas.iniciarLive(titulo)
            avisar("¡Live iniciado! Mucha suerte 🙌")
        }
    }

    fun finalizar() {
        val id = live.value?.transmision?.id ?: return
        ejecutar {
            ventas.finalizarLive(id)
            _formulario.value = FormularioLive()
            avisar("Live finalizado. Quedó guardado en el historial.")
        }
    }

    fun cambiar(transformar: (FormularioLive) -> FormularioLive) {
        _formulario.update(transformar)
    }

    // ---- Cliente ----

    fun cambiarTextoCliente(texto: String) {
        _formulario.update {
            it.copy(textoCliente = texto, cliente = null, sugerenciasCliente = emptyList(), numeroNoEncontrado = null)
        }
        busquedaCliente?.cancel()
        val limpio = texto.trim()
        if (limpio.isEmpty()) return
        busquedaCliente = viewModelScope.launch {
            delay(250)
            val numero = limpio.toIntOrNull()
            if (numero != null) {
                val encontrado = clientes.buscarPorNumero(numero)
                _formulario.update { actual ->
                    if (actual.textoCliente.trim() != limpio) actual
                    else actual.copy(cliente = encontrado, numeroNoEncontrado = if (encontrado == null) numero else null)
                }
            } else if (limpio.length >= 2) {
                val lista = clientes.observarClientes(limpio).first().take(6)
                _formulario.update { actual ->
                    if (actual.textoCliente.trim() != limpio) actual else actual.copy(sugerenciasCliente = lista)
                }
            }
        }
    }

    fun elegirCliente(cliente: ClienteResumen) {
        _formulario.update {
            it.copy(cliente = cliente, textoCliente = cliente.numeroCaja.toString(), sugerenciasCliente = emptyList(), numeroNoEncontrado = null)
        }
    }

    fun quitarCliente() {
        _formulario.update { it.copy(cliente = null, textoCliente = "", sugerenciasCliente = emptyList(), numeroNoEncontrado = null) }
    }

    fun crearClienteRapido(nombre: String, usuarioTiktok: String) {
        ejecutar {
            val creado = clientes.crear(DatosCliente(nombre = nombre, usuarioTiktok = usuarioTiktok))
            clientes.buscarPorNumero(creado.numeroCaja)?.let(::elegirCliente)
            avisar("Cliente nuevo: caja ${creado.numeroCaja}")
        }
    }

    // ---- Prenda ----

    fun cambiarTextoPrenda(texto: String) {
        _formulario.update {
            it.copy(textoPrenda = texto, producto = null, variantes = emptyList(), variante = null, sugerenciasPrenda = emptyList())
        }
        busquedaPrenda?.cancel()
        val limpio = texto.trim()
        if (limpio.isEmpty()) return
        busquedaPrenda = viewModelScope.launch {
            delay(250)
            val lista = inventario.buscarParaVenta(limpio)
            val exacta = lista.firstOrNull { it.codigo.equals(limpio, ignoreCase = true) }
            if (exacta != null) {
                elegirProducto(exacta)
            } else {
                _formulario.update { actual ->
                    if (actual.textoPrenda.trim() != limpio) actual else actual.copy(sugerenciasPrenda = lista.take(8))
                }
            }
        }
    }

    fun elegirProducto(producto: ProductoResumen) {
        viewModelScope.launch {
            val variantes = inventario.variantes(producto.id).filter { it.activo }
            val unica = variantes.singleOrNull()
            _formulario.update {
                it.copy(
                    producto = producto,
                    textoPrenda = producto.codigo,
                    sugerenciasPrenda = emptyList(),
                    variantes = variantes,
                    variante = unica,
                    precio = Dinero.paraEditar(unica?.precioVenta ?: producto.precioVenta),
                )
            }
        }
    }

    fun elegirVariante(variante: VarianteConStock) {
        _formulario.update {
            it.copy(variante = variante, precio = Dinero.paraEditar(variante.precioVenta ?: it.producto?.precioVenta ?: 0))
        }
    }

    fun alternarPrendaSuelta() {
        _formulario.update {
            it.copy(
                prendaSuelta = !it.prendaSuelta,
                producto = null,
                variantes = emptyList(),
                variante = null,
                textoPrenda = "",
                sugerenciasPrenda = emptyList(),
            )
        }
    }

    // ---- Apartar ----

    fun apartar(forzarSinStock: Boolean = false) {
        val actual = _formulario.value
        if (actual.apartando) return
        val cliente = actual.cliente ?: return avisar("Elegí el cliente: número de caja, nombre o @.")
        if (cliente.estado == EstadoCliente.BLOQUEADO) return avisar("La caja ${cliente.numeroCaja} está bloqueada.")
        val precio = Dinero.parsear(actual.precio) ?: return avisar("Escribí el precio.")
        val cantidad = actual.cantidad.toIntOrNull()?.takeIf { it > 0 } ?: return avisar("Revisá la cantidad.")
        val liveId = live.value?.transmision?.id
        val solicitud = if (actual.prendaSuelta) {
            if (actual.descripcionSuelta.isBlank()) return avisar("Describí la prenda.")
            SolicitudApartado(
                clienteId = cliente.id,
                productoId = null,
                varianteId = null,
                descripcion = actual.descripcionSuelta,
                cantidad = cantidad,
                precioUnitario = precio,
                transmisionId = liveId,
                forzarSinStock = forzarSinStock,
            )
        } else {
            val producto = actual.producto ?: return avisar("Elegí la prenda por código o nombre.")
            val variante = actual.variante ?: return avisar("Elegí el talle y el color.")
            SolicitudApartado(
                clienteId = cliente.id,
                productoId = producto.id,
                varianteId = variante.id,
                descripcion = ReglasInventario.descripcion(producto.nombre, variante.talle, variante.color),
                cantidad = cantidad,
                precioUnitario = precio,
                transmisionId = liveId,
                forzarSinStock = forzarSinStock,
            )
        }
        _formulario.update { it.copy(apartando = true, stockParaConfirmar = null) }
        ejecutar {
            try {
                ventas.apartar(solicitud)
                avisar("✔ Caja ${cliente.numeroCaja}: ${solicitud.descripcion}")
                _formulario.value = FormularioLive()
            } catch (e: ErrorSinStock) {
                _formulario.update { it.copy(stockParaConfirmar = e.disponible) }
            } finally {
                _formulario.update { it.copy(apartando = false) }
            }
        }
    }

    fun descartarConfirmacionStock() {
        _formulario.update { it.copy(stockParaConfirmar = null) }
    }

    fun cancelarApartado(itemId: String, motivo: String) {
        ejecutar {
            ventas.cancelarApartado(itemId, motivo)
            avisar("Apartado cancelado: la prenda volvió al stock")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveScreen(
    alAbrirTransmision: (String) -> Unit,
    alAbrirCliente: (String) -> Unit,
    viewModel: LiveViewModel = hiltViewModel(),
) {
    if (!viewModel.puedeVender) {
        PantallaPrincipal(titulo = "Modo Live") { relleno ->
            EstadoVacio(
                titulo = "Sin permiso para vender",
                texto = "Tu usuario no puede apartar prendas en el live. Pedíselo al dueño/a.",
                icono = IconosShalom.Candado,
                modifier = Modifier.padding(relleno),
            )
        }
        return
    }
    val estadoLive by viewModel.live.collectAsStateWithLifecycle()
    val historial by viewModel.historial.collectAsStateWithLifecycle()
    val apartados by viewModel.apartados.collectAsStateWithLifecycle()
    val formulario by viewModel.formulario.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmarFin by remember { mutableStateOf(false) }
    var clienteRapido by remember { mutableStateOf(false) }
    var itemACancelar by remember { mutableStateOf<ItemCajaVista?>(null) }
    EfectoMensajes(viewModel.mensajes, snackbar)

    val transmision = estadoLive?.transmision
    PantallaPrincipal(
        titulo = transmision?.titulo ?: "Modo Live",
        sobretitulo = if (transmision != null) "En vivo · desde las ${Fechas.hora(transmision.inicio)}" else "Shalom Store",
        snackbar = snackbar,
        acciones = {
            if (transmision != null) {
                Text(
                    text = "FINALIZAR",
                    style = Estilos.rotulo.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = Paleta.RojoLive,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .clip(CircleShape)
                        .border(1.dp, Paleta.RojoLive.copy(alpha = 0.6f), CircleShape)
                        .clickable { confirmarFin = true }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        },
    ) { relleno ->
        if (estadoLive == null) {
            CargandoCentro(Modifier.padding(relleno))
            return@PantallaPrincipal
        }
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                if (transmision != null) TarjetaLiveEnCurso(transmision) else TarjetaIniciarLive(viewModel::iniciar)
            }
            item {
                TarjetaCliente(
                    formulario = formulario,
                    alCambiarTexto = viewModel::cambiarTextoCliente,
                    alElegir = viewModel::elegirCliente,
                    alQuitar = viewModel::quitarCliente,
                    alCrearNuevo = { clienteRapido = true },
                )
            }
            item {
                TarjetaPrenda(
                    formulario = formulario,
                    alCambiarTexto = viewModel::cambiarTextoPrenda,
                    alElegirProducto = viewModel::elegirProducto,
                    alElegirVariante = viewModel::elegirVariante,
                    alAlternarSuelta = viewModel::alternarPrendaSuelta,
                    alCambiar = viewModel::cambiar,
                )
            }
            item {
                BotonDorado(
                    texto = if (formulario.apartando) "Apartando…" else "Apartar",
                    alTocar = { viewModel.apartar() },
                    icono = IconosShalom.Check,
                    habilitado = !formulario.apartando,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                )
                if (transmision == null) {
                    Text(
                        text = "Sin live en curso: se guarda como venta fuera de live.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Paleta.TextoTenue,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                    )
                }
            }
            if (transmision != null) {
                item { TituloSeccion("Apartados en este live (${apartados.count { it.estado != EstadoItem.CANCELADO }})") }
                items(apartados, key = { it.id }) { item ->
                    FilaApartado(
                        item = item,
                        alTocarCliente = { alAbrirCliente(item.clienteId) },
                        alCancelar = if (item.estado == EstadoItem.APARTADO) ({ itemACancelar = item }) else null,
                    )
                }
            } else if (historial.isNotEmpty()) {
                item { TituloSeccion("Lives anteriores") }
                items(historial, key = { it.id }) { anterior ->
                    FilaTransmision(anterior) { alAbrirTransmision(anterior.id) }
                }
            }
        }
    }

    if (confirmarFin) {
        DialogoConfirmar(
            titulo = "¿Finalizar el live?",
            texto = "Las prendas apartadas quedan en las cajas de cada cliente.",
            textoConfirmar = "Finalizar",
            alConfirmar = {
                confirmarFin = false
                viewModel.finalizar()
            },
            alCancelar = { confirmarFin = false },
        )
    }
    if (clienteRapido) {
        DialogoClienteRapido(
            alConfirmar = { nombre, tiktok ->
                clienteRapido = false
                viewModel.crearClienteRapido(nombre, tiktok)
            },
            alCancelar = { clienteRapido = false },
        )
    }
    formulario.stockParaConfirmar?.let { disponible ->
        DialogoConfirmar(
            titulo = "Sin stock",
            texto = (if (disponible <= 0) "El sistema dice que no queda stock" else "El sistema dice que quedan $disponible") +
                ". ¿La apartás igual? (Por ejemplo, si la tenés en la mano y no estaba cargada.)",
            textoConfirmar = "Apartar igual",
            alConfirmar = { viewModel.apartar(forzarSinStock = true) },
            alCancelar = viewModel::descartarConfirmacionStock,
        )
    }
    itemACancelar?.let { item ->
        DialogoTexto(
            titulo = "Cancelar apartado",
            descripcion = "Caja ${item.numeroCaja} · ${item.descripcion}. La prenda vuelve al stock.",
            etiqueta = "Motivo (opcional)",
            textoConfirmar = "Cancelar apartado",
            obligatorio = false,
            alConfirmar = { motivo ->
                itemACancelar = null
                viewModel.cancelarApartado(item.id, motivo)
            },
            alCancelar = { itemACancelar = null },
        )
    }
}

/** Tiempo transcurrido desde que empezó el live, como en un estudio: 01:24:09. */
private fun duracion(desde: Long, ahora: Long): String {
    val segundos = ((ahora - desde) / 1000).coerceAtLeast(0)
    return "%02d:%02d:%02d".format(segundos / 3600, (segundos / 60) % 60, segundos % 60)
}

/** El live en curso: pulso rojo, reloj que corre y lo vendido hasta ahora. */
@Composable
private fun TarjetaLiveEnCurso(transmision: TransmisionResumen) {
    val ahora by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(1_000)
            value = System.currentTimeMillis()
        }
    }
    val forma = RoundedCornerShape(26.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(Brush.linearGradient(listOf(Color(0xFF2A1012), Color(0xFF140C0C), Color(0xFF0D0C0C))))
            .border(1.dp, Brush.verticalGradient(listOf(Paleta.RojoLive.copy(alpha = 0.55f), Paleta.Oro.copy(alpha = 0.12f))), forma)
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PulsoEnVivo(tamano = 11.dp)
            Spacer(Modifier.width(6.dp))
            Rotulo("En vivo", color = Paleta.RojoLive)
            Spacer(Modifier.weight(1f))
            Text(
                text = duracion(transmision.inicio, ahora),
                style = Estilos.cifraChica.copy(fontSize = 17.sp, letterSpacing = 1.sp),
                color = Paleta.Marfil,
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Dato("Prendas", transmision.prendas.toString(), Modifier.weight(1f))
            Dato("Clientes", transmision.clientes.toString(), Modifier.weight(1f))
            Column(modifier = Modifier.weight(1.4f), horizontalAlignment = Alignment.End) {
                TextoDorado(texto = Dinero.entero(transmision.total), estilo = Estilos.cifra)
                Rotulo("Vendido")
            }
        }
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(valor, style = Estilos.cifra, color = Paleta.Marfil)
        Rotulo(etiqueta)
    }
}

@Composable
private fun TarjetaIniciarLive(alIniciar: (String) -> Unit) {
    var titulo by remember { mutableStateOf(ReglasVentas.tituloLive(System.currentTimeMillis())) }
    TarjetaShalom(modifier = Modifier.fillMaxWidth(), destacada = true, relleno = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoEnCirculo(IconosShalom.Live, tamano = 46.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("¿Empezás un live?", style = MaterialTheme.typography.titleLarge, color = Paleta.Marfil)
                Text(
                    "Todo lo que apartes queda asociado al live para ver cuánto vendiste.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Paleta.TextoSecundario,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        CampoTexto(valor = titulo, alCambiar = { titulo = it }, etiqueta = "Nombre del live")
        Spacer(Modifier.height(14.dp))
        BotonDorado(texto = "Iniciar live", alTocar = { alIniciar(titulo) }, icono = IconosShalom.Live, modifier = Modifier.fillMaxWidth())
    }
}

/** Encabezado de cada paso del formulario: número en un círculo dorado y el nombre. */
@Composable
private fun EncabezadoPaso(numero: Int, titulo: String, extra: @Composable () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .border(1.dp, Degradados.oro, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            TextoDorado(texto = numero.toString(), estilo = Estilos.cifraChica.copy(fontSize = 14.sp, lineHeight = 16.sp))
        }
        Spacer(Modifier.width(10.dp))
        Rotulo(titulo, color = Paleta.OroClaro, modifier = Modifier.weight(1f))
        extra()
    }
}

@Composable
private fun TarjetaCliente(
    formulario: FormularioLive,
    alCambiarTexto: (String) -> Unit,
    alElegir: (ClienteResumen) -> Unit,
    alQuitar: () -> Unit,
    alCrearNuevo: () -> Unit,
) {
    TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(18.dp)) {
        EncabezadoPaso(1, "Cliente") {
            Text(
                text = "+ NUEVO",
                style = Estilos.rotulo.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                color = Paleta.Oro,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = alCrearNuevo)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        val cliente = formulario.cliente
        if (cliente != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FotoRedonda(ruta = cliente.fotoRuta, nombre = cliente.nombre, tamano = 56.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    InsigniaCaja(numero = cliente.numeroCaja, grande = true)
                    Text(cliente.nombre, style = MaterialTheme.typography.titleMedium, color = Paleta.Marfil, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val detalle = listOfNotNull(
                        cliente.usuarioTiktok?.let { "@$it" },
                        if (cliente.prendasEnCaja > 0) "${cliente.prendasEnCaja} en la caja" else null,
                    ).joinToString(" · ")
                    if (detalle.isNotEmpty()) Text(detalle, style = MaterialTheme.typography.bodySmall, color = Paleta.TextoSecundario)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (cliente.saldo > 0) Pildora(texto = "Debe ${Dinero.formatear(cliente.saldo)}", color = Paleta.Coral)
                        if (cliente.estado == EstadoCliente.BLOQUEADO) Pildora(texto = "Bloqueado", color = Paleta.Coral, icono = IconosShalom.Candado)
                    }
                }
                BotonRedondo(icono = IconosShalom.Cerrar, descripcion = "Cambiar cliente", alTocar = alQuitar, tamano = 36.dp)
            }
        } else {
            CampoTexto(
                valor = formulario.textoCliente,
                alCambiar = alCambiarTexto,
                etiqueta = "N° de caja, nombre o @",
                mayusculas = KeyboardCapitalization.None,
            )
            formulario.numeroNoEncontrado?.let { numero ->
                Text(
                    "No hay ningún cliente con la caja $numero.",
                    color = Paleta.Coral,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            formulario.sugerenciasCliente.forEach { sugerencia ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { alElegir(sugerencia) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    InsigniaCaja(numero = sugerencia.numeroCaja)
                    Text(
                        text = sugerencia.nombre + (sugerencia.usuarioTiktok?.let { " · @$it" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Paleta.Marfil,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaPrenda(
    formulario: FormularioLive,
    alCambiarTexto: (String) -> Unit,
    alElegirProducto: (ProductoResumen) -> Unit,
    alElegirVariante: (VarianteConStock) -> Unit,
    alAlternarSuelta: () -> Unit,
    alCambiar: ((FormularioLive) -> FormularioLive) -> Unit,
) {
    TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(18.dp)) {
        EncabezadoPaso(2, "Prenda") {
            Rotulo("Suelta")
            Switch(
                checked = formulario.prendaSuelta,
                onCheckedChange = { alAlternarSuelta() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Paleta.SobreOro,
                    checkedTrackColor = Paleta.Oro,
                    uncheckedThumbColor = Paleta.TextoSecundario,
                    uncheckedTrackColor = Paleta.Superficie,
                    uncheckedBorderColor = Paleta.Borde,
                ),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        if (formulario.prendaSuelta) {
            CampoTexto(
                valor = formulario.descripcionSuelta,
                alCambiar = { texto -> alCambiar { it.copy(descripcionSuelta = texto) } },
                etiqueta = "¿Qué prenda es? (no está en el inventario)",
            )
        } else {
            val producto = formulario.producto
            if (producto == null) {
                CampoTexto(
                    valor = formulario.textoPrenda,
                    alCambiar = alCambiarTexto,
                    etiqueta = "Código o nombre",
                    mayusculas = KeyboardCapitalization.Characters,
                )
                formulario.sugerenciasPrenda.forEach { sugerencia ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { alElegirProducto(sugerencia) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FotoCuadrada(ruta = sugerencia.fotoRuta, texto = sugerencia.codigo, tamano = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sugerencia.nombre, style = MaterialTheme.typography.bodyMedium, color = Paleta.Marfil, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Rotulo(sugerencia.codigo, color = Paleta.TextoTenue)
                        }
                        Text(Dinero.entero(sugerencia.precioVenta), style = Estilos.cifraChica.copy(fontSize = 15.sp), color = Paleta.Champagne)
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FotoCuadrada(ruta = producto.fotoRuta, texto = producto.codigo, tamano = 60.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(producto.nombre, style = MaterialTheme.typography.titleMedium, color = Paleta.Marfil, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Rotulo("${producto.codigo} · stock ${producto.stockTotal}", color = Paleta.TextoTenue)
                    }
                    BotonRedondo(icono = IconosShalom.Cerrar, descripcion = "Cambiar prenda", alTocar = { alCambiarTexto("") }, tamano = 36.dp)
                }
                if (formulario.variantes.size > 1) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        formulario.variantes.forEach { variante ->
                            ChipFiltro(
                                texto = "${ReglasInventario.textoVariante(variante.talle, variante.color)} · ${variante.stock}",
                                elegido = formulario.variante?.id == variante.id,
                                alTocar = { alElegirVariante(variante) },
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CampoDinero(
                valor = formulario.precio,
                alCambiar = { texto -> alCambiar { it.copy(precio = texto) } },
                etiqueta = "Precio",
                modifier = Modifier.weight(0.65f),
            )
            CampoTexto(
                valor = formulario.cantidad,
                alCambiar = { texto -> alCambiar { it.copy(cantidad = texto.filter(Char::isDigit).take(3)) } },
                etiqueta = "Cant.",
                teclado = KeyboardType.Number,
                modifier = Modifier.weight(0.35f),
            )
        }
    }
}

/** Un apartado del live: caja, clienta, prenda, monto y hora. */
@Composable
fun FilaApartado(item: ItemCajaVista, alTocarCliente: () -> Unit, alCancelar: (() -> Unit)?) {
    val cancelada = item.estado == EstadoItem.CANCELADO
    TarjetaShalom(
        modifier = Modifier.fillMaxWidth(),
        alTocar = alTocarCliente,
        forma = RoundedCornerShape(20.dp),
        relleno = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InsigniaCaja(numero = item.numeroCaja)
            Column(modifier = Modifier.weight(1f)) {
                Text(item.clienteNombre, style = MaterialTheme.typography.titleSmall, color = Paleta.Marfil, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = (if (item.cantidad > 1) "${item.cantidad} × " else "") + item.descripcion,
                    style = MaterialTheme.typography.bodySmall.copy(
                        textDecoration = if (cancelada) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (cancelada) Paleta.Coral else Paleta.TextoSecundario,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Dinero.formatear(item.total()),
                    style = Estilos.cifraChica.copy(fontSize = 15.sp),
                    color = if (cancelada) Paleta.TextoTenue else Paleta.Champagne,
                )
                Text(Fechas.hora(item.fechaApartado), style = MaterialTheme.typography.labelSmall, color = Paleta.TextoTenue)
            }
            if (alCancelar != null) {
                BotonRedondo(icono = IconosShalom.Cerrar, descripcion = "Cancelar apartado", alTocar = alCancelar, tamano = 34.dp)
            }
        }
    }
}

/** Un live anterior: nombre, fecha, prendas y total. */
@Composable
fun FilaTransmision(transmision: TransmisionResumen, alTocar: () -> Unit) {
    TarjetaShalom(
        modifier = Modifier.fillMaxWidth(),
        alTocar = alTocar,
        forma = RoundedCornerShape(22.dp),
        relleno = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoEnCirculo(IconosShalom.Live, tamano = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(transmision.titulo, style = MaterialTheme.typography.titleSmall, color = Paleta.Marfil, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${Fechas.fechaHora(transmision.inicio)} · ${transmision.prendas} prendas · ${transmision.clientes} clientes",
                    style = MaterialTheme.typography.bodySmall,
                    color = Paleta.TextoTenue,
                )
            }
            TextoDorado(texto = Dinero.entero(transmision.total), estilo = Estilos.cifraChica.copy(fontSize = 16.sp))
        }
    }
}

@Composable
private fun DialogoClienteRapido(alConfirmar: (nombre: String, usuarioTiktok: String) -> Unit, alCancelar: () -> Unit) {
    var nombre by remember { mutableStateOf("") }
    var tiktok by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Cliente nuevo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("El número de caja se asigna solo. Los demás datos los completás después.", style = MaterialTheme.typography.bodySmall)
                CampoTexto(valor = nombre, alCambiar = { nombre = it }, etiqueta = "Nombre *", mayusculas = KeyboardCapitalization.Words)
                CampoTexto(
                    valor = tiktok,
                    alCambiar = { tiktok = it.removePrefix("@").trim() },
                    etiqueta = "Usuario de TikTok",
                    prefijo = "@",
                    mayusculas = KeyboardCapitalization.None,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { alConfirmar(nombre, tiktok) }, enabled = nombre.isNotBlank()) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}
