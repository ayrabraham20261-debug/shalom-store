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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.CategoriaGasto
import com.shalomstore.app.core.modelo.MetodoPago
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.modelo.DatosGasto
import com.shalomstore.app.domain.modelo.GastoPorCategoria
import com.shalomstore.app.domain.modelo.GastoVista
import com.shalomstore.app.domain.modelo.Periodo
import com.shalomstore.app.domain.repositorio.FinanzasRepositorio
import com.shalomstore.app.ui.componentes.CampoDinero
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.SelectorOpciones
import com.shalomstore.app.ui.componentes.ViewModelBase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GastosViewModel @Inject constructor(
    private val finanzas: FinanzasRepositorio,
) : ViewModelBase() {

    private val periodoElegido = MutableStateFlow(Periodo.MES)
    val periodo: StateFlow<Periodo> = periodoElegido.asStateFlow()

    val gastos: StateFlow<List<GastoVista>> = periodoElegido
        .flatMapLatest { p -> p.rango(System.currentTimeMillis()).let { (desde, hasta) -> finanzas.observarGastos(desde, hasta) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val porCategoria: StateFlow<List<GastoPorCategoria>> = periodoElegido
        .flatMapLatest { p -> p.rango(System.currentTimeMillis()).let { (desde, hasta) -> finanzas.observarGastosPorCategoria(desde, hasta) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun elegirPeriodo(nuevo: Periodo) {
        periodoElegido.value = nuevo
    }

    fun guardar(id: String?, categoria: CategoriaGasto, descripcion: String, montoTexto: String, metodo: MetodoPago, fecha: Long, alTerminar: () -> Unit) {
        val monto = Dinero.parsear(montoTexto) ?: return avisar("Escribí el monto.")
        ejecutar {
            finanzas.guardarGasto(id, DatosGasto(fecha, categoria, descripcion, monto, metodo))
            avisar(if (id == null) "Gasto cargado" else "Gasto actualizado")
            alTerminar()
        }
    }

    fun borrar(id: String, alTerminar: () -> Unit) {
        ejecutar {
            finanzas.borrarGasto(id)
            avisar("Gasto borrado")
            alTerminar()
        }
    }
}

/** null = gasto nuevo; si no, el gasto que se edita. */
private data class EdicionGasto(val gasto: GastoVista?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GastosScreen(alVolver: () -> Unit, viewModel: GastosViewModel = hiltViewModel()) {
    val periodo by viewModel.periodo.collectAsStateWithLifecycle()
    val gastos by viewModel.gastos.collectAsStateWithLifecycle()
    val porCategoria by viewModel.porCategoria.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var edicion by remember { mutableStateOf<EdicionGasto?>(null) }
    EfectoMensajes(viewModel.mensajes, snackbar)

    PantallaInterna(
        titulo = "Gastos",
        alVolver = alVolver,
        snackbar = snackbar,
        botonFlotante = {
            ExtendedFloatingActionButton(
                onClick = { edicion = EdicionGasto(null) },
                icon = { Icon(imageVector = Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nuevo gasto") },
            )
        },
    ) { relleno ->
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SelectorPeriodo(periodo, viewModel::elegirPeriodo) }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Total de gastos", style = MaterialTheme.typography.labelLarge)
                        Text(Dinero.formatear(gastos.sumOf { it.monto }), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        porCategoria.forEach { fila ->
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                Text(fila.categoria.etiqueta, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                Text(Dinero.formatear(fila.total), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text(
                            text = "La compra de ropa no se carga acá: se registra como ingreso de mercadería en Inventario.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
            if (gastos.isEmpty()) {
                item { EstadoVacio(titulo = "Sin gastos en este período", texto = "Tocá “Nuevo gasto” para cargar envíos, publicidad, bolsas, etc.") }
            }
            items(gastos, key = { it.id }) { gasto ->
                Card(modifier = Modifier.fillMaxWidth().clickable { edicion = EdicionGasto(gasto) }) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(gasto.descripcion, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${gasto.categoria.etiqueta} · ${gasto.metodo.etiqueta} · ${Fechas.fecha(gasto.fecha)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(Dinero.formatear(gasto.monto), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    edicion?.let { actual ->
        DialogoGasto(
            gasto = actual.gasto,
            alGuardar = { categoria, descripcion, monto, metodo ->
                viewModel.guardar(actual.gasto?.id, categoria, descripcion, monto, metodo, actual.gasto?.fecha ?: System.currentTimeMillis()) {
                    edicion = null
                }
            },
            alBorrar = actual.gasto?.let { gasto -> { viewModel.borrar(gasto.id) { edicion = null } } },
            alCancelar = { edicion = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorPeriodo(periodo: Periodo, alElegir: (Periodo) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(Periodo.entries.toList()) { opcion ->
            FilterChip(selected = opcion == periodo, onClick = { alElegir(opcion) }, label = { Text(opcion.etiqueta) })
        }
    }
}

@Composable
private fun DialogoGasto(
    gasto: GastoVista?,
    alGuardar: (CategoriaGasto, String, String, MetodoPago) -> Unit,
    alBorrar: (() -> Unit)?,
    alCancelar: () -> Unit,
) {
    var categoria by remember { mutableStateOf(gasto?.categoria ?: CategoriaGasto.ENVIOS) }
    var descripcion by remember { mutableStateOf(gasto?.descripcion.orEmpty()) }
    var monto by remember { mutableStateOf(gasto?.monto?.let(Dinero::paraEditar).orEmpty()) }
    var metodo by remember { mutableStateOf(gasto?.metodo ?: MetodoPago.EFECTIVO) }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(if (gasto == null) "Nuevo gasto" else "Editar gasto") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectorOpciones(
                    etiqueta = "Categoría",
                    opciones = CategoriaGasto.entries.toList(),
                    seleccion = categoria,
                    texto = { it.etiqueta },
                    alElegir = { categoria = it },
                )
                CampoTexto(valor = descripcion, alCambiar = { descripcion = it }, etiqueta = "¿En qué? *")
                CampoDinero(valor = monto, alCambiar = { monto = it }, etiqueta = "Monto *")
                SelectorOpciones(
                    etiqueta = "Medio de pago",
                    opciones = MetodoPago.entries.toList(),
                    seleccion = metodo,
                    texto = { it.etiqueta },
                    alElegir = { metodo = it },
                )
                if (alBorrar != null) {
                    TextButton(onClick = alBorrar) { Text("Borrar este gasto", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { alGuardar(categoria, descripcion, monto, metodo) }, enabled = descripcion.isNotBlank() && monto.isNotBlank()) {
                Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}
