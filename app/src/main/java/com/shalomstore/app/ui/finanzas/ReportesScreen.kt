package com.shalomstore.app.ui.finanzas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.domain.modelo.EscalaGrafico
import com.shalomstore.app.domain.modelo.GastoPorCategoria
import com.shalomstore.app.domain.modelo.Periodo
import com.shalomstore.app.domain.modelo.ProductoVendido
import com.shalomstore.app.domain.modelo.PuntoVentas
import com.shalomstore.app.domain.modelo.ResumenPeriodo
import com.shalomstore.app.domain.modelo.TransmisionResumen
import com.shalomstore.app.domain.modelo.VarianteStockBajo
import com.shalomstore.app.domain.reglas.ReglasFinanzas
import com.shalomstore.app.domain.reglas.ReglasInventario
import com.shalomstore.app.domain.repositorio.FinanzasRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.BarrasRanking
import com.shalomstore.app.ui.componentes.CifraAnimada
import com.shalomstore.app.ui.componentes.ColumnasVentas
import com.shalomstore.app.ui.componentes.FilaRanking
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.Pildora
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.Separador
import com.shalomstore.app.ui.componentes.TarjetaIndicador
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.aparecer
import com.shalomstore.app.ui.live.FilaTransmision
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class SerieVentas(val escala: EscalaGrafico, val puntos: List<PuntoVentas>)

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
    val gastosPorCategoria: StateFlow<List<GastoPorCategoria>> = porPeriodo(emptyList(), finanzas::observarGastosPorCategoria)

    /** Ventas agrupadas por hora, día o mes según el período elegido (para el gráfico). */
    val serie: StateFlow<SerieVentas> = periodoElegido
        .flatMapLatest { p ->
            val (desde, hasta, escala) = ReglasFinanzas.rangoGrafico(p, System.currentTimeMillis())
            finanzas.observarVentasFechadas(desde, hasta).map { ventas ->
                SerieVentas(escala, ReglasFinanzas.serieVentas(ventas, desde, hasta, escala))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SerieVentas(EscalaGrafico.DIA, emptyList()))

    fun elegirPeriodo(nuevo: Periodo) {
        periodoElegido.value = nuevo
    }
}

private val argentina = Locale.forLanguageTag("es-AR")
private val formatoDiaSemana = DateTimeFormatter.ofPattern("EEE d MMM", argentina)
private val formatoMesLargo = DateTimeFormatter.ofPattern("MMMM yyyy", argentina)
private val formatoMesCorto = DateTimeFormatter.ofPattern("MMM", argentina)

private fun etiquetaCorta(punto: PuntoVentas, escala: EscalaGrafico): String {
    val fecha = Instant.ofEpochMilli(punto.inicio).atZone(ZoneId.systemDefault())
    return when (escala) {
        EscalaGrafico.HORA -> fecha.hour.toString()
        EscalaGrafico.DIA -> fecha.dayOfMonth.toString()
        EscalaGrafico.MES -> fecha.format(formatoMesCorto).trimEnd('.')
    }
}

private fun etiquetaLarga(punto: PuntoVentas, escala: EscalaGrafico): String {
    val fecha = Instant.ofEpochMilli(punto.inicio).atZone(ZoneId.systemDefault())
    return when (escala) {
        EscalaGrafico.HORA -> "De ${fecha.hour} a ${fecha.hour + 1} h"
        EscalaGrafico.DIA -> fecha.format(formatoDiaSemana).replace(".", "")
        EscalaGrafico.MES -> fecha.format(formatoMesLargo)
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
    val gastosPorCategoria by viewModel.gastosPorCategoria.collectAsStateWithLifecycle()
    val serie by viewModel.serie.collectAsStateWithLifecycle()

    PantallaInterna(titulo = "Reportes", alVolver = alVolver) { relleno ->
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { SelectorPeriodo(periodo, viewModel::elegirPeriodo) }
            item { TarjetaVentas(periodo, resumen, serie, Modifier.aparecer(0)) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.aparecer(1)) {
                    TarjetaIndicador(
                        titulo = "Cobrado",
                        valor = Dinero.entero(resumen.cobrado),
                        icono = IconosShalom.Billetera,
                        detalle = "Pagos menos reintegros",
                        modifier = Modifier.weight(1f),
                    )
                    TarjetaIndicador(
                        titulo = "Gastos",
                        valor = Dinero.entero(resumen.gastos),
                        icono = IconosShalom.Recibo,
                        detalle = "Envíos, publicidad, etc.",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (viewModel.verGanancias) {
                item { TarjetaGanancia(resumen, Modifier.aparecer(2)) }
            }
            if (gastosPorCategoria.isNotEmpty()) {
                item { TituloSeccion("Gastos por categoría") }
                item {
                    TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(18.dp)) {
                        BarrasRanking(
                            filas = gastosPorCategoria.map { FilaRanking(it.categoria.etiqueta, it.total) },
                            formato = Dinero::entero,
                        )
                    }
                }
            }
            if (topProductos.isNotEmpty()) {
                item { TituloSeccion("Lo más vendido") }
                item {
                    TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(18.dp)) {
                        BarrasRanking(
                            filas = topProductos.take(6).map { producto ->
                                FilaRanking(
                                    nombre = producto.descripcion,
                                    valor = producto.total,
                                    detalle = if (producto.prendas == 1) "1 prenda" else "${producto.prendas} prendas",
                                )
                            },
                            formato = Dinero::entero,
                        )
                    }
                }
            }
            if (lives.isNotEmpty()) {
                item { TituloSeccion("Lives del período") }
                items(lives, key = { it.id }) { live -> FilaTransmision(live) { alAbrirTransmision(live.id) } }
            }
            if (stockBajo.isNotEmpty()) {
                item { TituloSeccion("Para reponer") }
                item {
                    TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(vertical = 6.dp, horizontal = 8.dp)) {
                        stockBajo.forEachIndexed { indice, variante ->
                            if (indice > 0) Separador(Modifier.padding(horizontal = 8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { alAbrirProducto(variante.productoId) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(variante.nombre, style = MaterialTheme.typography.bodyMedium, color = Paleta.Marfil, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Rotulo(
                                        "${variante.codigo} · ${ReglasInventario.textoVariante(variante.talle, variante.color)}",
                                        color = Paleta.TextoTenue,
                                    )
                                }
                                Pildora(
                                    texto = if (variante.stock <= 0) "Agotado" else "Queda ${variante.stock}",
                                    color = if (variante.stock <= 0) Paleta.Coral else Paleta.Ambar,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Lo vendido en el período en grande, con el gráfico de columnas (se toca una para ver su monto). */
@Composable
private fun TarjetaVentas(periodo: Periodo, resumen: ResumenPeriodo, serie: SerieVentas, modifier: Modifier = Modifier) {
    TarjetaShalom(modifier = modifier.fillMaxWidth(), destacada = true, relleno = PaddingValues(20.dp)) {
        Rotulo("Vendido · ${periodo.etiqueta}", color = Paleta.OroClaro)
        Spacer(Modifier.height(4.dp))
        CifraAnimada(valor = resumen.ventas, formato = Dinero::entero, estilo = Estilos.cifraGrande.copy(fontSize = 40.sp, lineHeight = 46.sp))
        Text(
            text = "${resumen.prendas} prendas · ${ReglasFinanzas.pendienteDeCobro(resumen).let { if (it > 0) "falta cobrar ${Dinero.entero(it)}" else "todo cobrado" }}",
            style = MaterialTheme.typography.bodyMedium,
            color = Paleta.TextoSecundario,
        )
        if (serie.puntos.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            ColumnasVentas(
                valores = serie.puntos.map { it.total },
                etiquetas = serie.puntos.map { etiquetaCorta(it, serie.escala) },
                detalle = { i -> etiquetaLarga(serie.puntos[i], serie.escala) },
                formatoValor = Dinero::entero,
                formatoEje = Dinero::compacto,
            )
        }
    }
}

/** Ganancia del período y cómo se reparte lo vendido (costo, gastos y lo que queda). */
@Composable
private fun TarjetaGanancia(resumen: ResumenPeriodo, modifier: Modifier = Modifier) {
    val ganancia = resumen.ganancia()
    TarjetaShalom(modifier = modifier.fillMaxWidth(), relleno = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Rotulo(if (ganancia >= 0) "Ganancia" else "Pérdida", color = Paleta.OroClaro, modifier = Modifier.weight(1f))
            ReglasFinanzas.margenSobreVentas(resumen)?.let { margen ->
                Pildora(texto = "Margen $margen %", color = if (margen >= 0) Paleta.Jade else Paleta.Coral)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = (if (ganancia < 0) "−" else "") + Dinero.entero(kotlin.math.abs(ganancia)),
            style = Estilos.cifraGrande,
            color = if (ganancia >= 0) Paleta.Jade else Paleta.Coral,
        )
        if (resumen.ventas > 0) {
            Spacer(Modifier.height(16.dp))
            Rotulo("Cómo se reparte lo vendido", color = Paleta.TextoTenue)
            Spacer(Modifier.height(12.dp))
            BarrasRanking(
                filas = listOf(
                    FilaRanking("Costo de la ropa vendida", resumen.costoVendido),
                    FilaRanking("Gastos", resumen.gastos),
                    FilaRanking(if (ganancia >= 0) "Ganancia" else "Pérdida", kotlin.math.abs(ganancia)),
                ),
                formato = Dinero::entero,
                referencia = resumen.ventas,
            )
        }
        if (resumen.prendasSinCosto > 0) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "${resumen.prendasSinCosto} prendas vendidas no tienen costo cargado: la ganancia real es menor.",
                style = MaterialTheme.typography.bodySmall,
                color = Paleta.Ambar,
            )
        }
    }
}
