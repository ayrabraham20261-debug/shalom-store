package com.shalomstore.app.ui.clientes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.shalomstore.app.domain.modelo.EntregaVista
import com.shalomstore.app.domain.modelo.ItemCajaVista
import com.shalomstore.app.domain.modelo.PagoVista
import com.shalomstore.app.domain.modelo.SaldoCliente
import com.shalomstore.app.domain.reglas.ReglasVentas
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.domain.repositorio.TiendaRepositorio
import com.shalomstore.app.domain.repositorio.VentasRepositorio
import com.shalomstore.app.ui.componentes.CampoDinero
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.DialogoTexto
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.SelectorOpciones
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.abrirWhatsApp
import com.shalomstore.app.ui.navegacion.RutaClienteDetalle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
    val entregas by viewModel.entregas.collectAsStateWithLifecycle()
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

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (viewModel.puedeCobrar) {
                Button(onClick = { dialogoPago = true }, modifier = Modifier.weight(1f)) { Text("Registrar pago") }
            }
            OutlinedButton(
                onClick = { viewModel.enviarResumen(cliente, saldo) { telefono, texto -> abrirWhatsApp(contexto, telefono, texto) } },
                modifier = Modifier.weight(1f),
            ) { Text("Resumen por WhatsApp") }
        }

        TabRow(selectedTabIndex = pestana) {
            Tab(selected = pestana == 0, onClick = { pestana = 0 }, text = { Text("Caja (${apartadas.sumOf { it.cantidad }})") })
            Tab(selected = pestana == 1, onClick = { pestana = 1 }, text = { Text("Pagos") })
            Tab(selected = pestana == 2, onClick = { pestana = 2 }, text = { Text("Historial") })
        }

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
                items = items.filter { it.estado != EstadoItem.APARTADO },
                entregas = entregas,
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
        EstadoVacio(titulo = "La caja está vacía", texto = "Las prendas que se aparten en el Modo Live aparecen acá.")
        return
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            if (alEntregar != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = alSeleccionarTodo)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = seleccion.size == apartadas.size, onCheckedChange = { alSeleccionarTodo() })
                    Text("Seleccionar todas", style = MaterialTheme.typography.labelLarge)
                }
                HorizontalDivider()
            }
            apartadas.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (alEntregar != null) {
                        Checkbox(checked = item.id in seleccion, onCheckedChange = { alAlternar(item.id) })
                    }
                    Column(modifier = Modifier.weight(1f).padding(start = if (alEntregar == null) 12.dp else 0.dp)) {
                        Text(
                            text = (if (item.cantidad > 1) "${item.cantidad} × " else "") + item.descripcion,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = listOfNotNull(Fechas.fecha(item.fechaApartado), item.transmisionTitulo).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(Dinero.formatear(item.total()), fontWeight = FontWeight.Bold)
                    if (alCancelar != null) {
                        IconButton(onClick = { alCancelar(item) }) {
                            Icon(imageVector = Icons.Filled.Close, contentDescription = "Cancelar apartado")
                        }
                    }
                }
            }
        }
    }
    Text(
        text = "Total en la caja: ${Dinero.formatear(apartadas.sumOf { it.total() })}",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
    )
    if (alEntregar != null) {
        Button(onClick = alEntregar, enabled = seleccion.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text(if (seleccion.isEmpty()) "Elegí las prendas a entregar" else "Entregar / enviar ${seleccion.size} prendas")
        }
    }
}

@Composable
private fun PestanaPagos(pagos: List<PagoVista>, alAnular: ((PagoVista) -> Unit)?) {
    if (pagos.isEmpty()) {
        EstadoVacio(titulo = "Sin pagos", texto = "Los pagos y señas que registres aparecen acá.")
        return
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            pagos.forEachIndexed { indice, pago ->
                if (indice > 0) HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${pago.tipo.etiqueta} · ${pago.metodo.etiqueta}" + if (pago.anulado) " · ANULADO" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (pago.anulado) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = listOfNotNull(Fechas.fechaHora(pago.fecha), pago.referencia, pago.nota, pago.motivoAnulacion).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = (if (pago.tipo == TipoPago.REINTEGRO) "−" else "") + Dinero.formatear(pago.monto),
                        fontWeight = FontWeight.Bold,
                        color = if (pago.anulado) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    )
                    if (alAnular != null && !pago.anulado) {
                        TextButton(onClick = { alAnular(pago) }) { Text("Anular") }
                    }
                }
            }
        }
    }
}

@Composable
private fun PestanaHistorial(
    items: List<ItemCajaVista>,
    entregas: List<EntregaVista>,
    alMarcarEntregada: (String) -> Unit,
    alDevolver: ((ItemCajaVista) -> Unit)?,
) {
    if (items.isEmpty() && entregas.isEmpty()) {
        EstadoVacio(titulo = "Sin historial todavía", texto = "Acá aparecen las entregas, envíos, cancelaciones y devoluciones.")
        return
    }
    entregas.forEach { entrega ->
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${entrega.tipo.etiqueta} · ${entrega.estado.etiqueta}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(Fechas.fecha(entrega.fecha), style = MaterialTheme.typography.bodySmall)
                }
                Text("${entrega.prendas} prendas · ${Dinero.formatear(entrega.totalPrendas)}", style = MaterialTheme.typography.bodyMedium)
                if (entrega.costoEnvio > 0) Text("Envío: ${Dinero.formatear(entrega.costoEnvio)}", style = MaterialTheme.typography.bodySmall)
                val seguimiento = listOfNotNull(entrega.empresa, entrega.codigoSeguimiento, entrega.direccion).joinToString(" · ")
                if (seguimiento.isNotEmpty()) Text(seguimiento, style = MaterialTheme.typography.bodySmall)
                entrega.nota?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                if (entrega.estado == EstadoEntrega.DESPACHADA) {
                    TextButton(onClick = { alMarcarEntregada(entrega.id) }) { Text("Marcar como recibido") }
                }
            }
        }
    }
    if (items.isNotEmpty()) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                items.forEachIndexed { indice, item ->
                    if (indice > 0) HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.descripcion, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = listOfNotNull(item.estado.etiqueta, item.fechaCierre?.let(Fechas::fecha), item.motivo).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.estado == EstadoItem.ENTREGADO) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            )
                        }
                        Text(Dinero.formatear(item.total()))
                        if (alDevolver != null && item.estado == EstadoItem.ENTREGADO) {
                            TextButton(onClick = { alDevolver(item) }) { Text("Devolución") }
                        }
                    }
                }
            }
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
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(if (tipo == TipoPago.PAGO) "Registrar pago" else "Registrar reintegro") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (saldo > 0) {
                    Text("Debe ${Dinero.formatear(saldo)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = tipo == TipoPago.PAGO, onClick = { tipo = TipoPago.PAGO })
                    Text("Pago / seña")
                    RadioButton(selected = tipo == TipoPago.REINTEGRO, onClick = { tipo = TipoPago.REINTEGRO })
                    Text("Le devolví plata")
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
        },
        confirmButton = {
            TextButton(onClick = { alConfirmar(tipo, monto, metodo, referencia, nota) }, enabled = monto.isNotBlank()) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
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
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Entregar $prendas prendas") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Total de las prendas: ${Dinero.formatear(total)}")
                if (saldoActual > 0) {
                    Text(
                        text = "Atención: el cliente todavía debe ${Dinero.formatear(saldoActual)}.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                TipoEntrega.entries.forEach { opcion ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { tipo = opcion }) {
                        RadioButton(selected = tipo == opcion, onClick = { tipo = opcion })
                        Text(opcion.etiqueta)
                    }
                }
                if (tipo == TipoEntrega.ENVIO) {
                    CampoDinero(valor = costoEnvio, alCambiar = { costoEnvio = it }, etiqueta = "Costo del envío que paga el cliente")
                    CampoTexto(valor = empresa, alCambiar = { empresa = it }, etiqueta = "Correo / empresa (opcional)")
                    CampoTexto(valor = seguimiento, alCambiar = { seguimiento = it }, etiqueta = "Código de seguimiento (opcional)")
                    CampoTexto(valor = direccion, alCambiar = { direccion = it }, etiqueta = "Dirección *")
                }
                CampoTexto(valor = nota, alCambiar = { nota = it }, etiqueta = "Nota (opcional)")
            }
        },
        confirmButton = {
            TextButton(onClick = {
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
            }) { Text("Confirmar") }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}

@Composable
private fun DialogoDevolucion(item: ItemCajaVista, alConfirmar: (volverAlStock: Boolean, motivo: String) -> Unit, alCancelar: () -> Unit) {
    var volverAlStock by remember { mutableStateOf(true) }
    var motivo by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Registrar devolución") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${item.descripcion} · ${Dinero.formatear(item.total())}")
                Text(
                    "La prenda deja de sumar en la cuenta. Si le devolviste plata, registralo después como reintegro.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (item.varianteId != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { volverAlStock = !volverAlStock }) {
                        Checkbox(checked = volverAlStock, onCheckedChange = { volverAlStock = it })
                        Text("Vuelve al stock (está en condiciones)")
                    }
                }
                CampoTexto(valor = motivo, alCambiar = { motivo = it }, etiqueta = "Motivo *")
            }
        },
        confirmButton = {
            TextButton(onClick = { alConfirmar(volverAlStock && item.varianteId != null, motivo) }, enabled = motivo.isNotBlank()) {
                Text("Registrar")
            }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}
