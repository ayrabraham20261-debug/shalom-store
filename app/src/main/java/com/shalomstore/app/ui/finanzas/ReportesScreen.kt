package com.shalomstore.app.ui.finanzas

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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.domain.modelo.Periodo
import com.shalomstore.app.domain.modelo.ProductoVendido
import com.shalomstore.app.domain.modelo.ResumenPeriodo
import com.shalomstore.app.domain.modelo.TransmisionResumen
import com.shalomstore.app.domain.modelo.VarianteStockBajo
import com.shalomstore.app.domain.reglas.ReglasFinanzas
import com.shalomstore.app.domain.reglas.ReglasInventario
import com.shalomstore.app.domain.repositorio.FinanzasRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.FilaDato
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.live.FilaTransmision
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportesViewModel @Inject constructor(
    private val finanzas: FinanzasRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    val verGanancias: Boolean = sesion.actual().puede(Permiso.VER_COSTOS_Y_GANANCIAS)

    private val periodoElegido = MutableStateFlow(Periodo.MES)
    val periodo: StateFlow<Periodo> = periodoElegido.asStateFlow()

    private fun <T> porPeriodo(inicial: T, consulta: (Long, Long) -> Flow<T>): StateFlow<T> = periodoElegido
        .flatMapLatest { p -> p.rango(System.currentTimeMillis()).let { (desde, hasta) -> consulta(desde, hasta) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), inicial)

    val resumen: StateFlow<ResumenPeriodo> = porPeriodo(ResumenPeriodo(), finanzas::observarResumen)
    val topProductos: StateFlow<List<ProductoVendido>> = porPeriodo(emptyList(), finanzas::observarTopProductos)
    val lives: StateFlow<List<TransmisionResumen>> = porPeriodo(emptyList(), finanzas::observarLives)
    val stockBajo: StateFlow<List<VarianteStockBajo>> = finanzas.observarStockBajo(umbral = 1)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun elegirPeriodo(nuevo: Periodo) {
        periodoElegido.value = nuevo
    }
}

@Composable
fun ReportesScreen(
    alVolver: () -> Unit,
    alAbrirTransmision: (String) -> Unit,
    alAbrirProducto: (String) -> Unit,
    viewModel: ReportesViewModel = hiltViewModel(),
) {
    val periodo by viewModel.periodo.collectAsStateWithLifecycle()
    val resumen by viewModel.resumen.collectAsStateWithLifecycle()
    val topProductos by viewModel.topProductos.collectAsStateWithLifecycle()
    val lives by viewModel.lives.collectAsStateWithLifecycle()
    val stockBajo by viewModel.stockBajo.collectAsStateWithLifecycle()

    PantallaInterna(titulo = "Reportes", alVolver = alVolver) { relleno ->
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SelectorPeriodo(periodo, viewModel::elegirPeriodo) }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        FilaDato("Vendido", Dinero.formatear(resumen.ventas), destacado = true)
                        FilaDato("Prendas vendidas", resumen.prendas.toString())
                        FilaDato("Cobrado", Dinero.formatear(resumen.cobrado))
                        FilaDato("Gastos", Dinero.formatear(resumen.gastos))
                    }
                }
            }
            if (viewModel.verGanancias) {
                item {
                    val ganancia = resumen.ganancia()
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (ganancia >= 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            FilaDato("Vendido", Dinero.formatear(resumen.ventas))
                            FilaDato("− Costo de la ropa vendida", Dinero.formatear(resumen.costoVendido))
                            FilaDato("− Gastos", Dinero.formatear(resumen.gastos))
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            FilaDato(if (ganancia >= 0) "Ganancia" else "Pérdida", Dinero.formatear(kotlin.math.abs(ganancia)), destacado = true)
                            ReglasFinanzas.margenSobreVentas(resumen)?.let { margen ->
                                Text("Margen: $margen % de lo vendido", style = MaterialTheme.typography.bodySmall)
                            }
                            if (resumen.prendasSinCosto > 0) {
                                Text(
                                    text = "${resumen.prendasSinCosto} prendas vendidas no tienen costo cargado: la ganancia real es menor.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (topProductos.isNotEmpty()) {
                item { TituloSeccion("Lo más vendido") }
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            topProductos.forEachIndexed { indice, producto ->
                                if (indice > 0) HorizontalDivider()
                                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                                    Text("${indice + 1}. ${producto.descripcion}", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${producto.prendas} · ${Dinero.formatear(producto.total)}", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
            if (lives.isNotEmpty()) {
                item { TituloSeccion("Lives del período (de mayor a menor venta)") }
                items(lives, key = { it.id }) { live -> FilaTransmision(live) { alAbrirTransmision(live.id) } }
            }
            if (stockBajo.isNotEmpty()) {
                item { TituloSeccion("Para reponer (stock 1 o menos)") }
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            stockBajo.forEachIndexed { indice, variante ->
                                if (indice > 0) HorizontalDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { alAbrirProducto(variante.productoId) }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = "${variante.codigo} · ${variante.nombre} · ${ReglasInventario.textoVariante(variante.talle, variante.color)}",
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = variante.stock.toString(),
                                        fontWeight = FontWeight.Bold,
                                        color = if (variante.stock <= 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
