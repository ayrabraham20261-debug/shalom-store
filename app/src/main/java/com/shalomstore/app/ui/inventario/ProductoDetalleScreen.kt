package com.shalomstore.app.ui.inventario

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.modelo.CostoProducto
import com.shalomstore.app.domain.modelo.LineaIngreso
import com.shalomstore.app.domain.modelo.MovimientoVista
import com.shalomstore.app.domain.modelo.ProductoDetalle
import com.shalomstore.app.domain.modelo.VarianteConStock
import com.shalomstore.app.domain.reglas.ReglasInventario
import com.shalomstore.app.domain.repositorio.InventarioRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.CampoDinero
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.FilaDato
import com.shalomstore.app.ui.componentes.FotoCuadrada
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.navegacion.RutaProductoDetalle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ProductoDetalleViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val inventario: InventarioRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    val productoId: String = estadoGuardado.toRoute<RutaProductoDetalle>().productoId
    val puedeVerCostos: Boolean = sesion.actual().puede(Permiso.VER_COSTOS_Y_GANANCIAS)
    val puedeGestionar: Boolean = sesion.actual().puede(Permiso.GESTIONAR_INVENTARIO)

    val producto: StateFlow<ProductoDetalle?> = inventario.observarProducto(productoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val variantes: StateFlow<List<VarianteConStock>> = inventario.observarVariantes(productoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val movimientos: StateFlow<List<MovimientoVista>> = inventario.observarMovimientos(productoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val costo: StateFlow<CostoProducto> = inventario.observarCosto(productoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CostoProducto(null, null))

    fun registrarIngreso(cantidades: Map<String, Int>, costoTexto: String, proveedor: String, alTerminar: () -> Unit) {
        val costoUnitario = if (costoTexto.isBlank()) {
            null
        } else {
            Dinero.parsear(costoTexto) ?: run {
                avisar("Revisá el costo.")
                return
            }
        }
        ejecutar {
            inventario.registrarIngreso(productoId, cantidades.map { LineaIngreso(it.key, it.value) }, costoUnitario, proveedor)
            avisar("Ingreso registrado: ${cantidades.values.sum()} prendas")
            alTerminar()
        }
    }

    fun ajustar(varianteId: String, cantidad: Int, motivo: String, alTerminar: () -> Unit) {
        ejecutar {
            inventario.ajustarStock(varianteId, cantidad, motivo)
            avisar("Stock ajustado")
            alTerminar()
        }
    }

    fun alternarActivo() {
        val actual = producto.value ?: return
        ejecutar {
            inventario.cambiarActivo(productoId, !actual.activo)
            avisar(if (actual.activo) "Prenda pausada: no aparece en el Modo Live" else "Prenda activa otra vez")
        }
    }
}

@Composable
fun ProductoDetalleScreen(
    alVolver: () -> Unit,
    alEditar: (String) -> Unit,
    viewModel: ProductoDetalleViewModel = hiltViewModel(),
) {
    val producto by viewModel.producto.collectAsStateWithLifecycle()
    val variantes by viewModel.variantes.collectAsStateWithLifecycle()
    val movimientos by viewModel.movimientos.collectAsStateWithLifecycle()
    val costo by viewModel.costo.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var menuAbierto by remember { mutableStateOf(false) }
    var mostrarIngreso by remember { mutableStateOf(false) }
    var varianteAjuste by remember { mutableStateOf<VarianteConStock?>(null) }
    EfectoMensajes(viewModel.mensajes, snackbar)

    val datos = producto
    PantallaInterna(
        titulo = datos?.codigo ?: "Prenda",
        alVolver = alVolver,
        snackbar = snackbar,
        acciones = {
            if (viewModel.puedeGestionar) {
                IconButton(onClick = { alEditar(viewModel.productoId) }) {
                    Icon(imageVector = Icons.Filled.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = { menuAbierto = true }) {
                    Icon(imageVector = Icons.Filled.MoreVert, contentDescription = "Más opciones")
                }
                DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                    DropdownMenuItem(
                        text = { Text(if (datos?.activo == false) "Activar para la venta" else "Pausar (no se vende)") },
                        onClick = {
                            menuAbierto = false
                            viewModel.alternarActivo()
                        },
                    )
                }
            }
        },
    ) { relleno ->
        if (datos == null) {
            CargandoCentro(Modifier.padding(relleno))
            return@PantallaInterna
        }
        val activas = variantes.filter { it.activo }
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { EncabezadoProducto(datos, costo, viewModel.puedeVerCostos, activas.sumOf { it.stock }) }
            if (viewModel.puedeGestionar) {
                item {
                    Button(onClick = { mostrarIngreso = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Ingreso de mercadería")
                    }
                }
            }
            item {
                TituloSeccion("Stock por talle y color")
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        activas.forEachIndexed { indice, variante ->
                            if (indice > 0) HorizontalDivider()
                            FilaVariante(
                                variante = variante,
                                alTocar = if (viewModel.puedeGestionar) ({ varianteAjuste = variante }) else null,
                            )
                        }
                    }
                }
                if (viewModel.puedeGestionar) {
                    Text(
                        text = "Tocá un talle/color para ajustar su stock.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (movimientos.isNotEmpty()) {
                item { TituloSeccion("Movimientos") }
                items(movimientos, key = { it.id }) { movimiento -> FilaMovimiento(movimiento) }
            }
        }
    }

    if (mostrarIngreso) {
        DialogoIngreso(
            variantes = variantes.filter { it.activo },
            pedirCosto = viewModel.puedeVerCostos,
            alConfirmar = { cantidades, costoTexto, proveedor ->
                viewModel.registrarIngreso(cantidades, costoTexto, proveedor) { mostrarIngreso = false }
            },
            alCancelar = { mostrarIngreso = false },
        )
    }
    varianteAjuste?.let { variante ->
        DialogoAjuste(
            variante = variante,
            alConfirmar = { cantidad, motivo ->
                viewModel.ajustar(variante.id, cantidad, motivo) { varianteAjuste = null }
            },
            alCancelar = { varianteAjuste = null },
        )
    }
}

@Composable
private fun EncabezadoProducto(producto: ProductoDetalle, costo: CostoProducto, verCostos: Boolean, stock: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        FotoCuadrada(ruta = producto.fotoRuta, texto = producto.codigo, tamano = 120.dp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = producto.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = listOfNotNull(producto.codigo, producto.categoriaNombre).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = Dinero.formatear(producto.precioVenta), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                text = if (stock > 0) "Stock total: $stock" else "Sin stock",
                style = MaterialTheme.typography.labelLarge,
                color = if (stock > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
            if (!producto.activo) {
                Text(text = "PAUSADA", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (verCostos) {
        val referencia = costo.costoPromedio ?: costo.costoReferencia
        Card(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                FilaDato("Costo promedio de compra", costo.costoPromedio?.let(Dinero::formatear) ?: "—")
                FilaDato("Último costo cargado", costo.costoReferencia?.let(Dinero::formatear) ?: "—")
                FilaDato(
                    etiqueta = "Margen",
                    valor = referencia?.let { ReglasInventario.margen(producto.precioVenta, it) }?.let { "$it %" } ?: "Cargá el costo",
                    destacado = true,
                )
            }
        }
    }
    producto.descripcion?.let {
        Text(text = it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun FilaVariante(variante: VarianteConStock, alTocar: (() -> Unit)?) {
    val modificador = if (alTocar != null) Modifier.clickable(onClick = alTocar) else Modifier
    Row(
        modifier = modificador
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = ReglasInventario.textoVariante(variante.talle, variante.color),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = variante.stock.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = when {
                variante.stock < 0 -> MaterialTheme.colorScheme.error
                variante.stock == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.primary
            },
        )
    }
}

@Composable
private fun FilaMovimiento(movimiento: MovimientoVista) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${movimiento.tipo.etiqueta} · " +
                    ReglasInventario.textoVariante(movimiento.talle, movimiento.color),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = listOfNotNull(Fechas.fechaHora(movimiento.fecha), movimiento.nota).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = if (movimiento.cantidad > 0) "+${movimiento.cantidad}" else movimiento.cantidad.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (movimiento.cantidad > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun DialogoIngreso(
    variantes: List<VarianteConStock>,
    pedirCosto: Boolean,
    alConfirmar: (cantidades: Map<String, Int>, costo: String, proveedor: String) -> Unit,
    alCancelar: () -> Unit,
) {
    var cantidades by remember { mutableStateOf(mapOf<String, String>()) }
    var costo by remember { mutableStateOf("") }
    var proveedor by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Ingreso de mercadería") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("¿Cuántas entraron de cada una?", style = MaterialTheme.typography.bodyMedium)
                variantes.forEach { variante ->
                    CampoTexto(
                        valor = cantidades[variante.id].orEmpty(),
                        alCambiar = { texto -> cantidades = cantidades + (variante.id to texto.filter(Char::isDigit).take(4)) },
                        etiqueta = ReglasInventario.textoVariante(variante.talle, variante.color),
                        teclado = KeyboardType.Number,
                    )
                }
                if (pedirCosto) {
                    CampoDinero(valor = costo, alCambiar = { costo = it }, etiqueta = "Costo por unidad (opcional)")
                }
                CampoTexto(valor = proveedor, alCambiar = { proveedor = it }, etiqueta = "Proveedor (opcional)")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val numeros = cantidades.mapValues { it.value.toIntOrNull() ?: 0 }.filterValues { it > 0 }
                alConfirmar(numeros, costo, proveedor)
            }) { Text("Registrar") }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}

@Composable
private fun DialogoAjuste(variante: VarianteConStock, alConfirmar: (cantidad: Int, motivo: String) -> Unit, alCancelar: () -> Unit) {
    var sumar by remember { mutableStateOf(false) }
    var cantidad by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = {
            Text("Ajustar " + ReglasInventario.textoVariante(variante.talle, variante.color))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Stock actual: ${variante.stock}")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !sumar, onClick = { sumar = false })
                    Text("Restar (falla, pérdida…)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = sumar, onClick = { sumar = true })
                    Text("Sumar (apareció, recuento…)")
                }
                CampoTexto(
                    valor = cantidad,
                    alCambiar = { cantidad = it.filter(Char::isDigit).take(4) },
                    etiqueta = "Cantidad",
                    teclado = KeyboardType.Number,
                )
                CampoTexto(valor = motivo, alCambiar = { motivo = it }, etiqueta = "Motivo *")
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val numero = cantidad.toIntOrNull() ?: 0
                    alConfirmar(if (sumar) numero else -numero, motivo)
                },
                enabled = (cantidad.toIntOrNull() ?: 0) > 0 && motivo.isNotBlank(),
            ) { Text("Ajustar") }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}
