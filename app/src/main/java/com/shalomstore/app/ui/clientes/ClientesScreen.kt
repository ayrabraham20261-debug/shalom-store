package com.shalomstore.app.ui.clientes

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.EstadoCliente
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.domain.modelo.ClienteResumen
import com.shalomstore.app.domain.repositorio.ClientesRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.BotonFlotanteDorado
import com.shalomstore.app.ui.componentes.CampoBusqueda
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.InsigniaCaja
import com.shalomstore.app.ui.componentes.PantallaPrincipal
import com.shalomstore.app.ui.componentes.Pildora
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.TarjetaShalom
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
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class ClientesViewModel @Inject constructor(
    repositorio: ClientesRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    val puedeCrear: Boolean = sesion.actual().let { it.puede(Permiso.GESTIONAR_CLIENTES) || it.puede(Permiso.VENDER) }

    private val textoBusqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = textoBusqueda.asStateFlow()

    /** null mientras carga. */
    val clientes: StateFlow<List<ClienteResumen>?> = textoBusqueda
        .debounce(200)
        .flatMapLatest { texto -> repositorio.observarClientes(texto) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun buscar(texto: String) {
        textoBusqueda.value = texto
    }
}

@Composable
fun ClientesScreen(
    alAbrirCliente: (String) -> Unit,
    alNuevoCliente: () -> Unit,
    viewModel: ClientesViewModel = hiltViewModel(),
) {
    val busqueda by viewModel.busqueda.collectAsStateWithLifecycle()
    val clientes by viewModel.clientes.collectAsStateWithLifecycle()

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
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 4.dp),
            )
            val lista = clientes
            when {
                lista == null -> CargandoCentro()
                lista.isEmpty() && busqueda.isBlank() -> EstadoVacio(
                    titulo = "Todavía no hay clientes",
                    texto = "Tocá “Nuevo cliente” para cargar el primero. El número de caja se asigna solo.",
                    icono = IconosShalom.Clientes,
                )
                lista.isEmpty() -> EstadoVacio(
                    titulo = "Sin resultados",
                    texto = "Probá con otro nombre, @ de TikTok o número de caja.",
                    icono = IconosShalom.Buscar,
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        val conSaldo = lista.count { it.saldo > 0 }
                        Rotulo(
                            texto = buildString {
                                append(if (lista.size == 1) "1 cliente" else "${lista.size} clientes")
                                if (conSaldo > 0) append(" · $conSaldo con saldo pendiente")
                            },
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                        )
                    }
                    itemsIndexed(lista, key = { _, cliente -> cliente.id }) { indice, cliente ->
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

/** Tarjeta de cliente: foto con anillo dorado, @ de TikTok, número de caja y lo que debe. */
@Composable
fun FilaCliente(cliente: ClienteResumen, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    val bloqueado = cliente.estado == EstadoCliente.BLOQUEADO
    TarjetaShalom(
        modifier = modifier.fillMaxWidth(),
        alTocar = alTocar,
        forma = RoundedCornerShape(22.dp),
        relleno = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FotoRedonda(ruta = cliente.fotoRuta, nombre = cliente.nombre, tamano = 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cliente.nombre + (cliente.apodo?.let { " ($it)" } ?: ""),
                    style = MaterialTheme.typography.titleMedium,
                    color = Paleta.Marfil,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                cliente.usuarioTiktok?.let {
                    Text(
                        text = "@$it",
                        style = MaterialTheme.typography.bodySmall,
                        color = Paleta.OroClaro,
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
            Column(horizontalAlignment = Alignment.End) {
                InsigniaCaja(numero = cliente.numeroCaja)
                when {
                    cliente.saldo > 0 -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = Dinero.formatear(cliente.saldo),
                            style = Estilos.cifraChica.copy(fontSize = 15.sp, lineHeight = 18.sp),
                            color = Paleta.Coral,
                            maxLines = 1,
                        )
                        Rotulo("debe", color = Paleta.TextoTenue)
                    }
                    cliente.saldo < 0 -> {
                        Spacer(Modifier.height(8.dp))
                        Rotulo("Saldo a favor", color = Paleta.Jade)
                    }
                    cliente.prendasEnCaja > 0 -> {
                        Spacer(Modifier.height(8.dp))
                        Rotulo("Al día", color = Paleta.Jade)
                    }
                }
            }
        }
    }
}
