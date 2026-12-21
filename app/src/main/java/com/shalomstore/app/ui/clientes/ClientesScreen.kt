package com.shalomstore.app.ui.clientes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.EstadoCliente
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.domain.modelo.ClienteResumen
import com.shalomstore.app.domain.modelo.FiltroClientes
import com.shalomstore.app.domain.reglas.ReglasClientes
import com.shalomstore.app.domain.repositorio.ClientesRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.BotonFlotanteDorado
import com.shalomstore.app.ui.componentes.CampoBusqueda
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.ChipFiltro
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.PantallaPrincipal
import com.shalomstore.app.ui.componentes.Pildora
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TextoDorado
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.aparecer
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Lo que muestra la lista: los clientes del filtro elegido y cuántos hay en cada filtro. */
data class ListaClientes(
    val visibles: List<ClienteResumen>,
    val cuentas: Map<FiltroClientes, Int>,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class ClientesViewModel @Inject constructor(
    repositorio: ClientesRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    private val actual = sesion.actual()
    val puedeCrear: Boolean = actual.puede(Permiso.GESTIONAR_CLIENTES) || actual.puede(Permiso.VENDER)

    /** El total adeudado arriba de la lista: solo para quien cobra o mira reportes (igual que en el Inicio). */
    val verTotales: Boolean = actual.puede(Permiso.REGISTRAR_PAGOS) || actual.puede(Permiso.VER_REPORTES)

    private val textoBusqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = textoBusqueda.asStateFlow()

    private val filtroElegido = MutableStateFlow(FiltroClientes.TODOS)
    val filtro: StateFlow<FiltroClientes> = filtroElegido.asStateFlow()

    /** null mientras carga. Los filtros cuentan sobre lo que encontró la búsqueda. */
    val lista: StateFlow<ListaClientes?> = combine(
        textoBusqueda.debounce(200).flatMapLatest { texto -> repositorio.observarClientes(texto) },
        filtroElegido,
    ) { encontrados, filtro ->
        ListaClientes(visibles = ReglasClientes.filtrar(encontrados, filtro), cuentas = ReglasClientes.contar(encontrados))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun buscar(texto: String) {
        textoBusqueda.value = texto
    }

    fun elegirFiltro(filtro: FiltroClientes) {
        filtroElegido.value = filtro
    }
}

@Composable
fun ClientesScreen(
    alAbrirCliente: (String) -> Unit,
    alNuevoCliente: () -> Unit,
    viewModel: ClientesViewModel = hiltViewModel(),
) {
    val busqueda by viewModel.busqueda.collectAsStateWithLifecycle()
    val filtro by viewModel.filtro.collectAsStateWithLifecycle()
    val lista by viewModel.lista.collectAsStateWithLifecycle()

    PantallaPrincipal(
        titulo = "Clientes",
        botonFlotante = {
            if (viewModel.puedeCrear) {
                BotonFlotanteDorado(texto = "Nuevo cliente", icono = IconosShalom.Agregar, alTocar = alNuevoCliente)
            }
        },
    ) { relleno ->
        Column(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
        ) {
            CampoBusqueda(
                valor = busqueda,
                alCambiar = viewModel::buscar,
                etiqueta = "Buscar por caja, nombre o @",
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(FiltroClientes.entries, key = { it.name }) { opcion ->
                    ChipFiltro(
                        texto = opcion.etiqueta,
                        elegido = filtro == opcion,
                        alTocar = { viewModel.elegirFiltro(opcion) },
                        icono = iconoFiltro(opcion),
                        colorIcono = colorFiltro(opcion),
                        cantidad = lista?.cuentas?.get(opcion),
                    )
                }
            }
            val actual = lista
            when {
                actual == null -> CargandoCentro()
                actual.visibles.isEmpty() && busqueda.isNotBlank() -> EstadoVacio(
                    titulo = "Sin resultados",
                    texto = "Probá con otro nombre, @ de TikTok o número de caja.",
                    icono = IconosShalom.Buscar,
                )
                actual.visibles.isEmpty() -> VacioDelFiltro(filtro)
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "resumen") {
                        Rotulo(
                            texto = textoResumen(filtro, actual.visibles, actual.cuentas, viewModel.verTotales),
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                        )
                    }
                    itemsIndexed(actual.visibles, key = { _, cliente -> cliente.id }) { indice, cliente ->
                        FilaCliente(
                            cliente = cliente,
                            alTocar = { alAbrirCliente(cliente.id) },
                            modifier = Modifier.aparecer(indice),
                        )
                    }
                }
            }
        }
    }
}

private fun iconoFiltro(filtro: FiltroClientes) = when (filtro) {
    FiltroClientes.TODOS -> null
    FiltroClientes.DEBEN -> IconosShalom.Billetera
    FiltroClientes.CAJA_ABIERTA -> IconosShalom.Caja
    FiltroClientes.BLOQUEADOS -> IconosShalom.Candado
}

private fun colorFiltro(filtro: FiltroClientes): Color = when (filtro) {
    FiltroClientes.DEBEN, FiltroClientes.BLOQUEADOS -> Paleta.Coral
    else -> Paleta.OroClaro
}

/** El renglón de arriba de la lista: cuántos son y, según el filtro, cuánto deben o cuántas prendas esperan. */
private fun textoResumen(
    filtro: FiltroClientes,
    visibles: List<ClienteResumen>,
    cuentas: Map<FiltroClientes, Int>,
    verTotales: Boolean,
): String {
    val cantidad = visibles.size
    return when (filtro) {
        FiltroClientes.TODOS -> buildString {
            append(if (cantidad == 1) "1 cliente" else "$cantidad clientes")
            val deben = cuentas[FiltroClientes.DEBEN] ?: 0
            if (deben > 0) append(" · $deben con saldo pendiente")
        }
        FiltroClientes.DEBEN -> buildString {
            append(if (cantidad == 1) "1 cliente debe" else "$cantidad clientes deben")
            if (verTotales) append(" · ${Dinero.entero(visibles.sumOf { it.saldo })} en total")
        }
        FiltroClientes.CAJA_ABIERTA -> {
            val prendas = visibles.sumOf { it.prendasEnCaja }
            (if (cantidad == 1) "1 caja abierta" else "$cantidad cajas abiertas") +
                " · " + (if (prendas == 1) "1 prenda esperando" else "$prendas prendas esperando")
        }
        FiltroClientes.BLOQUEADOS -> if (cantidad == 1) "1 cliente bloqueado" else "$cantidad clientes bloqueados"
    }
}

@Composable
private fun VacioDelFiltro(filtro: FiltroClientes) {
    when (filtro) {
        FiltroClientes.TODOS -> EstadoVacio(
            titulo = "Todavía no hay clientes",
            texto = "Tocá “Nuevo cliente” para cargar el primero. El número de caja se asigna solo.",
            icono = IconosShalom.Clientes,
        )
        FiltroClientes.DEBEN -> EstadoVacio(
            titulo = "Nadie debe",
            texto = "Todas las cuentas están al día.",
            icono = IconosShalom.Check,
        )
        FiltroClientes.CAJA_ABIERTA -> EstadoVacio(
            titulo = "No hay cajas abiertas",
            texto = "Las prendas que se aparten en el live esperan acá hasta que se entregan.",
            icono = IconosShalom.Caja,
        )
        FiltroClientes.BLOQUEADOS -> EstadoVacio(
            titulo = "Nadie bloqueado",
            texto = "Desde la ficha de un cliente podés bloquearlo si no paga.",
            icono = IconosShalom.Candado,
        )
    }
}

/** “Apodo” · @usuario, en una sola línea (null si no tiene ninguno de los dos). */
internal fun apodoYTiktok(apodo: String?, usuarioTiktok: String?): AnnotatedString? {
    val tieneApodo = !apodo.isNullOrBlank()
    val tieneUsuario = !usuarioTiktok.isNullOrBlank()
    if (!tieneApodo && !tieneUsuario) return null
    return buildAnnotatedString {
        if (tieneApodo) withStyle(SpanStyle(color = Paleta.TextoSecundario)) { append("“$apodo”") }
        if (tieneApodo && tieneUsuario) withStyle(SpanStyle(color = Paleta.TextoTenue)) { append("  ·  ") }
        if (tieneUsuario) withStyle(SpanStyle(color = Paleta.OroClaro)) { append("@$usuarioTiktok") }
    }
}

/**
 * Tarjeta de cliente: a la izquierda, la etiqueta con el número de caja bien visible;
 * después la foto, el nombre con su apodo y @ de TikTok, y a la derecha lo que debe.
 */
@Composable
fun FilaCliente(cliente: ClienteResumen, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    val bloqueado = cliente.estado == EstadoCliente.BLOQUEADO
    TarjetaShalom(
        modifier = modifier.fillMaxWidth(),
        alTocar = alTocar,
        forma = RoundedCornerShape(22.dp),
        relleno = PaddingValues(0.dp),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            EtiquetaNumero(numero = cliente.numeroCaja, modifier = Modifier.fillMaxHeight())
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 14.dp, top = 13.dp, bottom = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FotoRedonda(ruta = cliente.fotoRuta, nombre = cliente.nombre, tamano = 46.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cliente.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        color = Paleta.Marfil,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    apodoYTiktok(cliente.apodo, cliente.usuarioTiktok)?.let { linea ->
                        Text(
                            text = linea,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (cliente.prendasEnCaja > 0 || bloqueado) {
                        Spacer(Modifier.height(7.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (cliente.prendasEnCaja > 0) {
                                Pildora(
                                    texto = if (cliente.prendasEnCaja == 1) "1 en la caja" else "${cliente.prendasEnCaja} en la caja",
                                    icono = IconosShalom.Percha,
                                )
                            }
                            if (bloqueado) Pildora(texto = "Bloqueado", color = Paleta.Coral, icono = IconosShalom.Candado)
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                SaldoEnLista(cliente)
            }
        }
    }
}

/** El número de caja en una franja apenas dorada, separada del resto por un filo de oro. */
@Composable
private fun EtiquetaNumero(numero: Int, modifier: Modifier = Modifier) {
    val texto = numero.toString()
    val tamano = when (texto.length) {
        1, 2 -> 26.sp
        3 -> 22.sp
        4 -> 18.sp
        5 -> 15.sp
        else -> 12.sp
    }
    Column(
        modifier = modifier
            .width(62.dp)
            .background(Paleta.Oro.copy(alpha = 0.07f))
            .drawBehind {
                val x = size.width - 0.5.dp.toPx()
                drawLine(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, Paleta.Oro.copy(alpha = 0.75f), Color.Transparent)),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .padding(vertical = 12.dp)
            .clearAndSetSemantics { contentDescription = "Caja $numero" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = "CAJA", style = Estilos.rotulo.copy(fontSize = 8.sp, lineHeight = 10.sp, letterSpacing = 2.sp), color = Paleta.OroClaro)
        TextoDorado(texto = texto, estilo = Estilos.cifra.copy(fontSize = tamano, lineHeight = tamano * 1.25f))
    }
}

/** Lo que debe (coral), su saldo a favor (verde) o "Al día" si tiene prendas pagas esperando. */
@Composable
private fun SaldoEnLista(cliente: ClienteResumen) {
    Column(horizontalAlignment = Alignment.End) {
        when {
            cliente.saldo > 0 -> {
                Rotulo("Debe", color = Paleta.TextoTenue)
                Text(
                    text = Dinero.limpio(cliente.saldo),
                    style = Estilos.cifraChica.copy(fontSize = 16.sp, lineHeight = 20.sp),
                    color = Paleta.Coral,
                    maxLines = 1,
                )
            }
            cliente.saldo < 0 -> {
                Rotulo("A favor", color = Paleta.Jade)
                Text(
                    text = Dinero.limpio(-cliente.saldo),
                    style = Estilos.cifraChica.copy(fontSize = 16.sp, lineHeight = 20.sp),
                    color = Paleta.Jade,
                    maxLines = 1,
                )
            }
            cliente.prendasEnCaja > 0 -> Rotulo("Al día", color = Paleta.Jade)
        }
    }
}
