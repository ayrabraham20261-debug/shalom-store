package com.shalomstore.app.ui.inventario

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.domain.modelo.Categoria
import com.shalomstore.app.domain.modelo.EstadoStock
import com.shalomstore.app.domain.modelo.ProductoResumen
import com.shalomstore.app.domain.reglas.ReglasInventario
import com.shalomstore.app.domain.repositorio.InventarioRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.BotonFlotanteDorado
import com.shalomstore.app.ui.componentes.CampoBusqueda
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.ChipFiltro
import com.shalomstore.app.ui.componentes.DialogoConfirmar
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.EtiquetaCodigo
import com.shalomstore.app.ui.componentes.FotoPrenda
import com.shalomstore.app.ui.componentes.PantallaPrincipal
import com.shalomstore.app.ui.componentes.PildoraStock
import com.shalomstore.app.ui.componentes.PuntosDeColor
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.TextoDorado
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.aparecer
import com.shalomstore.app.ui.componentes.escalaAlPresionar
import com.shalomstore.app.ui.componentes.textoTalles
import com.shalomstore.app.ui.tema.Degradados
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class InventarioViewModel @Inject constructor(
    private val repositorio: InventarioRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    val puedeCrear: Boolean = sesion.actual().puede(Permiso.GESTIONAR_INVENTARIO)

    private val textoBusqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = textoBusqueda.asStateFlow()
    private val categoriaElegida = MutableStateFlow<String?>(null)
    val categoria: StateFlow<String?> = categoriaElegida.asStateFlow()

    /** Filtro "Poco stock": agotadas, con pocas unidades o con algún talle o color agotado. */
    private val soloPocoStock = MutableStateFlow(false)
    val pocoStock: StateFlow<Boolean> = soloPocoStock.asStateFlow()

    val categorias: StateFlow<List<Categoria>> = repositorio.observarCategorias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val productos: StateFlow<List<ProductoResumen>?> = combine(textoBusqueda.debounce(200), categoriaElegida, soloPocoStock) { texto, cat, poco ->
        Triple(texto, cat, poco)
    }
        .flatMapLatest { (texto, cat, poco) ->
            repositorio.observarProductos(texto, cat).map { lista ->
                if (poco) lista.filter { ReglasInventario.tienePocoStock(estadoDe(it)) } else lista
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun buscar(texto: String) {
        textoBusqueda.value = texto
    }

    fun elegirCategoria(id: String?) {
        soloPocoStock.value = false
        categoriaElegida.value = id
    }

    fun elegirPocoStock() {
        categoriaElegida.value = null
        soloPocoStock.value = true
    }

    fun eliminar(producto: ProductoResumen) {
        ejecutar {
            repositorio.eliminarProducto(producto.id)
            avisar("Se eliminó ${producto.nombre}")
        }
    }
}

/** El estado del stock de una prenda de la vidriera. */
internal fun estadoDe(producto: ProductoResumen): EstadoStock =
    ReglasInventario.estadoStock(producto.stockTotal, producto.variantesSinStock, producto.activo)

@Composable
fun InventarioScreen(
    alAbrirProducto: (String) -> Unit,
    alNuevoProducto: () -> Unit,
    viewModel: InventarioViewModel = hiltViewModel(),
) {
    val busqueda by viewModel.busqueda.collectAsStateWithLifecycle()
    val categoria by viewModel.categoria.collectAsStateWithLifecycle()
    val pocoStock by viewModel.pocoStock.collectAsStateWithLifecycle()
    val categorias by viewModel.categorias.collectAsStateWithLifecycle()
    val productos by viewModel.productos.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var aEliminar by remember { mutableStateOf<ProductoResumen?>(null) }
    EfectoMensajes(viewModel.mensajes, snackbar)

    PantallaPrincipal(
        titulo = "Inventario",
        snackbar = snackbar,
        botonFlotante = {
            if (viewModel.puedeCrear) {
                BotonFlotanteDorado(texto = "Nueva prenda", icono = IconosShalom.Agregar, alTocar = alNuevoProducto)
            }
        },
    ) { relleno ->
        Column(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
        ) {
            CampoBusqueda(
                valor = busqueda,
                alCambiar = viewModel::buscar,
                etiqueta = "Buscar por código o nombre",
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    ChipFiltro(texto = "Todas", elegido = categoria == null && !pocoStock, alTocar = { viewModel.elegirCategoria(null) })
                }
                item {
                    ChipFiltro(texto = "Poco stock", elegido = pocoStock, alTocar = viewModel::elegirPocoStock, icono = IconosShalom.Alerta)
                }
                items(categorias, key = { it.id }) { cat ->
                    ChipFiltro(texto = cat.nombre, elegido = categoria == cat.id, alTocar = { viewModel.elegirCategoria(cat.id) })
                }
            }
            val lista = productos
            when {
                lista == null -> CargandoCentro()
                lista.isEmpty() && pocoStock -> EstadoVacio(
                    titulo = "Todo con stock",
                    texto = "Ninguna prenda está agotada ni por agotarse.",
                    icono = IconosShalom.Check,
                )
                lista.isEmpty() && busqueda.isBlank() && categoria == null -> EstadoVacio(
                    titulo = "Todavía no hay prendas",
                    texto = "Tocá “Nueva prenda” para cargar la primera con su foto, talles y colores.",
                    icono = IconosShalom.Percha,
                )
                lista.isEmpty() -> EstadoVacio(titulo = "Sin resultados", texto = "Probá con otro código o nombre.", icono = IconosShalom.Buscar)
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val unidades = lista.sumOf { it.stockTotal.coerceAtLeast(0) }
                        Column(modifier = Modifier.padding(start = 4.dp)) {
                            Rotulo("${if (lista.size == 1) "1 prenda" else "${lista.size} prendas"} · $unidades unidades en stock")
                            if (viewModel.puedeCrear) {
                                Text(
                                    text = "Mantené apretada una prenda para eliminarla.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Paleta.TextoTenue,
                                )
                            }
                        }
                    }
                    itemsIndexed(lista, key = { _, producto -> producto.id }) { indice, producto ->
                        TarjetaPrenda(
                            producto = producto,
                            alTocar = { alAbrirProducto(producto.id) },
                            alMantener = if (viewModel.puedeCrear) ({ aEliminar = producto }) else null,
                            modifier = Modifier.aparecer(indice),
                        )
                    }
                }
            }
        }
    }

    aEliminar?.let { producto ->
        DialogoConfirmar(
            titulo = "¿Eliminar ${producto.nombre}?",
            texto = textoEliminar(producto.stockTotal),
            textoConfirmar = "Eliminar",
            peligroso = true,
            alConfirmar = {
                aEliminar = null
                viewModel.eliminar(producto)
            },
            alCancelar = { aEliminar = null },
        )
    }
}

/**
 * Tarjeta de la vidriera: foto 4:5 con la etiqueta del código y el estado del stock arriba,
 * el precio dorado sobre un velo y, abajo, el nombre con sus talles y colores.
 * Las pausadas y agotadas se ven apenas apagadas.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TarjetaPrenda(
    producto: ProductoResumen,
    alTocar: () -> Unit,
    modifier: Modifier = Modifier,
    alMantener: (() -> Unit)? = null,
) {
    val forma = RoundedCornerShape(22.dp)
    val interaccion = remember { MutableInteractionSource() }
    val escala = escalaAlPresionar(interaccion)
    val estado = estadoDe(producto)
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .clip(forma)
            .background(Degradados.tarjeta)
            .border(1.dp, Degradados.bordeTarjeta, forma)
            .combinedClickable(
                interactionSource = interaccion,
                indication = ripple(color = Paleta.Oro),
                onLongClickLabel = if (alMantener != null) "Eliminar" else null,
                onLongClick = alMantener,
                onClick = alTocar,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 5f),
        ) {
            FotoPrenda(ruta = producto.fotoRuta, codigo = producto.codigo, modifier = Modifier.matchParentSize())
            if (estado == EstadoStock.PAUSADA || estado == EstadoStock.AGOTADA) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Paleta.Negro.copy(alpha = 0.38f)),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(72.dp)
                    .background(Degradados.veloFoto),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                EtiquetaCodigo(producto.codigo)
                PildoraStock(estado, producto.stockTotal)
            }
            TextoDorado(
                texto = Dinero.entero(producto.precioVenta),
                estilo = Estilos.cifraChica.copy(fontSize = 19.sp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 10.dp),
            )
        }
        Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp)) {
            Text(
                text = producto.nombre,
                style = MaterialTheme.typography.titleSmall,
                color = Paleta.Marfil,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = textoTalles(producto.talles).uppercase(),
                    style = Estilos.rotulo.copy(fontSize = 10.sp, letterSpacing = 1.2.sp),
                    color = Paleta.TextoSecundario,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                PuntosDeColor(producto.colores, maximo = 3, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}
