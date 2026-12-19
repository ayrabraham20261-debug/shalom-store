package com.shalomstore.app.ui.clientes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.EstadoCliente
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.domain.modelo.ClienteResumen
import com.shalomstore.app.domain.repositorio.ClientesRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.CampoBusqueda
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.InsigniaCaja
import com.shalomstore.app.ui.componentes.PantallaPrincipal
import com.shalomstore.app.ui.componentes.ViewModelBase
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
                ExtendedFloatingActionButton(
                    onClick = alNuevoCliente,
                    icon = { Icon(imageVector = Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Nuevo cliente") },
                )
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
                modifier = Modifier.padding(16.dp),
            )
            val lista = clientes
            when {
                lista == null -> CargandoCentro()
                lista.isEmpty() && busqueda.isBlank() -> EstadoVacio(
                    titulo = "Todavía no hay clientes",
                    texto = "Tocá “Nuevo cliente” para cargar el primero. El número de caja se asigna solo.",
                )
                lista.isEmpty() -> EstadoVacio(
                    titulo = "Sin resultados",
                    texto = "Probá con otro nombre, @ de TikTok o número de caja.",
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(lista, key = { it.id }) { cliente ->
                        FilaCliente(cliente = cliente, alTocar = { alAbrirCliente(cliente.id) })
                    }
                }
            }
        }
    }
}

@Composable
fun FilaCliente(cliente: ClienteResumen, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = alTocar),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FotoRedonda(ruta = cliente.fotoRuta, nombre = cliente.nombre)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cliente.nombre + (cliente.apodo?.let { " ($it)" } ?: ""),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val detalle = listOfNotNull(
                    cliente.usuarioTiktok?.let { "@$it" },
                    if (cliente.prendasEnCaja > 0) "${cliente.prendasEnCaja} en la caja" else null,
                    if (cliente.estado == EstadoCliente.BLOQUEADO) "BLOQUEADO" else null,
                ).joinToString(" · ")
                if (detalle.isNotEmpty()) {
                    Text(
                        text = detalle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cliente.estado == EstadoCliente.BLOQUEADO) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                InsigniaCaja(numero = cliente.numeroCaja)
                if (cliente.saldo > 0) {
                    Text(
                        text = "Debe ${Dinero.formatear(cliente.saldo)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}
