package com.shalomstore.app.ui.clientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.shalomstore.app.core.modelo.TipoFoto
import com.shalomstore.app.domain.modelo.DatosCliente
import com.shalomstore.app.domain.reglas.ReglasClientes
import com.shalomstore.app.domain.repositorio.ClientesRepositorio
import com.shalomstore.app.domain.repositorio.FotosRepositorio
import com.shalomstore.app.domain.repositorio.TiendaRepositorio
import com.shalomstore.app.ui.componentes.BotonDorado
import com.shalomstore.app.ui.componentes.BotonesFoto
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.IconoEnCirculo
import com.shalomstore.app.ui.componentes.InterruptorShalom
import com.shalomstore.app.ui.componentes.MedallaCaja
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.navegacion.RutaClienteForm
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FormClienteEstado(
    val cargando: Boolean = false,
    val esNuevo: Boolean = true,
    val numeroCaja: Int? = null,
    val nombre: String = "",
    val apodo: String = "",
    val usuarioTiktok: String = "",
    val telefono: String = "",
    val direccion: String = "",
    val localidad: String = "",
    val notas: String = "",
    val fotoId: String? = null,
    val fotoRuta: String? = null,
    val usarNumeroManual: Boolean = false,
    val numeroManual: String = "",
    val inicioAutomatico: Int = 1,
    val guardando: Boolean = false,
    val procesandoFoto: Boolean = false,
)

@HiltViewModel
class ClienteFormViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val clientes: ClientesRepositorio,
    private val fotos: FotosRepositorio,
    private val tienda: TiendaRepositorio,
) : ViewModelBase() {

    private val clienteId: String? = estadoGuardado.toRoute<RutaClienteForm>().clienteId

    private val _estado = MutableStateFlow(FormClienteEstado(esNuevo = clienteId == null, cargando = clienteId != null))
    val estado: StateFlow<FormClienteEstado> = _estado.asStateFlow()

    private val canalGuardado = Channel<String>(Channel.BUFFERED)

    /** Emite el id del cliente cuando se guardó bien. */
    val guardado: Flow<String> = canalGuardado.receiveAsFlow()

    init {
        viewModelScope.launch {
            val config = tienda.config()
            _estado.update { it.copy(inicioAutomatico = config.inicioNumeracionAutomatica) }
            if (clienteId != null) {
                val cliente = clientes.observarCliente(clienteId).first()
                _estado.update { actual ->
                    if (cliente == null) {
                        actual.copy(cargando = false)
                    } else {
                        actual.copy(
                            cargando = false,
                            numeroCaja = cliente.numeroCaja,
                            nombre = cliente.nombre,
                            apodo = cliente.apodo.orEmpty(),
                            usuarioTiktok = cliente.usuarioTiktok.orEmpty(),
                            telefono = cliente.telefono.orEmpty(),
                            direccion = cliente.direccion.orEmpty(),
                            localidad = cliente.localidad.orEmpty(),
                            notas = cliente.notas.orEmpty(),
                            fotoId = cliente.fotoId,
                            fotoRuta = cliente.fotoRuta,
                        )
                    }
                }
            }
        }
    }

    fun cambiar(transformar: (FormClienteEstado) -> FormClienteEstado) {
        _estado.update(transformar)
    }

    fun nuevoDestinoCamara(): String = fotos.nuevoDestinoCamara()

    fun fotoElegida(uri: String) {
        _estado.update { it.copy(procesandoFoto = true) }
        ejecutar {
            try {
                val foto = fotos.guardarDesdeUri(uri, TipoFoto.CLIENTE)
                _estado.update { it.copy(fotoId = foto.id, fotoRuta = foto.ruta) }
            } finally {
                _estado.update { it.copy(procesandoFoto = false) }
            }
        }
    }

    fun guardar() {
        val actual = _estado.value
        if (actual.guardando) return
        val numeroManual = if (actual.esNuevo && actual.usarNumeroManual) {
            actual.numeroManual.trim().toIntOrNull() ?: run {
                avisar("Escribí el número de caja que ya tenía.")
                return
            }
        } else {
            null
        }
        val datos = DatosCliente(
            nombre = actual.nombre,
            apodo = actual.apodo,
            usuarioTiktok = actual.usuarioTiktok,
            telefono = actual.telefono,
            direccion = actual.direccion,
            localidad = actual.localidad,
            notas = actual.notas,
            fotoId = actual.fotoId,
        )
        _estado.update { it.copy(guardando = true) }
        ejecutar {
            try {
                val id = if (clienteId == null) {
                    clientes.crear(datos, numeroManual).id
                } else {
                    clientes.actualizar(clienteId, datos)
                    clienteId
                }
                canalGuardado.send(id)
            } finally {
                _estado.update { it.copy(guardando = false) }
            }
        }
    }
}

@Composable
fun ClienteFormScreen(
    alVolver: () -> Unit,
    alGuardar: (clienteId: String, esNuevo: Boolean) -> Unit,
    viewModel: ClienteFormViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    EfectoMensajes(viewModel.mensajes, snackbar)
    LaunchedEffect(viewModel) {
        viewModel.guardado.collect { id -> alGuardar(id, estado.esNuevo) }
    }

    PantallaInterna(
        titulo = if (estado.esNuevo) "Nuevo cliente" else "Editar cliente",
        alVolver = alVolver,
        snackbar = snackbar,
        acciones = {
            TextButton(onClick = viewModel::guardar, enabled = !estado.guardando) { Text("Guardar") }
        },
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
                    FotoRedonda(ruta = estado.fotoRuta, nombre = estado.nombre.ifBlank { "?" }, tamano = 96.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Rotulo("Foto del cliente", color = Paleta.OroClaro)
                        Text(
                            text = "Opcional. Ayuda a reconocerlo rápido en el live y en las entregas.",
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

            val numeroCaja = estado.numeroCaja
            if (!estado.esNuevo && numeroCaja != null) {
                TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MedallaCaja(numero = numeroCaja)
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Rotulo("Número permanente", color = Paleta.OroClaro)
                            Text(
                                text = "No cambia nunca, ni aunque el cliente se dé de baja.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Paleta.TextoSecundario,
                            )
                        }
                    }
                }
            } else {
                TarjetaNumeroCaja(estado = estado, alCambiar = viewModel::cambiar)
            }

            TituloSeccion("Quién es")
            TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CampoTexto(
                        valor = estado.nombre,
                        alCambiar = { texto -> viewModel.cambiar { it.copy(nombre = texto) } },
                        etiqueta = "Nombre *",
                        mayusculas = KeyboardCapitalization.Words,
                    )
                    CampoTexto(
                        valor = estado.apodo,
                        alCambiar = { texto -> viewModel.cambiar { it.copy(apodo = texto) } },
                        etiqueta = "Apodo",
                        mayusculas = KeyboardCapitalization.Words,
                        ayuda = "Como la llaman en el live (opcional).",
                    )
                    CampoTexto(
                        valor = estado.usuarioTiktok,
                        alCambiar = { texto -> viewModel.cambiar { it.copy(usuarioTiktok = texto.removePrefix("@").trim()) } },
                        etiqueta = "Usuario de TikTok",
                        prefijo = "@",
                        mayusculas = KeyboardCapitalization.None,
                        error = ReglasClientes.problemaTiktok(estado.usuarioTiktok),
                    )
                }
            }

            TituloSeccion("Contacto y envíos")
            TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CampoTexto(
                        valor = estado.telefono,
                        alCambiar = { texto -> viewModel.cambiar { it.copy(telefono = texto) } },
                        etiqueta = "Teléfono / WhatsApp",
                        teclado = KeyboardType.Phone,
                        ayuda = "Con código de área, sin 0 ni 15. Ej.: 11 2345 6789",
                    )
                    CampoTexto(
                        valor = estado.direccion,
                        alCambiar = { texto -> viewModel.cambiar { it.copy(direccion = texto) } },
                        etiqueta = "Dirección (para envíos)",
                    )
                    CampoTexto(
                        valor = estado.localidad,
                        alCambiar = { texto -> viewModel.cambiar { it.copy(localidad = texto) } },
                        etiqueta = "Localidad",
                        mayusculas = KeyboardCapitalization.Words,
                    )
                }
            }

            TituloSeccion("Notas")
            TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
                CampoTexto(
                    valor = estado.notas,
                    alCambiar = { texto -> viewModel.cambiar { it.copy(notas = texto) } },
                    etiqueta = "Notas",
                    unaLinea = false,
                    ayuda = "Talles que usa, horarios para entregar, lo que sirva recordar.",
                )
            }

            Spacer(Modifier.height(4.dp))
            BotonDorado(
                texto = if (estado.guardando) "Guardando…" else "Guardar cliente",
                alTocar = viewModel::guardar,
                habilitado = !estado.guardando,
                icono = IconosShalom.Check,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TarjetaNumeroCaja(estado: FormClienteEstado, alCambiar: ((FormClienteEstado) -> FormClienteEstado) -> Unit) {
    TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoEnCirculo(IconosShalom.Caja, tamano = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Rotulo("Número de caja", color = Paleta.OroClaro)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (estado.usarNumeroManual) {
                            "Ya tenía número antes de la app: escribilo abajo."
                        } else {
                            "Se asigna solo al guardar y no cambia nunca."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Paleta.TextoSecundario,
                    )
                }
                InterruptorShalom(
                    activado = estado.usarNumeroManual,
                    alCambiar = { marcado -> alCambiar { it.copy(usarNumeroManual = marcado) } },
                )
            }
            if (estado.usarNumeroManual) {
                val ayuda = if (estado.inicioAutomatico > 1) {
                    "Del 1 al ${estado.inicioAutomatico - 1}"
                } else {
                    "Primero configurá en Ajustes desde qué número sigue la numeración automática."
                }
                CampoTexto(
                    valor = estado.numeroManual,
                    alCambiar = { texto -> alCambiar { it.copy(numeroManual = texto.filter { c -> c.isDigit() }.take(7)) } },
                    etiqueta = "Número que ya tenía",
                    teclado = KeyboardType.Number,
                    ayuda = ayuda,
                )
            }
        }
    }
}
