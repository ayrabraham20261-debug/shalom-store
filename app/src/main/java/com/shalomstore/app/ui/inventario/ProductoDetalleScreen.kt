package com.shalomstore.app.ui.inventario

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.shalomstore.app.ui.componentes.BotonDorado
import com.shalomstore.app.ui.componentes.BotonRedondo
import com.shalomstore.app.ui.componentes.CampoDinero
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.DialogoConfirmar
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.FilaDato
import com.shalomstore.app.ui.componentes.FotoPrenda
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.Pildora
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.Separador
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TextoDorado
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.aparecer
import com.shalomstore.app.ui.navegacion.RutaProductoDetalle
import com.shalomstore.app.ui.tema.Degradados
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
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

    /** Elimina la prenda; si sale bien, cierra la ficha. Si no se puede, avisa el motivo. */
    fun eliminar(alTerminar: () -> Unit) {
        ejecutar {
            inventario.eliminarProducto(productoId)
            alTerminar()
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
    var confirmarEliminar by remember { mutableStateOf(false) }
    EfectoMensajes(viewModel.mensajes, snackbar)

    val datos = producto
    PantallaInterna(
        titulo = datos?.codigo ?: "Prenda",
        alVolver = alVolver,
        snackbar = snackbar,
        acciones = {
            if (viewModel.puedeGestionar) {
                BotonRedondo(icono = IconosShalom.Editar, descripcion = "Editar", alTocar = { alEditar(viewModel.productoId) })
                Spacer(Modifier.width(8.dp))
                Box {
                    BotonRedondo(icono = IconosShalom.Opciones, descripcion = "Más opciones", alTocar = { menuAbierto = true })
                    DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                        DropdownMenuItem(
                            text = { Text(if (datos?.activo == false) "Activar para la venta" else "Pausar (no se vende)") },
                            onClick = {
                                menuAbierto = false
                                viewModel.alternarActivo()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Eliminar prenda", color = Paleta.Coral) },
                            leadingIcon = { Icon(imageVector = IconosShalom.Borrar, contentDescription = null, tint = Paleta.Coral) },
                            onClick = {
                                menuAbierto = false
                                confirmarEliminar = true
                            },
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
            }
        },
    ) { relleno ->
        if (datos == null) {
            CargandoCentro(Modifier.padding(relleno))
            return@PantallaInterna
        }
        val activas = variantes.filter { it.activo }
        val stock = activas.sumOf { it.stock }
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { PortadaProducto(datos, stock, Modifier.aparecer(0)) }
            item { DatosRapidos(datos, costo, viewModel.puedeVerCostos, stock, activas.size, Modifier.aparecer(1)) }
            if (viewModel.puedeGestionar) {
                item {
                    BotonDorado(
                        texto = "Ingreso de mercadería",
                        alTocar = { mostrarIngreso = true },
                        icono = IconosShalom.Paquete,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aparecer(2),
                    )
                }
            }
            item { TituloSeccion("Stock por talle y color") }
            items(activas.chunked(2)) { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    fila.forEach { variante ->
                        TarjetaVariante(
                            variante = variante,
                            alTocar = if (viewModel.puedeGestionar) ({ varianteAjuste = variante }) else null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (fila.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (viewModel.puedeGestionar) {
                item {
                    Text(
                        text = "Tocá un talle o color para ajustar su stock.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Paleta.TextoTenue,
                    )
                }
            }
            if (viewModel.puedeVerCostos) {
                item { TarjetaCostos(datos, costo) }
            }
            datos.descripcion?.let { descripcion ->
                item {
                    TituloSeccion("Descripción")
                    Text(text = descripcion, style = MaterialTheme.typography.bodyLarge, color = Paleta.Marfil)
                }
            }
            if (movimientos.isNotEmpty()) {
                item { TituloSeccion("Movimientos") }
                items(movimientos, key = { it.id }) { movimiento -> FilaMovimiento(movimiento) }
            }
            if (viewModel.puedeGestionar) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
                        TextButton(onClick = { confirmarEliminar = true }) {
                            Icon(imageVector = IconosShalom.Borrar, contentDescription = null, tint = Paleta.Coral, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Eliminar esta prenda", color = Paleta.Coral)
                        }
                    }
                }
            }
        }
    }

    if (confirmarEliminar) {
        val stock = variantes.filter { it.activo }.sumOf { it.stock }
        DialogoConfirmar(
            titulo = "¿Eliminar ${datos?.nombre ?: "la prenda"}?",
            texto = textoEliminar(stock),
            textoConfirmar = "Eliminar",
            peligroso = true,
            alConfirmar = {
                confirmarEliminar = false
                viewModel.eliminar(alTerminar = alVolver)
            },
            alCancelar = { confirmarEliminar = false },
        )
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

/** Lo que pasa al eliminar una prenda, dicho claro antes de confirmar. */
internal fun textoEliminar(stock: Int): String = buildString {
    append("Sale del inventario, del Modo Live y de las búsquedas. Las ventas, cajas y reportes anteriores no cambian.")
    if (stock > 0) append(" Tiene $stock ${if (stock == 1) "unidad" else "unidades"} en stock: se dan de baja.")
    append(" Si solo querés que no se venda por un tiempo, usá “Pausar”.")
}

/** Foto grande de la prenda con su nombre y precio sobre un velo oscuro, como en una vidriera. */
@Composable
private fun PortadaProducto(producto: ProductoDetalle, stock: Int, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(4f / 5f)
            .clip(forma)
            .border(1.dp, Degradados.bordeTarjeta, forma),
    ) {
        FotoPrenda(ruta = producto.fotoRuta, codigo = producto.codigo, modifier = Modifier.matchParentSize(), ladoPx = 1080)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.42f)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Paleta.Negro.copy(alpha = 0.92f)))),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp),
        ) {
            Pildora(
                texto = if (stock > 0) "Stock $stock" else "Sin stock",
                color = if (stock > 0) Paleta.Champagne else Paleta.Coral,
                solida = true,
            )
            if (!producto.activo) Pildora(texto = "Pausada", color = Paleta.TextoSecundario, solida = true)
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp),
        ) {
            producto.categoriaNombre?.let { Rotulo(it, color = Paleta.OroClaro) }
            Text(
                text = producto.nombre,
                style = MaterialTheme.typography.headlineMedium,
                color = Paleta.Marfil,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            TextoDorado(texto = Dinero.formatear(producto.precioVenta), estilo = Estilos.cifraGrande.copy(fontSize = 30.sp))
        }
    }
}

@Composable
private fun DatosRapidos(
    producto: ProductoDetalle,
    costo: CostoProducto,
    verCostos: Boolean,
    stock: Int,
    variantes: Int,
    modifier: Modifier = Modifier,
) {
    val referencia = costo.costoPromedio ?: costo.costoReferencia
    val margen = referencia?.let { ReglasInventario.margen(producto.precioVenta, it) }
    TarjetaShalom(modifier = modifier.fillMaxWidth(), relleno = PaddingValues(vertical = 16.dp, horizontal = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            DatoRapido("Unidades", stock.toString(), Modifier.weight(1f))
            DatoRapido("Talles y colores", variantes.toString(), Modifier.weight(1f))
            if (verCostos) DatoRapido("Margen", margen?.let { "$it %" } ?: "—", Modifier.weight(1f))
        }
    }
}

@Composable
private fun DatoRapido(titulo: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, style = Estilos.cifra, color = Paleta.Marfil, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            text = titulo.uppercase(),
            style = Estilos.rotulo,
            color = Paleta.TextoSecundario,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

/** Un talle/color con su stock: número grande, en ámbar si queda una y en coral si no hay. */
@Composable
private fun TarjetaVariante(variante: VarianteConStock, alTocar: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colorStock = when {
        variante.stock < 0 -> Paleta.Coral
        variante.stock == 0 -> Paleta.TextoTenue
        variante.stock == 1 -> Paleta.Ambar
        else -> Paleta.Marfil
    }
    TarjetaShalom(modifier = modifier, alTocar = alTocar, forma = RoundedCornerShape(20.dp), relleno = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = variante.talle,
                    style = Estilos.cifraChica,
                    color = Paleta.Champagne,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Rotulo(variante.color)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(text = variante.stock.toString(), style = Estilos.cifra, color = colorStock)
                Rotulo(
                    when {
                        variante.stock <= 0 -> "agotado"
                        variante.stock == 1 -> "queda 1"
                        else -> "unidades"
                    },
                    color = Paleta.TextoTenue,
                )
            }
        }
    }
}

@Composable
private fun TarjetaCostos(producto: ProductoDetalle, costo: CostoProducto) {
    val referencia = costo.costoPromedio ?: costo.costoReferencia
    TituloSeccion("Costos y margen")
    TarjetaShalom(modifier = Modifier.fillMaxWidth()) {
        FilaDato("Costo promedio de compra", costo.costoPromedio?.let(Dinero::formatear) ?: "—")
        FilaDato("Último costo cargado", costo.costoReferencia?.let(Dinero::formatear) ?: "—")
        Separador(Modifier.padding(vertical = 6.dp))
        FilaDato(
            etiqueta = "Margen",
            valor = referencia?.let { ReglasInventario.margen(producto.precioVenta, it) }?.let { "$it %" } ?: "Cargá el costo",
            destacado = true,
        )
    }
}

/** Movimiento de stock como una línea de tiempo: punto verde si entra, coral si sale. */
@Composable
private fun FilaMovimiento(movimiento: MovimientoVista) {
    val entra = movimiento.cantidad > 0
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (entra) Paleta.Jade else Paleta.Coral),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${movimiento.tipo.etiqueta} · " + ReglasInventario.textoVariante(movimiento.talle, movimiento.color),
                style = MaterialTheme.typography.bodyMedium,
                color = Paleta.Marfil,
            )
            Text(
                text = listOfNotNull(Fechas.fechaHora(movimiento.fecha), movimiento.nota).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = Paleta.TextoTenue,
            )
        }
        Text(
            text = if (entra) "+${movimiento.cantidad}" else movimiento.cantidad.toString(),
            style = Estilos.cifraChica,
            color = if (entra) Paleta.Jade else Paleta.Coral,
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
