package com.shalomstore.app.ui.inicio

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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shalomstore.app.core.util.Dinero

private data class Indicador(val titulo: String, val valor: String, val icono: ImageVector)

private data class Modulo(
    val titulo: String,
    val descripcion: String,
    val etapa: Int,
    val icono: ImageVector,
)

private val modulos = listOf(
    Modulo("Clientes y cajas", "Número de caja único y permanente, foto, apodo y @ de TikTok", 1, Icons.Filled.Person),
    Modulo("Inventario", "Prendas, talles, colores, precios y stock", 2, Icons.Filled.ShoppingCart),
    Modulo("Modo Live", "Apartados rápidos durante la transmisión y cajas acumuladas", 3, Icons.Filled.PlayArrow),
    Modulo("Pagos y deudas", "Pagos parciales, saldos, entregas e historial", 4, Icons.Filled.CheckCircle),
    Modulo("Usuarios y permisos", "Dueño/a, administradores y empleados", 5, Icons.Filled.Lock),
    Modulo("Sincronización", "Varios celulares, con y sin internet", 6, Icons.Filled.Refresh),
    Modulo("Gastos y ganancias", "Gastos, costos, ganancias y reportes", 7, Icons.Filled.DateRange),
    Modulo("Copias de seguridad", "Automáticas, a Google Drive y restauración", 8, Icons.Filled.Build),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(viewModel: InicioViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val resumen = estado.resumen

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(text = "SHALOM STORE", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { relleno ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { TarjetaEstadoProyecto() }
            item {
                FilaIndicadores(
                    izquierda = Indicador("Clientes", resumen.clientes.toString(), Icons.Filled.Person),
                    derecha = Indicador("Productos", resumen.productos.toString(), Icons.Filled.ShoppingCart),
                )
            }
            item {
                FilaIndicadores(
                    izquierda = Indicador("Prendas apartadas", resumen.apartados.toString(), Icons.Filled.Star),
                    derecha = Indicador("Deudas", Dinero.formatear(resumen.deudaTotalCentavos), Icons.Filled.Warning),
                )
            }
            item {
                Text(
                    text = "Módulos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(modulos) { modulo -> TarjetaModulo(modulo) }
        }
    }
}

@Composable
private fun TarjetaEstadoProyecto() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Etapa 0 lista",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "La base de datos ya funciona en este celular. Los números de abajo son reales: " +
                    "se completan a medida que se cargan clientes, prendas y ventas.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "Próxima etapa: clientes y números de caja.",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun FilaIndicadores(izquierda: Indicador, derecha: Indicador) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TarjetaIndicador(indicador = izquierda, modifier = Modifier.weight(1f))
        TarjetaIndicador(indicador = derecha, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun TarjetaIndicador(indicador: Indicador, modifier: Modifier = Modifier) {
    ElevatedCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = indicador.icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
            )
            Text(
                text = indicador.valor,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = indicador.titulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TarjetaModulo(modulo: Modulo) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                imageVector = modulo.icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = modulo.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = modulo.descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Text(
                    text = "Etapa ${modulo.etapa}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}
