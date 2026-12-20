package com.shalomstore.app.ui.finanzas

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.shalomstore.app.ui.componentes.BarrasRanking
import com.shalomstore.app.ui.componentes.BotonFlotanteDorado
import com.shalomstore.app.ui.componentes.CampoDinero
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.ChipFiltro
import com.shalomstore.app.ui.componentes.CifraAnimada
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.FilaRanking
import com.shalomstore.app.ui.componentes.IconoEnCirculo
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.SelectorOpciones
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.aparecer
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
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
            BotonFlotanteDorado(texto = "Nuevo gasto", icono = IconosShalom.Agregar, alTocar = { edicion = EdicionGasto(null) })
        },
    ) { relleno ->
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SelectorPeriodo(periodo, viewModel::elegirPeriodo) }
            item {
                TarjetaShalom(modifier = Modifier.fillMaxWidth().aparecer(0), destacada = true, relleno = PaddingValues(20.dp)) {
                    Rotulo("Total de gastos · ${periodo.etiqueta}", color = Paleta.OroClaro)
                    Spacer(Modifier.height(4.dp))
                    CifraAnimada(valor = gastos.sumOf { it.monto }, formato = Dinero::entero, estilo = Estilos.cifraGrande)
                    if (porCategoria.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        BarrasRanking(
                            filas = porCategoria.map { FilaRanking(it.categoria.etiqueta, it.total) },
                            formato = Dinero::entero,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "La compra de ropa no se carga acá: se registra como ingreso de mercadería en Inventario.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Paleta.TextoTenue,
                    )
                }
            }
            if (gastos.isEmpty()) {
                item {
                    EstadoVacio(
                        titulo = "Sin gastos en este período",
                        texto = "Tocá “Nuevo gasto” para cargar envíos, publicidad, bolsas, etc.",
                        icono = IconosShalom.Recibo,
                    )
                }
            } else {
                item { TituloSeccion("Detalle") }
            }
            items(gastos, key = { it.id }) { gasto ->
                TarjetaShalom(
                    modifier = Modifier.fillMaxWidth(),
                    alTocar = { edicion = EdicionGasto(gasto) },
                    forma = RoundedCornerShape(20.dp),
                    relleno = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconoEnCirculo(IconosShalom.Recibo, tamano = 38.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(gasto.descripcion, style = MaterialTheme.typography.titleSmall, color = Paleta.Marfil)
                            Text(
                                "${gasto.categoria.etiqueta} · ${gasto.metodo.etiqueta} · ${Fechas.fecha(gasto.fecha)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Paleta.TextoTenue,
                            )
                        }
                        Text(Dinero.formatear(gasto.monto), style = Estilos.cifraChica.copy(fontSize = 15.sp), color = Paleta.Champagne)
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

/** Filtro de período (hoy, semana, mes…) como píldoras doradas. */
@Composable
fun SelectorPeriodo(periodo: Periodo, alElegir: (Periodo) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(Periodo.entries.toList()) { opcion ->
            ChipFiltro(texto = opcion.etiqueta, elegido = opcion == periodo, alTocar = { alElegir(opcion) })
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
