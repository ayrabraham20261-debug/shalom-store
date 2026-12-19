package com.shalomstore.app.ui.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.PantallaPrincipal
import com.shalomstore.app.ui.componentes.TituloSeccion

private data class Indicador(val titulo: String, val valor: String, val icono: ImageVector, val alTocar: (() -> Unit)? = null)

@Composable
fun InicioScreen(
    alIrAlLive: () -> Unit,
    alNuevoCliente: () -> Unit,
    alIrACobranzas: () -> Unit,
    alIrAReportes: () -> Unit,
    alIrAInventario: () -> Unit,
    viewModel: InicioViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    PantallaPrincipal(titulo = estado.nombreTienda) { relleno ->
        if (estado.cargando) {
            CargandoCentro(Modifier.padding(relleno))
            return@PantallaPrincipal
        }
        val resumen = estado.resumen
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (viewModel.nombreUsuario.isNotEmpty()) {
                item {
                    Text(
                        "Hola, ${viewModel.nombreUsuario}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item { TarjetaLive(estado, alIrAlLive) }
            if (viewModel.verNumeros) {
                item { TituloSeccion("Hoy") }
                item {
                    FilaIndicadores(
                        Indicador("Vendido hoy", Dinero.formatear(estado.hoy.ventas), Icons.Filled.Star, alIrAReportes),
                        Indicador("Cobrado hoy", Dinero.formatear(estado.hoy.cobrado), Icons.Filled.CheckCircle, alIrAReportes),
                    )
                }
            }
            item { TituloSeccion("La tienda") }
            val irACobranzas = alIrACobranzas.takeIf { viewModel.verCobranzas }
            val clientes = Indicador("Clientes", resumen.clientes.toString(), Icons.Filled.Person)
            item {
                FilaIndicadores(
                    Indicador("Cajas abiertas", "${resumen.cajasAbiertas} (${resumen.apartados} prendas)", Icons.Filled.DateRange, irACobranzas),
                    if (viewModel.verNumeros) Indicador("A cobrar", Dinero.formatear(resumen.deudaTotalCentavos), Icons.Filled.Warning, irACobranzas) else clientes,
                )
            }
            item {
                FilaIndicadores(
                    if (viewModel.verNumeros) clientes else Indicador("Prendas apartadas", resumen.apartados.toString(), Icons.Filled.Star, irACobranzas),
                    Indicador("Prendas cargadas", resumen.productos.toString(), Icons.Filled.ShoppingCart, alIrAInventario),
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (viewModel.puedeCrearClientes) {
                        OutlinedButton(onClick = alNuevoCliente, modifier = Modifier.weight(1f)) { Text("Nuevo cliente") }
                    }
                    if (viewModel.verNumeros) {
                        OutlinedButton(onClick = alIrAReportes, modifier = Modifier.weight(1f)) { Text("Reportes") }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaLive(estado: InicioUiState, alIrAlLive: () -> Unit) {
    val live = estado.live
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (live != null) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (live != null) {
                Text("🔴 ${live.titulo}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Desde las ${Fechas.hora(live.inicio)} · ${live.prendas} prendas · ${live.clientes} clientes · ${Dinero.formatear(live.total)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = alIrAlLive, modifier = Modifier.fillMaxWidth()) { Text("Ir al live") }
            } else {
                Text("No hay un live en curso", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Cuando empieces la transmisión, abrí el Modo Live para apartar rápido.", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = alIrAlLive, modifier = Modifier.fillMaxWidth()) { Text("Ir al Modo Live") }
            }
        }
    }
}

@Composable
private fun FilaIndicadores(izquierda: Indicador, derecha: Indicador) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TarjetaIndicador(izquierda, Modifier.weight(1f))
        TarjetaIndicador(derecha, Modifier.weight(1f))
    }
}

@Composable
private fun TarjetaIndicador(indicador: Indicador, modifier: Modifier = Modifier) {
    val tocable = indicador.alTocar?.let { Modifier.clickable(onClick = it) } ?: Modifier
    ElevatedCard(modifier = modifier.then(tocable)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(imageVector = indicador.icono, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(
                text = indicador.valor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = indicador.titulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
