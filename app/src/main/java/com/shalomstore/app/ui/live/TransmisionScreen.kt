package com.shalomstore.app.ui.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.shalomstore.app.core.modelo.EstadoItem
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.modelo.ItemCajaVista
import com.shalomstore.app.domain.modelo.TransmisionResumen
import com.shalomstore.app.domain.repositorio.VentasRepositorio
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.FilaDato
import com.shalomstore.app.ui.componentes.InsigniaCaja
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.Separador
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TextoDorado
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.navegacion.RutaTransmision
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class TransmisionViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    ventas: VentasRepositorio,
) : ViewModelBase() {
    private val transmisionId: String = estadoGuardado.toRoute<RutaTransmision>().transmisionId

    val transmision: StateFlow<TransmisionResumen?> = ventas.observarTransmision(transmisionId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val items: StateFlow<List<ItemCajaVista>> = ventas.observarItemsDeTransmision(transmisionId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@Composable
fun TransmisionScreen(
    alVolver: () -> Unit,
    alAbrirCliente: (String) -> Unit,
    viewModel: TransmisionViewModel = hiltViewModel(),
) {
    val transmision by viewModel.transmision.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val datos = transmision
    PantallaInterna(titulo = datos?.titulo ?: "Live", alVolver = alVolver) { relleno ->
        if (datos == null) {
            CargandoCentro(Modifier.padding(relleno))
            return@PantallaInterna
        }
        val vendidos = items.filter { it.estado == EstadoItem.APARTADO || it.estado == EstadoItem.ENTREGADO }
        val porCliente = vendidos.groupBy { it.clienteId }.values.sortedBy { it.first().numeroCaja }
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                TarjetaShalom(modifier = Modifier.fillMaxWidth(), destacada = true, relleno = PaddingValues(20.dp)) {
                    Rotulo("Total vendido", color = Paleta.OroClaro)
                    Spacer(Modifier.height(4.dp))
                    TextoDorado(texto = Dinero.formatear(datos.total), estilo = Estilos.cifraGrande)
                    Spacer(Modifier.height(12.dp))
                    Separador()
                    Spacer(Modifier.height(6.dp))
                    FilaDato("Inicio", Fechas.fechaHora(datos.inicio))
                    FilaDato("Fin", datos.fin?.let(Fechas::fechaHora) ?: "En curso")
                    FilaDato("Clientes", datos.clientes.toString())
                    FilaDato("Prendas", datos.prendas.toString())
                    val canceladas = items.count { it.estado == EstadoItem.CANCELADO }
                    if (canceladas > 0) FilaDato("Cancelados", canceladas.toString())
                }
            }
            item { TituloSeccion("Por cliente") }
            items(porCliente, key = { it.first().clienteId }) { prendas ->
                val primera = prendas.first()
                TarjetaShalom(
                    modifier = Modifier.fillMaxWidth(),
                    alTocar = { alAbrirCliente(primera.clienteId) },
                    forma = RoundedCornerShape(22.dp),
                    relleno = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        InsigniaCaja(numero = primera.numeroCaja)
                        Text(
                            primera.clienteNombre,
                            style = MaterialTheme.typography.titleMedium,
                            color = Paleta.Marfil,
                            modifier = Modifier.weight(1f),
                        )
                        Text(Dinero.formatear(prendas.sumOf { it.total() }), style = Estilos.cifraChica.copy(fontSize = 15.sp), color = Paleta.Champagne)
                    }
                    Spacer(Modifier.height(8.dp))
                    prendas.forEach { prenda ->
                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                            Text(
                                text = (if (prenda.cantidad > 1) "${prenda.cantidad} × " else "") + prenda.descripcion,
                                style = MaterialTheme.typography.bodySmall,
                                color = Paleta.TextoSecundario,
                                modifier = Modifier.weight(1f),
                            )
                            Text(Dinero.formatear(prenda.total()), style = MaterialTheme.typography.bodySmall, color = Paleta.TextoTenue)
                        }
                    }
                }
            }
        }
    }
}
