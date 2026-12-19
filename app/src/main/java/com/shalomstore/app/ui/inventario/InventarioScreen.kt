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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.domain.modelo.Categoria
import com.shalomstore.app.domain.modelo.ProductoResumen
import com.shalomstore.app.domain.repositorio.InventarioRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.CampoBusqueda
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.FotoCuadrada
import com.shalomstore.app.ui.componentes.PantallaPrincipal
import com.shalomstore.app.ui.componentes.ViewModelBase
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
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class InventarioViewModel @Inject constructor(
    repositorio: InventarioRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    val puedeCrear: Boolean = sesion.actual().puede(Permiso.GESTIONAR_INVENTARIO)

    private val textoBusqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = textoBusqueda.asStateFlow()
    private val categoriaElegida = MutableStateFlow<String?>(null)
    val categoria: StateFlow<String?> = categoriaElegida.asStateFlow()

    val categorias: StateFlow<List<Categoria>> = repositorio.observarCategorias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val productos: StateFlow<List<ProductoResumen>?> = combine(textoBusqueda.debounce(200), categoriaElegida) { texto, cat -> texto to cat }
        .flatMapLatest { (texto, cat) -> repositorio.observarProductos(texto, cat) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun buscar(texto: String) {
        textoBusqueda.value = texto
    }

    fun elegirCategoria(id: String?) {
        categoriaElegida.value = id
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventarioScreen(
    alAbrirProducto: (String) -> Unit,
    alNuevoProducto: () -> Unit,
    viewModel: InventarioViewModel = hiltViewModel(),
) {
    val busqueda by viewModel.busqueda.collectAsStateWithLifecycle()
    val categoria by viewModel.categoria.collectAsStateWithLifecycle()
    val categorias by viewModel.categorias.collectAsStateWithLifecycle()
    val productos by viewModel.productos.collectAsStateWithLifecycle()

    PantallaPrincipal(
        titulo = "Inventario",
        botonFlotante = {
            if (viewModel.puedeCrear) {
                ExtendedFloatingActionButton(
                    onClick = alNuevoProducto,
                    icon = { Icon(imageVector = Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Nueva prenda") },
                )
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
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
            )
            if (categorias.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(selected = categoria == null, onClick = { viewModel.elegirCategoria(null) }, label = { Text("Todas") })
                    }
                    items(categorias, key = { it.id }) { cat ->
                        FilterChip(
                            selected = categoria == cat.id,
                            onClick = { viewModel.elegirCategoria(cat.id) },
                            label = { Text(cat.nombre) },
                        )
                    }
                }
            }
            val lista = productos
            when {
                lista == null -> CargandoCentro()
                lista.isEmpty() && busqueda.isBlank() && categoria == null -> EstadoVacio(
                    titulo = "Todavía no hay prendas",
                    texto = "Tocá “Nueva prenda” para cargar la primera con sus talles y colores.",
                )
                lista.isEmpty() -> EstadoVacio(titulo = "Sin resultados", texto = "Probá con otro código o nombre.")
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(lista, key = { it.id }) { producto ->
                        FilaProducto(producto = producto, alTocar = { alAbrirProducto(producto.id) })
                    }
                }
            }
        }
    }
}

@Composable
fun FilaProducto(producto: ProductoResumen, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = alTocar),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FotoCuadrada(ruta = producto.fotoRuta, texto = producto.codigo, tamano = 56.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = producto.nombre,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(producto.codigo, producto.categoriaNombre, if (!producto.activo) "PAUSADA" else null)
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = when {
                        producto.stockTotal <= 0 -> "Sin stock"
                        producto.variantesSinStock > 0 -> "Stock: ${producto.stockTotal} · ${producto.variantesSinStock} talle/color sin stock"
                        else -> "Stock: ${producto.stockTotal}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (producto.stockTotal <= 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
            Text(text = Dinero.formatear(producto.precioVenta), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}
