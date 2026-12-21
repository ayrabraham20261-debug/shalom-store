package com.shalomstore.app.ui.clientes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.shalomstore.app.core.modelo.EstadoEntrega
import com.shalomstore.app.core.modelo.EstadoItem
import com.shalomstore.app.core.modelo.MetodoPago
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.TipoEntrega
import com.shalomstore.app.core.modelo.TipoPago
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.modelo.ClienteDetalle
import com.shalomstore.app.domain.modelo.DatosEntrega
import com.shalomstore.app.domain.modelo.EntradaHistorial
import com.shalomstore.app.domain.modelo.EntregaVista
import com.shalomstore.app.domain.modelo.ItemCajaVista
import com.shalomstore.app.domain.modelo.PagoVista
import com.shalomstore.app.domain.modelo.ResumenCompras
import com.shalomstore.app.domain.modelo.SaldoCliente
import com.shalomstore.app.domain.reglas.ReglasClientes
import com.shalomstore.app.domain.reglas.ReglasInventario
import com.shalomstore.app.domain.reglas.ReglasVentas
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.domain.repositorio.TiendaRepositorio
import com.shalomstore.app.domain.repositorio.VentasRepositorio
import com.shalomstore.app.ui.componentes.BotonContorno
import com.shalomstore.app.ui.componentes.BotonDorado
import com.shalomstore.app.ui.componentes.BotonRedondo
import com.shalomstore.app.ui.componentes.CampoDinero
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.CasillaShalom
import com.shalomstore.app.ui.componentes.DialogoShalom
import com.shalomstore.app.ui.componentes.DialogoTexto
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.FilaCasilla
import com.shalomstore.app.ui.componentes.FilaDato
import com.shalomstore.app.ui.componentes.FilaOpcion
import com.shalomstore.app.ui.componentes.FotoCuadrada
import com.shalomstore.app.ui.componentes.IconoEnCirculo
import com.shalomstore.app.ui.componentes.Pildora
import com.shalomstore.app.ui.componentes.PuntoDeColor
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.SelectorOpciones
import com.shalomstore.app.ui.componentes.SelectorSegmentos
import com.shalomstore.app.ui.componentes.Separador
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TextoDorado
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.abrirWhatsApp
import com.shalomstore.app.ui.componentes.colorDePrenda
import com.shalomstore.app.ui.navegacion.RutaClienteDetalle
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CuentaClienteViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val ventas: VentasRepositorio,
    private val tienda: TiendaRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    private val clienteId: String = estadoGuardado.toRoute<RutaClienteDetalle>().clienteId
    private val permisos = sesion.actual()
    val puedeCobrar = permisos.puede(Permiso.REGISTRAR_PAGOS)
    val puedeAnular = permisos.puede(Permiso.ANULAR_PAGOS)
    val puedeCancelar = permisos.puede(Permiso.CANCELAR_APARTADOS)
    val puedeEntregar = permisos.puede(Permiso.GESTIONAR_ENTREGAS)

    val items: StateFlow<List<ItemCajaVista>> = ventas.observarItemsDeCliente(clienteId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val pagos: StateFlow<List<PagoVista>> = ventas.observarPagos(clienteId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val entregas: StateFlow<List<EntregaVista>> = ventas.observarEntregas(clienteId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Prendas, lives y última compra, para la ficha. */
    val resumen: StateFlow<ResumenCompras> = items.map { ReglasClientes.resumenCompras(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ResumenCompras())

    /** Compras agrupadas por live (o por día) y entregas, del más nuevo al más viejo. */
    val historial: StateFlow<List<EntradaHistorial>> = combine(items, entregas) { lista, hechas -> ReglasClientes.historial(lista, hechas) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun cancelarItem(itemId: String, motivo: String) {
        ejecutar {
            ventas.cancelarApartado(itemId, motivo)
            avisar("Apartado cancelado: la prenda volvió al stock")
        }
    }

    fun registrarPago(tipo: TipoPago, montoTexto: String, metodo: MetodoPago, referencia: String, nota: String, alTerminar: () -> Unit) {
        val monto = Dinero.parsear(montoTexto) ?: return avisar("Escribí el monto.")
        ejecutar {
            ventas.registrarPago(clienteId, tipo, monto, metodo, referencia, nota)
            avisar("${tipo.etiqueta} registrado: ${Dinero.formatear(monto)}")
            alTerminar()
        }
    }

    fun anularPago(pagoId: String, motivo: String) {
        ejecutar {
            ventas.anularPago(pagoId, motivo)
            avisar("Pago anulado")
        }
    }

    fun entregar(itemIds: List<String>, datos: DatosEntrega, alTerminar: () -> Unit) {
        ejecutar {
            ventas.crearEntrega(clienteId, itemIds, datos)
            avisar(if (datos.tipo == TipoEntrega.ENVIO) "Envío despachado" else "Entrega registrada")
            alTerminar()
        }
    }

    fun marcarEntregada(entregaId: String) {
        ejecutar {
            ventas.marcarEntregada(entregaId)
            avisar("Envío marcado como entregado")
        }
    }

    fun devolver(itemId: String, volverAlStock: Boolean, motivo: String) {
        ejecutar {
            ventas.registrarDevolucion(itemId, volverAlStock, motivo)
            avisar("Devolución registrada")
        }
    }

    /** Arma el resumen de la caja y abre WhatsApp. */
    fun enviarResumen(cliente: ClienteDetalle, saldo: SaldoCliente, abrir: (telefono: String?, texto: String) -> Unit) {
        viewModelScope.launch {
            val texto = ReglasVentas.resumenParaWhatsApp(
                tienda = tienda.config().nombre,
                nombre = cliente.nombre,
                numeroCaja = cliente.numeroCaja,
                apartadas = items.value.filter { it.estado == EstadoItem.APARTADO },
                saldo = saldo,
            )
            abrir(cliente.telefono, texto)
        }
    }
}

/** Caja, pagos e historial del cliente (dentro de su ficha). */
@Composable
fun CuentaCliente(cliente: ClienteDetalle, saldo: SaldoCliente, viewModel: CuentaClienteViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val pagos by viewModel.pagos.collectAsStateWithLifecycle()
    val historial by viewModel.historial.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var pestana by rememberSaveable { mutableStateOf(0) }
    var seleccion by remember { mutableStateOf(setOf<String>()) }
    var dialogoPago by remember { mutableStateOf(false) }
    var dialogoEntrega by remember { mutableStateOf(false) }
    var itemACancelar by remember { mutableStateOf<ItemCajaVista?>(null) }
    var pagoAAnular by remember { mutableStateOf<PagoVista?>(null) }
    var itemADevolver by remember { mutableStateOf<ItemCajaVista?>(null) }

    val apartadas = items.filter { it.estado == EstadoItem.APARTADO }
    val seleccionValida = seleccion.filter { id -> apartadas.any { it.id == id } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (viewModel.puedeCobrar) {
                BotonDorado(texto = "Cobrar", alTocar = { dialogoPago = true }, icono = IconosShalom.Billetera, modifier = Modifier.weight(1f))
            }
            BotonContorno(
                texto = "WhatsApp",
                alTocar = { viewModel.enviarResumen(cliente, saldo) { telefono, texto -> abrirWhatsApp(contexto, telefono, texto) } },
                icono = IconosShalom.Mensaje,
                modifier = Modifier.weight(1f),
            )
        }

        SelectorSegmentos(
            opciones = listOf("Caja (${apartadas.sumOf { it.cantidad }})", "Pagos", "Historial"),
            elegido = pestana,
            alElegir = { pestana = it },
        )

        when (pestana) {
            0 -> PestanaCaja(
                apartadas = apartadas,
                seleccion = seleccionValida.toSet(),
                alAlternar = { id -> seleccion = if (id in seleccion) seleccion - id else seleccion + id },
                alSeleccionarTodo = { seleccion = if (seleccionValida.size == apartadas.size) emptySet() else apartadas.map { it.id }.toSet() },
                alCancelar = if (viewModel.puedeCancelar) ({ item -> itemACancelar = item }) else null,
                alEntregar = if (viewModel.puedeEntregar) ({ dialogoEntrega = true }) else null,
            )
            1 -> PestanaPagos(pagos = pagos, alAnular = if (viewModel.puedeAnular) ({ pago -> pagoAAnular = pago }) else null)
            else -> PestanaHistorial(
                historial = historial,
                alMarcarEntregada = viewModel::marcarEntregada,
                alDevolver = if (viewModel.puedeEntregar) ({ item -> itemADevolver = item }) else null,
            )
        }
    }

    if (dialogoPago) {
        DialogoPago(
            saldo = saldo.saldo,
            alConfirmar = { tipo, monto, metodo, referencia, nota ->
                viewModel.registrarPago(tipo, monto, metodo, referencia, nota) { dialogoPago = false }
            },
            alCancelar = { dialogoPago = false },
        )
    }
    if (dialogoEntrega) {
        val elegidas = apartadas.filter { it.id in seleccionValida }
        DialogoEntrega(
            prendas = elegidas.sumOf { it.cantidad },
            total = elegidas.sumOf { it.total() },
            saldoActual = saldo.saldo,
            direccionCliente = listOfNotNull(cliente.direccion, cliente.localidad).joinToString(", "),
            alConfirmar = { datos ->
                viewModel.entregar(elegidas.map { it.id }, datos) {
                    dialogoEntrega = false
                    seleccion = emptySet()
                }
            },
            alCancelar = { dialogoEntrega = false },
        )
    }
    itemACancelar?.let { item ->
        DialogoTexto(
            titulo = "Cancelar apartado",
            descripcion = "${item.descripcion}. La prenda vuelve al stock y deja de sumar en la cuenta.",
            etiqueta = "Motivo (opcional)",
            textoConfirmar = "Cancelar apartado",
            obligatorio = false,
            alConfirmar = { motivo ->
                itemACancelar = null
                viewModel.cancelarItem(item.id, motivo)
            },
            alCancelar = { itemACancelar = null },
        )
    }
    pagoAAnular?.let { pago ->
        DialogoTexto(
            titulo = "Anular pago",
            descripcion = "${Dinero.formatear(pago.monto)} del ${Fechas.fecha(pago.fecha)}. El pago no se borra: queda anulado con el motivo.",
            etiqueta = "Motivo *",
            textoConfirmar = "Anular",
            alConfirmar = { motivo ->
                pagoAAnular = null
                viewModel.anularPago(pago.id, motivo)
            },
            alCancelar = { pagoAAnular = null },
        )
    }
    itemADevolver?.let { item ->
        DialogoDevolucion(
            item = item,
            alConfirmar = { volverAlStock, motivo ->
                itemADevolver = null
                viewModel.devolver(item.id, volverAlStock, motivo)
            },
            alCancelar = { itemADevolver = null },
        )
    }
}

@Composable
private fun PestanaCaja(
    apartadas: List<ItemCajaVista>,
    seleccion: Set<String>,
    alAlternar: (String) -> Unit,
    alSeleccionarTodo: () -> Unit,
    alCancelar: ((ItemCajaVista) -> Unit)?,
    alEntregar: (() -> Unit)?,
) {
    if (apartadas.isEmpty()) {
        EstadoVacio(titulo = "La caja está vacía", texto = "Las prendas que se aparten en el Modo Live aparecen acá.", icono = IconosShalom.Caja)
        return
    }
    TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(vertical = 8.dp, horizontal = 6.dp)) {
        if (alEntregar != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = alSeleccionarTodo)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CasillaShalom(marcada = seleccion.size == apartadas.size, alCambiar = { alSeleccionarTodo() })
                Rotulo("Seleccionar todas", color = Paleta.OroClaro)
            }
            Separador(Modifier.padding(horizontal = 10.dp))
        }
        apartadas.forEachIndexed { indice, item ->
            if (indice > 0) Separador(Modifier.padding(horizontal = 10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (alEntregar != null) {
                    CasillaShalom(marcada = item.id in seleccion, alCambiar = { alAlternar(item.id) })
                } else {
                    Spacer(Modifier.width(12.dp))
                }
                FotoCuadrada(ruta = item.fotoRuta, texto = "", tamano = 44.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    PrendaDeLaCaja(item)
                    Text(
                        text = listOfNotNull(Fechas.fecha(item.fechaApartado), item.transmisionTitulo).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Paleta.TextoTenue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(Dinero.limpio(item.total()), style = Estilos.cifraChica.copy(fontSize = 15.sp, lineHeight = 19.sp), color = Paleta.Champagne)
                    if (alCancelar != null) {
                        BotonRedondo(icono = IconosShalom.Cerrar, descripcion = "Cancelar apartado", alTocar = { alCancelar(item) }, tamano = 30.dp)
                    }
                }
                Spacer(Modifier.width(8.dp))
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
        Rotulo("Total en la caja", modifier = Modifier.weight(1f))
        TextoDorado(texto = Dinero.formatear(apartadas.sumOf { it.total() }), estilo = Estilos.cifra)
    }
    if (alEntregar != null) {
        BotonDorado(
            texto = if (seleccion.isEmpty()) "Elegí las prendas a entregar" else "Entregar o enviar ${seleccion.size}",
            alTocar = alEntregar,
            icono = IconosShalom.Paquete,
            habilitado = seleccion.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Pagos como una línea de tiempo: verde si entra plata, coral si se devolvió, tachado si se anuló. */
@Composable
private fun PestanaPagos(pagos: List<PagoVista>, alAnular: ((PagoVista) -> Unit)?) {
    if (pagos.isEmpty()) {
        EstadoVacio(titulo = "Sin pagos", texto = "Los pagos y señas que registres aparecen acá.", icono = IconosShalom.Monedas)
        return
    }
    TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(vertical = 8.dp, horizontal = 14.dp)) {
        pagos.forEachIndexed { indice, pago ->
            if (indice > 0) Separador()
            val reintegro = pago.tipo == TipoPago.REINTEGRO
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconoEnCirculo(
                    icono = if (reintegro) IconosShalom.Salir else IconosShalom.Monedas,
                    tamano = 38.dp,
                    color = when {
                        pago.anulado -> Paleta.TextoTenue
                        reintegro -> Paleta.Coral
                        else -> Paleta.Jade
                    },
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${pago.tipo.etiqueta} · ${pago.metodo.etiqueta}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (pago.anulado) Paleta.TextoTenue else Paleta.Marfil,
                    )
                    Text(
                        text = listOfNotNull(Fechas.fechaHora(pago.fecha), pago.referencia, pago.nota, pago.motivoAnulacion).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Paleta.TextoTenue,
                    )
                    if (pago.anulado) {
                        Spacer(Modifier.height(4.dp))
                        Pildora(texto = "Anulado", color = Paleta.Coral)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = (if (reintegro) "−" else "") + Dinero.formatear(pago.monto),
                        style = Estilos.cifraChica.copy(
                            fontSize = 15.sp,
                            textDecoration = if (pago.anulado) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = when {
                            pago.anulado -> Paleta.TextoTenue
                            reintegro -> Paleta.Coral
                            else -> Paleta.Jade
                        },
                    )
                    if (alAnular != null && !pago.anulado) {
                        Text(
                            text = "ANULAR",
                            style = Estilos.rotulo.copy(fontSize = 10.sp),
                            color = Paleta.OroClaro,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { alAnular(pago) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Historial del cliente, del más nuevo al más viejo: cada compra (por live o por día) con todas sus prendas
 * y el estado de hoy de cada una, y las entregas y envíos con su seguimiento.
 */
@Composable
private fun PestanaHistorial(
    historial: List<EntradaHistorial>,
    alMarcarEntregada: (String) -> Unit,
    alDevolver: ((ItemCajaVista) -> Unit)?,
) {
    if (historial.isEmpty()) {
        EstadoVacio(
            titulo = "Sin historial todavía",
            texto = "Acá aparecen las compras de cada live, las entregas, los envíos y las devoluciones.",
            icono = IconosShalom.Reloj,
        )
        return
    }
    historial.forEach { entrada ->
        when (entrada) {
            is EntradaHistorial.Compra -> TarjetaCompra(entrada, alDevolver)
            is EntradaHistorial.Entrega -> TarjetaEntrega(entrada.entrega, alMarcarEntregada)
        }
    }
}

/** Una compra: el live (o "Fuera del live"), la fecha, cuántas prendas siguen y cuánto suman, y cada prenda. */
@Composable
private fun TarjetaCompra(compra: EntradaHistorial.Compra, alDevolver: ((ItemCajaVista) -> Unit)?) {
    val enLive = compra.transmisionId != null
    TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoEnCirculo(if (enLive) IconosShalom.Live else IconosShalom.Etiqueta, tamano = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = compra.transmisionTitulo ?: if (enLive) "Live" else "Compra fuera del live",
                    style = MaterialTheme.typography.titleSmall,
                    color = Paleta.Marfil,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = Fechas.fecha(compra.fecha) + " · " + if (compra.prendas == 1) "1 prenda" else "${compra.prendas} prendas",
                    style = MaterialTheme.typography.bodySmall,
                    color = Paleta.TextoTenue,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(8.dp))
            TextoDorado(texto = Dinero.limpio(compra.total), estilo = Estilos.cifraChica.copy(fontSize = 16.sp, lineHeight = 20.sp))
        }
        Spacer(Modifier.height(6.dp))
        compra.items.forEach { item ->
            Separador()
            FilaDelHistorial(item, alDevolver)
        }
    }
}

@Composable
private fun FilaDelHistorial(item: ItemCajaVista, alDevolver: ((ItemCajaVista) -> Unit)?) {
    val vigente = item.vigente()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FotoCuadrada(ruta = item.fotoRuta, texto = "", tamano = 40.dp, modifier = Modifier.graphicsLayer { alpha = if (vigente) 1f else 0.45f })
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            PrendaDeLaCaja(item, apagada = !vigente)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pildora(texto = textoEstado(item.estado), color = colorEstado(item.estado))
                val nota = listOfNotNull(item.fechaCierre?.let(Fechas::fecha), item.motivo).joinToString(" · ")
                if (nota.isNotEmpty() && item.estado != EstadoItem.APARTADO) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = nota,
                        style = MaterialTheme.typography.bodySmall,
                        color = Paleta.TextoTenue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Dinero.limpio(item.total()),
                style = Estilos.cifraChica.copy(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    textDecoration = if (vigente) TextDecoration.None else TextDecoration.LineThrough,
                ),
                color = if (vigente) Paleta.Champagne else Paleta.TextoTenue,
                maxLines = 1,
            )
            if (alDevolver != null && item.estado == EstadoItem.ENTREGADO) {
                Text(
                    text = "DEVOLUCIÓN",
                    style = Estilos.rotulo.copy(fontSize = 10.sp),
                    color = Paleta.OroClaro,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { alDevolver(item) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** El estado de hoy de una prenda comprada, como se dice en la tienda. */
private fun textoEstado(estado: EstadoItem): String = when (estado) {
    EstadoItem.APARTADO -> "En la caja"
    else -> estado.etiqueta
}

private fun colorEstado(estado: EstadoItem): Color = when (estado) {
    EstadoItem.APARTADO -> Paleta.OroClaro
    EstadoItem.ENTREGADO -> Paleta.Jade
    EstadoItem.CANCELADO -> Paleta.TextoTenue
    EstadoItem.DEVUELTO -> Paleta.Coral
}

/** Cómo se titula cada entrega en el historial. */
private fun tituloEntrega(tipo: TipoEntrega): String = when (tipo) {
    TipoEntrega.RETIRO -> "Retiro"
    TipoEntrega.ENVIO -> "Envío"
    TipoEntrega.PUNTO_DE_ENCUENTRO -> "Punto de encuentro"
}

/** Una entrega en mano, un envío o un punto de encuentro, con su seguimiento. */
@Composable
private fun TarjetaEntrega(entrega: EntregaVista, alMarcarEntregada: (String) -> Unit) {
    TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoEnCirculo(IconosShalom.Paquete, tamano = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tituloEntrega(entrega.tipo), style = MaterialTheme.typography.titleSmall, color = Paleta.Marfil)
                Text(
                    text = Fechas.fecha(entrega.fecha) + " · " + if (entrega.prendas == 1) "1 prenda" else "${entrega.prendas} prendas",
                    style = MaterialTheme.typography.bodySmall,
                    color = Paleta.TextoTenue,
                )
            }
            Pildora(
                texto = entrega.estado.etiqueta,
                color = if (entrega.estado == EstadoEntrega.DESPACHADA) Paleta.Ambar else Paleta.Jade,
            )
        }
        Spacer(Modifier.height(10.dp))
        FilaDato("Prendas", Dinero.formatear(entrega.totalPrendas))
        if (entrega.costoEnvio > 0) FilaDato("Envío", Dinero.formatear(entrega.costoEnvio))
        val seguimiento = listOfNotNull(entrega.empresa, entrega.codigoSeguimiento, entrega.direccion).joinToString(" · ")
        if (seguimiento.isNotEmpty()) {
            Text(seguimiento, style = MaterialTheme.typography.bodySmall, color = Paleta.TextoSecundario)
        }
        entrega.nota?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Paleta.TextoSecundario) }
        if (entrega.estado == EstadoEntrega.DESPACHADA) {
            Spacer(Modifier.height(10.dp))
            BotonContorno(texto = "Marcar como recibido", alTocar = { alMarcarEntregada(entrega.id) }, icono = IconosShalom.Check)
        }
    }
}

/**
 * La prenda en dos renglones: el nombre (con la cantidad si es más de una) y, abajo, talle y color
 * con el punto del color real. [apagada]: cancelada o devuelta.
 */
@Composable
private fun PrendaDeLaCaja(item: ItemCajaVista, apagada: Boolean = false) {
    val (nombre, detalle) = ReglasInventario.partesDescripcion(item.descripcion)
    Text(
        text = (if (item.cantidad > 1) "${item.cantidad} × " else "") + nombre,
        style = MaterialTheme.typography.bodyMedium,
        color = if (apagada) Paleta.TextoSecundario else Paleta.Marfil,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    if (detalle != null) {
        val color = detalle.substringAfterLast(" · ").takeIf { colorDePrenda(it) != null }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (color != null) {
                PuntoDeColor(color, tamano = 9.dp)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = detalle,
                style = MaterialTheme.typography.bodySmall,
                color = Paleta.TextoSecundario,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DialogoPago(
    saldo: Long,
    alConfirmar: (tipo: TipoPago, monto: String, metodo: MetodoPago, referencia: String, nota: String) -> Unit,
    alCancelar: () -> Unit,
) {
    var tipo by remember { mutableStateOf(TipoPago.PAGO) }
    var monto by remember { mutableStateOf("") }
    var metodo by remember { mutableStateOf(MetodoPago.TRANSFERENCIA) }
    var referencia by remember { mutableStateOf("") }
    var nota by remember { mutableStateOf("") }
    DialogoShalom(
        titulo = if (tipo == TipoPago.PAGO) "Registrar pago" else "Registrar reintegro",
        alCerrar = alCancelar,
        textoConfirmar = "Guardar",
        alConfirmar = { alConfirmar(tipo, monto, metodo, referencia, nota) },
        confirmarHabilitado = monto.isNotBlank(),
        icono = IconosShalom.Billetera,
    ) {
        if (saldo > 0) {
            Text("Debe ${Dinero.formatear(saldo)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilaOpcion(texto = "Pago / seña", elegida = tipo == TipoPago.PAGO, alElegir = { tipo = TipoPago.PAGO }, modifier = Modifier.weight(1f))
            FilaOpcion(
                texto = "Le devolví plata",
                elegida = tipo == TipoPago.REINTEGRO,
                alElegir = { tipo = TipoPago.REINTEGRO },
                modifier = Modifier.weight(1f),
            )
        }
        CampoDinero(valor = monto, alCambiar = { monto = it }, etiqueta = "Monto *")
        if (saldo > 0 && tipo == TipoPago.PAGO) {
            TextButton(onClick = { monto = Dinero.paraEditar(saldo) }) { Text("Paga todo: ${Dinero.formatear(saldo)}") }
        }
        SelectorOpciones(
            etiqueta = "Medio de pago",
            opciones = MetodoPago.entries.toList(),
            seleccion = metodo,
            texto = { it.etiqueta },
            alElegir = { metodo = it },
        )
        CampoTexto(valor = referencia, alCambiar = { referencia = it }, etiqueta = "N° de operación (opcional)")
        CampoTexto(valor = nota, alCambiar = { nota = it }, etiqueta = "Nota (opcional)")
    }
}

@Composable
private fun DialogoEntrega(
    prendas: Int,
    total: Long,
    saldoActual: Long,
    direccionCliente: String,
    alConfirmar: (DatosEntrega) -> Unit,
    alCancelar: () -> Unit,
) {
    var tipo by remember { mutableStateOf(TipoEntrega.RETIRO) }
    var costoEnvio by remember { mutableStateOf("") }
    var empresa by remember { mutableStateOf("") }
    var seguimiento by remember { mutableStateOf("") }
    var direccion by remember { mutableStateOf(direccionCliente) }
    var nota by remember { mutableStateOf("") }
    DialogoShalom(
        titulo = "Entregar $prendas prendas",
        alCerrar = alCancelar,
        textoConfirmar = "Confirmar",
        alConfirmar = {
            alConfirmar(
                DatosEntrega(
                    tipo = tipo,
                    costoEnvio = if (tipo == TipoEntrega.ENVIO) Dinero.parsear(costoEnvio) ?: 0 else 0,
                    empresa = empresa,
                    codigoSeguimiento = seguimiento,
                    direccion = if (tipo == TipoEntrega.ENVIO) direccion else "",
                    nota = nota,
                ),
            )
        },
        icono = IconosShalom.Paquete,
    ) {
        Text("Total de las prendas: ${Dinero.formatear(total)}")
        if (saldoActual > 0) {
            Text(
                text = "Atención: el cliente todavía debe ${Dinero.formatear(saldoActual)}.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        TipoEntrega.entries.forEach { opcion ->
            FilaOpcion(texto = opcion.etiqueta, elegida = tipo == opcion, alElegir = { tipo = opcion })
        }
        if (tipo == TipoEntrega.ENVIO) {
            CampoDinero(valor = costoEnvio, alCambiar = { costoEnvio = it }, etiqueta = "Costo del envío que paga el cliente")
            CampoTexto(valor = empresa, alCambiar = { empresa = it }, etiqueta = "Correo / empresa (opcional)")
            CampoTexto(valor = seguimiento, alCambiar = { seguimiento = it }, etiqueta = "Código de seguimiento (opcional)")
            CampoTexto(valor = direccion, alCambiar = { direccion = it }, etiqueta = "Dirección *")
        }
        CampoTexto(valor = nota, alCambiar = { nota = it }, etiqueta = "Nota (opcional)")
    }
}

@Composable
private fun DialogoDevolucion(item: ItemCajaVista, alConfirmar: (volverAlStock: Boolean, motivo: String) -> Unit, alCancelar: () -> Unit) {
    var volverAlStock by remember { mutableStateOf(true) }
    var motivo by remember { mutableStateOf("") }
    DialogoShalom(
        titulo = "Registrar devolución",
        alCerrar = alCancelar,
        textoConfirmar = "Registrar",
        alConfirmar = { alConfirmar(volverAlStock && item.varianteId != null, motivo) },
        confirmarHabilitado = motivo.isNotBlank(),
        icono = IconosShalom.Paquete,
    ) {
        Text("${item.descripcion} · ${Dinero.formatear(item.total())}", color = Paleta.Marfil)
        Text(
            "La prenda deja de sumar en la cuenta. Si le devolviste plata, registralo después como reintegro.",
            style = MaterialTheme.typography.bodySmall,
        )
        if (item.varianteId != null) {
            FilaCasilla(texto = "Vuelve al stock (está en condiciones)", marcada = volverAlStock, alCambiar = { volverAlStock = it })
        }
        CampoTexto(valor = motivo, alCambiar = { motivo = it }, etiqueta = "Motivo *")
    }
}
