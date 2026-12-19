package com.shalomstore.app.ui.cobranzas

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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.modelo.CajaAbierta
import com.shalomstore.app.domain.modelo.ConfigTienda
import com.shalomstore.app.domain.modelo.Deudor
import com.shalomstore.app.domain.reglas.ReglasVentas
import com.shalomstore.app.domain.repositorio.TiendaRepositorio
import com.shalomstore.app.domain.repositorio.VentasRepositorio
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.InsigniaCaja
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.abrirWhatsApp
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class CobranzasViewModel @Inject constructor(
    ventas: VentasRepositorio,
    private val tienda: TiendaRepositorio,
) : ViewModelBase() {
    val cajas: StateFlow<List<CajaAbierta>> = ventas.observarCajasAbiertas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val deudores: StateFlow<List<Deudor>> = ventas.observarDeudores()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val config: StateFlow<ConfigTienda> = tienda.observarConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConfigTienda())

    fun recordatorio(deudor: Deudor): String =
        "¡Hola ${deudor.nombre.trim().substringBefore(' ')}! 👋 Te recordamos que en ${config.value.nombre} " +
            "tu caja N° ${deudor.numeroCaja} tiene un saldo pendiente de ${Dinero.formatear(deudor.saldo)}. " +
            "Cuando puedas, avisanos por acá. ¡Gracias! 💜"
}

@Composable
fun CobranzasScreen(
    alVolver: () -> Unit,
    alAbrirCliente: (String) -> Unit,
    viewModel: CobranzasViewModel = hiltViewModel(),
) {
    val cajas by viewModel.cajas.collectAsStateWithLifecycle()
    val deudores by viewModel.deudores.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var pestana by rememberSaveable { mutableStateOf(0) }
    val ahora = System.currentTimeMillis()

    PantallaInterna(titulo = "Cajas y cobranzas", alVolver = alVolver) { relleno ->
        Column(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
        ) {
            TabRow(selectedTabIndex = pestana) {
                Tab(selected = pestana == 0, onClick = { pestana = 0 }, text = { Text("Cajas abiertas (${cajas.size})") })
                Tab(selected = pestana == 1, onClick = { pestana = 1 }, text = { Text("Deudores (${deudores.size})") })
            }
            if (pestana == 0) {
                if (cajas.isEmpty()) {
                    EstadoVacio(titulo = "No hay cajas abiertas", texto = "Cuando se aparten prendas, cada caja aparece acá hasta que se entrega.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Text(
                                text = "${cajas.sumOf { it.prendas }} prendas apartadas · ${Dinero.formatear(cajas.sumOf { it.totalApartado })}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        items(cajas, key = { it.clienteId }) { caja ->
                            val vencida = ReglasVentas.cajaVencida(caja.primerApartado, ahora, config.diasLimiteApartado)
                            Card(modifier = Modifier.fillMaxWidth().clickable { alAbrirCliente(caja.clienteId) }) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    InsigniaCaja(numero = caja.numeroCaja)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(caja.nombre, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${caja.prendas} prendas · desde ${Fechas.fecha(caja.primerApartado)}" +
                                                if (vencida) " · VENCIDA" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (vencida) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(Dinero.formatear(caja.totalApartado), fontWeight = FontWeight.Bold)
                                        if (caja.saldo > 0) {
                                            Text("debe ${Dinero.formatear(caja.saldo)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (deudores.isEmpty()) {
                    EstadoVacio(titulo = "Nadie debe 🎉", texto = "Cuando un cliente tenga saldo pendiente, aparece acá.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Text(
                                text = "Total a cobrar: ${Dinero.formatear(deudores.sumOf { it.saldo })}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        items(deudores, key = { it.clienteId }) { deudor ->
                            Card(modifier = Modifier.fillMaxWidth().clickable { alAbrirCliente(deudor.clienteId) }) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    FotoRedonda(ruta = deudor.fotoRuta, nombre = deudor.nombre)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(deudor.nombre, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "Caja ${deudor.numeroCaja}" + (deudor.usuarioTiktok?.let { " · @$it" } ?: ""),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        Text(
                                            text = Dinero.formatear(deudor.saldo),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    TextButton(onClick = { abrirWhatsApp(contexto, deudor.telefono, viewModel.recordatorio(deudor)) }) {
                                        Text("Recordar")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
