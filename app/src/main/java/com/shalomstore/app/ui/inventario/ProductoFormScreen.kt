package com.shalomstore.app.ui.inventario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.TipoFoto
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Textos
import com.shalomstore.app.domain.modelo.Categoria
import com.shalomstore.app.domain.modelo.DatosProducto
import com.shalomstore.app.domain.reglas.ReglasInventario
import com.shalomstore.app.domain.repositorio.FotosRepositorio
import com.shalomstore.app.domain.repositorio.InventarioRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.BotonContorno
import com.shalomstore.app.ui.componentes.BotonDorado
import com.shalomstore.app.ui.componentes.BotonesFoto
import com.shalomstore.app.ui.componentes.CampoDinero
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.ChipFiltro
import com.shalomstore.app.ui.componentes.DialogoTexto
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.FotoCuadrada
import com.shalomstore.app.ui.componentes.IconoEnCirculo
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.SelectorOpciones
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.colorDePrenda
import com.shalomstore.app.ui.navegacion.RutaProductoForm
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FormProductoEstado(
    val cargando: Boolean = false,
    val esNuevo: Boolean = true,
    val codigo: String = "",
    val nombre: String = "",
    val categoriaId: String? = null,
    val descripcion: String = "",
    val precio: String = "",
    val costo: String = "",
    val fotoId: String? = null,
    val fotoRuta: String? = null,
    val talles: List<String> = listOf(ReglasInventario.UNICO),
    val colores: List<String> = emptyList(),
    val nuevoTalle: String = "",
    val nuevoColor: String = "",
    val guardando: Boolean = false,
    val procesandoFoto: Boolean = false,
)

private fun List<String>.alternar(valor: String): List<String> =
    if (any { Textos.normalizar(it) == Textos.normalizar(valor) }) {
        filterNot { Textos.normalizar(it) == Textos.normalizar(valor) }
    } else {
        this + valor
    }

private fun List<String>.contiene(valor: String): Boolean = any { Textos.normalizar(it) == Textos.normalizar(valor) }

@HiltViewModel
class ProductoFormViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val inventario: InventarioRepositorio,
    private val fotos: FotosRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    private val productoId: String? = estadoGuardado.toRoute<RutaProductoForm>().productoId
    val puedeVerCostos: Boolean = sesion.actual().puede(Permiso.VER_COSTOS_Y_GANANCIAS)
    val puedeEditarPrecio: Boolean = productoId == null || sesion.actual().puede(Permiso.EDITAR_PRECIOS)

    private val _estado = MutableStateFlow(FormProductoEstado(esNuevo = productoId == null, cargando = productoId != null))
    val estado: StateFlow<FormProductoEstado> = _estado.asStateFlow()

    val categorias: StateFlow<List<Categoria>> = inventario.observarCategorias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val canalGuardado = Channel<String>(Channel.BUFFERED)
    val guardado: Flow<String> = canalGuardado.receiveAsFlow()

    init {
        viewModelScope.launch {
            if (productoId == null) {
                val sugerido = inventario.sugerirCodigo()
                _estado.update { it.copy(codigo = sugerido) }
                return@launch
            }
            val producto = inventario.observarProducto(productoId).first()
            val variantes = inventario.variantes(productoId).filter { it.activo }
            val costo = inventario.observarCosto(productoId).first()
            _estado.update { actual ->
                if (producto == null) {
                    actual.copy(cargando = false)
                } else {
                    actual.copy(
                        cargando = false,
                        codigo = producto.codigo,
                        nombre = producto.nombre,
                        categoriaId = producto.categoriaId,
                        descripcion = producto.descripcion.orEmpty(),
                        precio = Dinero.paraEditar(producto.precioVenta),
                        costo = costo.costoReferencia?.let(Dinero::paraEditar).orEmpty(),
                        fotoId = producto.fotoId,
                        fotoRuta = producto.fotoRuta,
                        talles = variantes.map { it.talle }.distinct().ifEmpty { listOf(ReglasInventario.UNICO) },
                        colores = variantes.map { it.color }.distinct().filterNot(ReglasInventario::esUnico),
                    )
                }
            }
        }
    }

    fun cambiar(transformar: (FormProductoEstado) -> FormProductoEstado) {
        _estado.update(transformar)
    }

    fun alternarTalle(talle: String) {
        _estado.update { actual ->
            val nuevos = actual.talles.alternar(talle)
            // "Único" no se mezcla con otros talles.
            val limpios = when {
                ReglasInventario.esUnico(talle) && nuevos.contiene(talle) -> listOf(ReglasInventario.UNICO)
                nuevos.size > 1 -> nuevos.filterNot(ReglasInventario::esUnico)
                else -> nuevos
            }
            actual.copy(talles = limpios)
        }
    }

    fun agregarTalle() {
        val texto = _estado.value.nuevoTalle.trim()
        if (texto.isEmpty()) return
        if (!_estado.value.talles.contiene(texto)) alternarTalle(texto)
        _estado.update { it.copy(nuevoTalle = "") }
    }

    fun alternarColor(color: String) {
        _estado.update { it.copy(colores = it.colores.alternar(color)) }
    }

    fun agregarColores() {
        val nuevos = _estado.value.nuevoColor.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        _estado.update { actual ->
            actual.copy(
                colores = nuevos.fold(actual.colores) { lista, color -> if (lista.contiene(color)) lista else lista + color },
                nuevoColor = "",
            )
        }
    }

    fun crearCategoria(nombre: String) {
        ejecutar {
            val categoria = inventario.crearCategoria(nombre)
            _estado.update { it.copy(categoriaId = categoria.id) }
        }
    }

    fun nuevoDestinoCamara(): String = fotos.nuevoDestinoCamara()

    fun fotoElegida(uri: String) {
        _estado.update { it.copy(procesandoFoto = true) }
        ejecutar {
            try {
                val foto = fotos.guardarDesdeUri(uri, TipoFoto.PRODUCTO)
                _estado.update { it.copy(fotoId = foto.id, fotoRuta = foto.ruta) }
            } finally {
                _estado.update { it.copy(procesandoFoto = false) }
            }
        }
    }

    fun guardar() {
        val actual = _estado.value
        if (actual.guardando) return
        val precio = Dinero.parsear(actual.precio) ?: run {
            avisar("Escribí el precio de venta (por ejemplo 12.500).")
            return
        }
        val costo = if (actual.costo.isBlank() || !puedeVerCostos) {
            null
        } else {
            Dinero.parsear(actual.costo) ?: run {
                avisar("Revisá el costo.")
                return
            }
        }
        val datos = DatosProducto(
            codigo = actual.codigo,
            nombre = actual.nombre,
            categoriaId = actual.categoriaId,
            descripcion = actual.descripcion,
            precioVenta = precio,
            costo = costo,
            fotoId = actual.fotoId,
            talles = actual.talles,
            colores = actual.colores,
        )
        _estado.update { it.copy(guardando = true) }
        ejecutar {
            try {
                canalGuardado.send(inventario.guardarProducto(productoId, datos))
            } finally {
                _estado.update { it.copy(guardando = false) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProductoFormScreen(
    alVolver: () -> Unit,
    alGuardar: (productoId: String, esNuevo: Boolean) -> Unit,
    viewModel: ProductoFormViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val categorias by viewModel.categorias.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var nuevaCategoria by remember { mutableStateOf(false) }
    EfectoMensajes(viewModel.mensajes, snackbar)
    LaunchedEffect(viewModel) { viewModel.guardado.collect { id -> alGuardar(id, estado.esNuevo) } }

    PantallaInterna(
        titulo = if (estado.esNuevo) "Nueva prenda" else "Editar prenda",
        alVolver = alVolver,
        snackbar = snackbar,
        acciones = { TextButton(onClick = viewModel::guardar, enabled = !estado.guardando) { Text("Guardar") } },
    ) { relleno ->
        if (estado.cargando) {
            CargandoCentro(Modifier.padding(relleno))
            return@PantallaInterna
        }
        Column(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FotoCuadrada(ruta = estado.fotoRuta, texto = estado.codigo, tamano = 104.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Rotulo("Foto de la prenda", color = Paleta.OroClaro)
                        Text(
                            text = "Opcional. Con buena luz y un fondo liso se luce más en la vidriera.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Paleta.TextoSecundario,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (estado.procesandoFoto) {
                    CircularProgressIndicator(color = Paleta.Oro, trackColor = Paleta.Borde, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                } else {
                    BotonesFoto(alElegirFoto = viewModel::fotoElegida, crearDestinoCamara = viewModel::nuevoDestinoCamara)
                }
            }

            TituloSeccion("La prenda")
            TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CampoTexto(
                        valor = estado.codigo,
                        alCambiar = { texto -> viewModel.cambiar { it.copy(codigo = texto.uppercase().take(12)) } },
                        etiqueta = "Código *",
                        mayusculas = KeyboardCapitalization.Characters,
                        ayuda = "Corto, para cargar rápido en el live (ej.: R12).",
                    )
                    CampoTexto(
                        valor = estado.nombre,
                        alCambiar = { texto -> viewModel.cambiar { it.copy(nombre = texto) } },
                        etiqueta = "Nombre *",
                    )
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SelectorOpciones(
                            etiqueta = "Categoría",
                            opciones = listOf<Categoria?>(null) + categorias,
                            seleccion = categorias.firstOrNull { it.id == estado.categoriaId },
                            texto = { it?.nombre ?: "Sin categoría" },
                            alElegir = { elegida -> viewModel.cambiar { it.copy(categoriaId = elegida?.id) } },
                            modifier = Modifier.weight(1f),
                            textoVacio = "Sin categoría",
                        )
                        BotonContorno(texto = "Nueva", alTocar = { nuevaCategoria = true }, icono = IconosShalom.Agregar)
                    }
                }
            }

            TituloSeccion("Precio")
            TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CampoDinero(
                        valor = estado.precio,
                        alCambiar = { texto -> viewModel.cambiar { it.copy(precio = texto) } },
                        etiqueta = "Precio de venta *",
                        habilitado = viewModel.puedeEditarPrecio,
                        ayuda = if (viewModel.puedeEditarPrecio) null else "No tenés permiso para cambiar precios.",
                    )
                    if (viewModel.puedeVerCostos) {
                        CampoDinero(
                            valor = estado.costo,
                            alCambiar = { texto -> viewModel.cambiar { it.copy(costo = texto) } },
                            etiqueta = "Costo por unidad (privado)",
                            ayuda = "Solo lo ven quienes tienen permiso de ver costos. Sirve para calcular la ganancia.",
                        )
                    }
                }
            }

            TituloSeccion("Talles")
            TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (ReglasInventario.TALLES_SUGERIDOS + estado.talles.filterNot { ReglasInventario.TALLES_SUGERIDOS.contiene(it) })
                        .forEach { talle ->
                            ChipFiltro(
                                texto = talle,
                                elegido = estado.talles.contiene(talle),
                                alTocar = { viewModel.alternarTalle(talle) },
                            )
                        }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampoTexto(
                        valor = estado.nuevoTalle,
                        alCambiar = { texto -> viewModel.cambiar { it.copy(nuevoTalle = texto) } },
                        etiqueta = "Otro talle",
                        mayusculas = KeyboardCapitalization.Characters,
                        modifier = Modifier.weight(1f),
                    )
                    BotonContorno(texto = "Agregar", alTocar = viewModel::agregarTalle, icono = IconosShalom.Agregar)
                }
            }

            TituloSeccion("Colores")
            TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (ReglasInventario.COLORES_SUGERIDOS + estado.colores.filterNot { ReglasInventario.COLORES_SUGERIDOS.contiene(it) })
                        .forEach { color ->
                            ChipFiltro(
                                texto = color,
                                elegido = estado.colores.contiene(color),
                                alTocar = { viewModel.alternarColor(color) },
                                punto = colorDePrenda(color),
                            )
                        }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampoTexto(
                        valor = estado.nuevoColor,
                        alCambiar = { texto -> viewModel.cambiar { it.copy(nuevoColor = texto) } },
                        etiqueta = "Otro color (o varios con coma)",
                        mayusculas = KeyboardCapitalization.Words,
                        modifier = Modifier.weight(1f),
                    )
                    BotonContorno(texto = "Agregar", alTocar = viewModel::agregarColores, icono = IconosShalom.Agregar)
                }
            }
            val combinaciones = ReglasInventario.combinaciones(estado.talles, estado.colores).size
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                IconoEnCirculo(IconosShalom.Percha, tamano = 32.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (combinaciones == 1) "Se maneja como una sola variante." else "Se crean $combinaciones combinaciones de talle y color.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Paleta.TextoSecundario,
                )
            }

            TituloSeccion("Descripción")
            CampoTexto(
                valor = estado.descripcion,
                alCambiar = { texto -> viewModel.cambiar { it.copy(descripcion = texto) } },
                etiqueta = "",
                unaLinea = false,
            )
            Spacer(Modifier.height(4.dp))
            BotonDorado(
                texto = if (estado.guardando) "Guardando…" else "Guardar prenda",
                alTocar = viewModel::guardar,
                habilitado = !estado.guardando,
                icono = IconosShalom.Check,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (nuevaCategoria) {
        DialogoTexto(
            titulo = "Nueva categoría",
            etiqueta = "Nombre (ej.: Remeras, Jeans, Buzos)",
            textoConfirmar = "Crear",
            alConfirmar = { nombre ->
                nuevaCategoria = false
                viewModel.crearCategoria(nombre)
            },
            alCancelar = { nuevaCategoria = false },
        )
    }
}
