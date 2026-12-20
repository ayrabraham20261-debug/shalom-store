package com.shalomstore.app.ui.inventario

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.shalomstore.app.core.util.Textos
import com.shalomstore.app.domain.modelo.CostoProducto
import com.shalomstore.app.domain.modelo.EstadoStock
import com.shalomstore.app.domain.modelo.LineaIngreso
import com.shalomstore.app.domain.modelo.MovimientoVista
import com.shalomstore.app.domain.modelo.ProductoDetalle
import com.shalomstore.app.domain.modelo.VarianteConStock
import com.shalomstore.app.domain.reglas.ReglasInventario
import com.shalomstore.app.domain.repositorio.InventarioRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.BotonDorado
import com.shalomstore.app.ui.componentes.BotonPeligro
import com.shalomstore.app.ui.componentes.BotonRedondo
import com.shalomstore.app.ui.componentes.CampoDinero
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.ChipFiltro
import com.shalomstore.app.ui.componentes.ContadorShalom
import com.shalomstore.app.ui.componentes.DialogoConfirmar
import com.shalomstore.app.ui.componentes.DialogoShalom
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.EtiquetaCodigo
import com.shalomstore.app.ui.componentes.FilaDato
import com.shalomstore.app.ui.componentes.FotoPrenda
import com.shalomstore.app.ui.componentes.MenuShalom
import com.shalomstore.app.ui.componentes.OpcionMenu
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.PildoraStock
import com.shalomstore.app.ui.componentes.PuntoDeColor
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
                    MenuShalom(abierto = menuAbierto, alCerrar = { menuAbierto = false }) {
                        OpcionMenu(
                            texto = if (datos?.activo == false) "Activar para la venta" else "Pausar (no se vende)",
                            icono = if (datos?.activo == false) IconosShalom.Check else IconosShalom.Candado,
                            alTocar = {
                                menuAbierto = false
                                viewModel.alternarActivo()
                            },
                        )
                        OpcionMenu(
                            texto = "Eliminar prenda",
                            icono = IconosShalom.Borrar,
                            peligrosa = true,
                            alTocar = {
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
            item {
                val estado = ReglasInventario.estadoStock(stock, activas.count { it.stock <= 0 }, datos.activo)
                PortadaProducto(datos, estado, stock, Modifier.aparecer(0))
            }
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
            item {
                MatrizStock(
                    variantes = activas,
                    alTocar = if (viewModel.puedeGestionar) ({ variante -> varianteAjuste = variante }) else null,
                )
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
                    BotonPeligro(
                        texto = "Eliminar esta prenda",
                        alTocar = { confirmarEliminar = true },
                        icono = IconosShalom.Borrar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    )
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

/** Foto grande de la prenda con la etiqueta del código, el estado del stock y su nombre y precio sobre un velo oscuro. */
@Composable
private fun PortadaProducto(producto: ProductoDetalle, estado: EstadoStock, stock: Int, modifier: Modifier = Modifier) {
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
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp),
        ) {
            EtiquetaCodigo(producto.codigo, grande = true)
            PildoraStock(estado, stock)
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

/**
 * Stock por talle y color en una grilla: una fila por color (con su punto) y una columna por talle.
 * Cada casilla dice cuántas quedan: ámbar si queda una y coral si no hay. Tocándola se ajusta.
 * Si los talles no entran a lo ancho, la grilla se desliza de costado.
 */
@Composable
private fun MatrizStock(variantes: List<VarianteConStock>, alTocar: ((VarianteConStock) -> Unit)?, modifier: Modifier = Modifier) {
    if (variantes.isEmpty()) return
    // Las variantes ya vienen ordenadas como en una tienda (talle y después color).
    val talles = variantes.map { it.talle }.distinctBy(Textos::normalizar)
    val colores = variantes.map { it.color }.distinctBy(Textos::normalizar)
    val porCombinacion = variantes.associateBy { Textos.normalizar(it.talle) to Textos.normalizar(it.color) }
    TarjetaShalom(modifier = modifier.fillMaxWidth(), relleno = PaddingValues(horizontal = 12.dp, vertical = 14.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val anchoColor = 92.dp
            val anchoMinimo = 52.dp
            val entra = maxWidth - anchoColor >= anchoMinimo * talles.size
            Column(
                modifier = if (entra) Modifier.fillMaxWidth() else Modifier.horizontalScroll(rememberScrollState()),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(anchoColor))
                    talles.forEach { talle ->
                        Text(
                            text = if (ReglasInventario.esUnico(talle)) "Stock" else talle,
                            style = Estilos.cifraChica.copy(fontSize = 15.sp, lineHeight = 20.sp),
                            color = Paleta.Champagne,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = (if (entra) Modifier.weight(1f) else Modifier.width(anchoMinimo)).padding(bottom = 6.dp),
                        )
                    }
                }
                colores.forEach { color ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(modifier = Modifier.width(anchoColor), verticalAlignment = Alignment.CenterVertically) {
                            if (!ReglasInventario.esUnico(color)) {
                                PuntoDeColor(color)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = if (ReglasInventario.esUnico(color)) "Única" else color,
                                style = MaterialTheme.typography.bodySmall,
                                color = Paleta.Marfil,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(end = 6.dp),
                            )
                        }
                        talles.forEach { talle ->
                            CeldaStock(
                                variante = porCombinacion[Textos.normalizar(talle) to Textos.normalizar(color)],
                                alTocar = alTocar,
                                modifier = if (entra) Modifier.weight(1f) else Modifier.width(anchoMinimo),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Leyenda(Paleta.Ambar, "Queda 1")
            Spacer(Modifier.width(16.dp))
            Leyenda(Paleta.Coral, "Agotado")
        }
        if (alTocar != null) {
            Text(
                text = "Tocá un número para ajustar el stock.",
                style = MaterialTheme.typography.bodySmall,
                color = Paleta.TextoTenue,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** Una casilla de la grilla: cuántas quedan de ese talle y color. Vacía si esa combinación no existe. */
@Composable
private fun CeldaStock(variante: VarianteConStock?, alTocar: ((VarianteConStock) -> Unit)?, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(12.dp)
    if (variante == null) {
        Box(modifier = modifier.padding(3.dp).height(46.dp), contentAlignment = Alignment.Center) {
            Text("·", style = Estilos.cifraChica, color = Paleta.TextoTenue)
        }
        return
    }
    val stock = variante.stock
    val color = when {
        stock <= 0 -> Paleta.Coral
        stock == 1 -> Paleta.Ambar
        else -> Paleta.Marfil
    }
    val unidades = if (stock == 1) "1 unidad" else "$stock unidades"
    val nombre = ReglasInventario.textoVariante(variante.talle, variante.color)
    Box(
        modifier = modifier
            .padding(3.dp)
            .height(46.dp)
            .clip(forma)
            .background(if (stock <= 1) color.copy(alpha = 0.10f) else Paleta.Superficie)
            .border(1.dp, if (stock <= 1) color.copy(alpha = 0.45f) else Paleta.Borde, forma)
            .then(if (alTocar != null) Modifier.clickable(onClickLabel = "Ajustar stock") { alTocar(variante) } else Modifier)
            .semantics { contentDescription = if (alTocar != null) "Ajustar $nombre: $unidades" else "$nombre: $unidades" },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = stock.toString(), style = Estilos.cifraChica.copy(fontSize = 18.sp), color = color)
    }
}

@Composable
private fun Leyenda(color: Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(6.dp))
        Text(texto, style = MaterialTheme.typography.bodySmall, color = Paleta.TextoSecundario)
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
    var cantidades by remember { mutableStateOf(mapOf<String, Int>()) }
    var costo by remember { mutableStateOf("") }
    var proveedor by remember { mutableStateOf("") }
    val total = cantidades.values.sum()
    DialogoShalom(
        titulo = "Ingreso de mercadería",
        alCerrar = alCancelar,
        textoConfirmar = "Registrar",
        alConfirmar = { alConfirmar(cantidades.filterValues { it > 0 }, costo, proveedor) },
        confirmarHabilitado = total > 0,
        icono = IconosShalom.Paquete,
    ) {
        Text("¿Cuántas entraron de cada una?")
        variantes.forEach { variante ->
            val nombre = ReglasInventario.textoVariante(variante.talle, variante.color)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (!ReglasInventario.esUnico(variante.color)) {
                    PuntoDeColor(variante.color)
                    Spacer(Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(nombre, style = MaterialTheme.typography.bodyMedium, color = Paleta.Marfil, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Hay ${variante.stock}", style = MaterialTheme.typography.bodySmall, color = Paleta.TextoTenue)
                }
                ContadorShalom(
                    valor = cantidades[variante.id] ?: 0,
                    alCambiar = { cantidad -> cantidades = cantidades + (variante.id to cantidad) },
                    descripcion = nombre,
                )
            }
        }
        Text(
            text = if (total == 1) "Entra 1 prenda" else "Entran $total prendas",
            style = MaterialTheme.typography.titleSmall,
            color = if (total > 0) Paleta.Jade else Paleta.TextoTenue,
        )
        if (pedirCosto) {
            CampoDinero(valor = costo, alCambiar = { costo = it }, etiqueta = "Costo por unidad (opcional)")
        }
        CampoTexto(valor = proveedor, alCambiar = { proveedor = it }, etiqueta = "Proveedor (opcional)")
    }
}

/** Motivos frecuentes: se tocan en vez de escribirlos. */
private val motivosAjuste = listOf("Recuento", "Falla", "Pérdida", "Apareció", "Regalo o canje")

/**
 * Ajuste de stock: se pone cuántas hay ahora (contándolas o con − y +) y la app calcula cuántas
 * se suman o se restan. El motivo es obligatorio y queda en el registro.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoAjuste(variante: VarianteConStock, alConfirmar: (cantidad: Int, motivo: String) -> Unit, alCancelar: () -> Unit) {
    var nuevo by remember { mutableIntStateOf(variante.stock.coerceAtLeast(0)) }
    var motivo by remember { mutableStateOf("") }
    val diferencia = nuevo - variante.stock
    DialogoShalom(
        titulo = "Ajustar " + ReglasInventario.textoVariante(variante.talle, variante.color),
        alCerrar = alCancelar,
        textoConfirmar = "Ajustar",
        alConfirmar = { alConfirmar(diferencia, motivo.trim()) },
        confirmarHabilitado = diferencia != 0 && motivo.isNotBlank(),
        icono = IconosShalom.Ajustes,
    ) {
        Text("¿Cuántas hay ahora? Contalas y escribí el número, o usá − y +.")
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Rotulo("Antes")
                Text(variante.stock.toString(), style = Estilos.cifra, color = Paleta.TextoSecundario)
            }
            ContadorShalom(valor = nuevo, alCambiar = { nuevo = it }, descripcion = "unidades")
        }
        Text(
            text = when {
                diferencia > 0 -> "Se suman $diferencia"
                diferencia < 0 -> "Se restan ${-diferencia}"
                else -> "Sin cambios todavía"
            },
            style = MaterialTheme.typography.titleSmall,
            color = when {
                diferencia > 0 -> Paleta.Jade
                diferencia < 0 -> Paleta.Coral
                else -> Paleta.TextoTenue
            },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            motivosAjuste.forEach { opcion ->
                ChipFiltro(texto = opcion, elegido = motivo == opcion, alTocar = { motivo = opcion })
            }
        }
        CampoTexto(valor = motivo, alCambiar = { motivo = it }, etiqueta = "Motivo *")
    }
}
