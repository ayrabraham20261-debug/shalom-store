package com.shalomstore.app.ui.ajustes

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.modelo.CopiaInfo
import com.shalomstore.app.domain.modelo.Planilla
import com.shalomstore.app.domain.modelo.ResumenCopia
import com.shalomstore.app.domain.repositorio.CopiasRepositorio
import com.shalomstore.app.domain.repositorio.ExportacionRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.componentes.BotonContorno
import com.shalomstore.app.ui.componentes.BotonDorado
import com.shalomstore.app.ui.componentes.DialogoShalom
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.IconoEnCirculo
import com.shalomstore.app.ui.componentes.Separador
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class CopiasViewModel @Inject constructor(
    private val copias: CopiasRepositorio,
    private val exportacion: ExportacionRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    val puedeHacerCopias: Boolean = sesion.actual().puede(Permiso.HACER_COPIAS)
    val puedeExportar: Boolean = sesion.actual().puede(Permiso.VER_REPORTES)

    val lista: StateFlow<List<CopiaInfo>> = copias.observarCopias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _trabajando = MutableStateFlow(false)
    val trabajando: StateFlow<Boolean> = _trabajando.asStateFlow()

    /** Copia elegida para restaurar, con lo que contiene. */
    private val _aRestaurar = MutableStateFlow<Pair<String, ResumenCopia>?>(null)
    val aRestaurar: StateFlow<Pair<String, ResumenCopia>?> = _aRestaurar.asStateFlow()

    private val canalReinicio = Channel<Unit>(Channel.BUFFERED)
    val reiniciar: Flow<Unit> = canalReinicio.receiveAsFlow()

    private fun trabajo(bloque: suspend () -> Unit) {
        _trabajando.value = true
        ejecutar {
            try {
                bloque()
            } finally {
                _trabajando.value = false
            }
        }
    }

    fun crearAhora() = trabajo {
        val copia = copias.crearCopia(automatica = false)
        avisar("Copia creada: ${copia.nombre}")
    }

    fun guardarEn(copia: CopiaInfo, uri: String) = trabajo {
        copias.exportarA(copia, uri)
        avisar("Copia guardada")
    }

    fun uriParaCompartir(copia: CopiaInfo): String = copias.uriParaCompartir(copia)

    fun revisar(uri: String) = trabajo {
        _aRestaurar.value = uri to copias.leerResumen(uri)
    }

    fun descartarRestauracion() {
        _aRestaurar.value = null
    }

    fun confirmarRestauracion() {
        val (uri, _) = _aRestaurar.value ?: return
        _aRestaurar.value = null
        trabajo {
            copias.restaurar(uri)
            canalReinicio.send(Unit)
        }
    }

    fun exportar(planilla: Planilla, uri: String) = trabajo {
        exportacion.exportar(planilla, uri)
        avisar("Planilla exportada: ${planilla.titulo}")
    }
}

/** Reinicia la app (se usa después de restaurar una copia). */
fun reiniciarApp(contexto: Context) {
    val intent = contexto.packageManager.getLaunchIntentForPackage(contexto.packageName)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    if (intent != null) contexto.startActivity(intent)
    Runtime.getRuntime().exit(0)
}

private fun compartirArchivo(contexto: Context, uri: String, tipo: String) {
    val intent = Intent(Intent.ACTION_SEND)
        .setType(tipo)
        .putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    contexto.startActivity(Intent.createChooser(intent, "Compartir copia"))
}

private fun tamano(bytes: Long): String = when {
    bytes >= 1_048_576 -> "%.1f MB".format(bytes / 1_048_576.0)
    else -> "${(bytes / 1024).coerceAtLeast(1)} KB"
}

/** Sección de Ajustes: copias de seguridad, restauración y planillas. */
@Composable
fun SeccionCopias(snackbar: SnackbarHostState, viewModel: CopiasViewModel = hiltViewModel()) {
    val lista by viewModel.lista.collectAsStateWithLifecycle()
    val trabajando by viewModel.trabajando.collectAsStateWithLifecycle()
    val aRestaurar by viewModel.aRestaurar.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var copiaParaGuardar by remember { mutableStateOf<CopiaInfo?>(null) }
    var planillaPendiente by remember { mutableStateOf<Planilla?>(null) }
    var reiniciando by remember { mutableStateOf(false) }
    EfectoMensajes(viewModel.mensajes, snackbar)
    LaunchedEffect(viewModel) { viewModel.reiniciar.collect { reiniciando = true } }

    val guardar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val copia = copiaParaGuardar
        if (uri != null && copia != null) viewModel.guardarEn(copia, uri.toString())
        copiaParaGuardar = null
    }
    val abrir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.revisar(uri.toString())
    }
    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val planilla = planillaPendiente
        if (uri != null && planilla != null) viewModel.exportar(planilla, uri.toString())
        planillaPendiente = null
    }

    if (viewModel.puedeHacerCopias) {
        TituloSeccion("Copias de seguridad")
        TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconoEnCirculo(IconosShalom.Nube, tamano = 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "La app hace una copia automática por día (guarda las últimas 7). Para tenerla fuera del celular, " +
                            "tocá “Guardar en…” y elegí Google Drive, o compartila por WhatsApp o mail.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Paleta.TextoSecundario,
                    )
                }
                if (trabajando) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Paleta.Oro, trackColor = Paleta.SuperficieMasAlta)
                }
                BotonDorado(
                    texto = "Hacer una copia ahora",
                    alTocar = viewModel::crearAhora,
                    habilitado = !trabajando,
                    icono = IconosShalom.Nube,
                    modifier = Modifier.fillMaxWidth(),
                )
                BotonContorno(
                    texto = "Restaurar una copia",
                    alTocar = { abrir.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                    habilitado = !trabajando,
                    icono = IconosShalom.Reloj,
                    modifier = Modifier.fillMaxWidth(),
                )
                lista.take(10).forEach { copia ->
                    Separador()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(Fechas.fechaHora(copia.fecha), style = MaterialTheme.typography.bodyMedium, color = Paleta.Marfil)
                            Text(
                                "${copia.tipo.etiqueta} · ${tamano(copia.bytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Paleta.TextoTenue,
                            )
                        }
                        TextButton(onClick = {
                            copiaParaGuardar = copia
                            guardar.launch(copia.nombre)
                        }) { Text("Guardar en…") }
                        TextButton(onClick = { compartirArchivo(contexto, viewModel.uriParaCompartir(copia), "application/zip") }) {
                            Text("Compartir")
                        }
                    }
                }
            }
        }
    }

    if (viewModel.puedeExportar) {
        TituloSeccion("Planillas para Excel / Google Sheets")
        TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(vertical = 6.dp, horizontal = 4.dp)) {
            Column {
                Planilla.entries.forEachIndexed { indice, planilla ->
                    if (indice > 0) Separador(Modifier.padding(horizontal = 12.dp))
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = IconosShalom.Registro, contentDescription = null, tint = Paleta.Oro, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(planilla.titulo, style = MaterialTheme.typography.bodyMedium, color = Paleta.Marfil, modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = {
                                planillaPendiente = planilla
                                exportar.launch("${planilla.archivo}_${Fechas.paraArchivo(System.currentTimeMillis())}.csv")
                            },
                            enabled = !trabajando,
                        ) { Text("Exportar") }
                    }
                }
            }
        }
    }

    aRestaurar?.let { (_, resumen) ->
        DialogoShalom(
            titulo = "¿Restaurar esta copia?",
            alCerrar = viewModel::descartarRestauracion,
            textoConfirmar = "Restaurar",
            alConfirmar = viewModel::confirmarRestauracion,
            peligroso = true,
            icono = IconosShalom.Alerta,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Copia del ${Fechas.fechaHora(resumen.fecha)} (app ${resumen.versionApp})", style = MaterialTheme.typography.titleSmall, color = Paleta.Marfil)
                Text("${resumen.clientes} clientes · ${resumen.productos} prendas cargadas")
                Text("${resumen.prendas} prendas vendidas/apartadas · ${resumen.pagos} pagos · ${resumen.fotos} fotos")
                Text(
                    "Todos los datos actuales se reemplazan por los de la copia. Antes se guarda una copia de lo que hay ahora, por las dudas. La app se reinicia al terminar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
    if (reiniciando) {
        DialogoShalom(
            titulo = "Copia restaurada",
            alCerrar = {},
            textoConfirmar = "Reiniciar",
            alConfirmar = { reiniciarApp(contexto) },
            cerrable = false,
            icono = IconosShalom.Check,
        ) {
            Text("La app se va a reiniciar para cargar los datos restaurados.")
        }
    }
}
