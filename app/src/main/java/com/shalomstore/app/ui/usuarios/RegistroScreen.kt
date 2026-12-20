package com.shalomstore.app.ui.usuarios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.modelo.RegistroCambio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.domain.repositorio.UsuariosRepositorio
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.tema.Degradados
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class RegistroViewModel @Inject constructor(
    usuarios: UsuariosRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    val permitido: Boolean = sesion.actual().puede(Permiso.VER_AUDITORIA)

    val registros: StateFlow<List<RegistroCambio>?> = (if (permitido) usuarios.observarRegistro(LIMITE) else emptyFlow())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        const val LIMITE = 300
    }
}

/** Registro de cambios: quién anuló un pago, cambió un precio, restauró una copia, etc. */
@Composable
fun RegistroScreen(alVolver: () -> Unit, viewModel: RegistroViewModel = hiltViewModel()) {
    val registros by viewModel.registros.collectAsStateWithLifecycle()

    PantallaInterna(titulo = "Registro de cambios", alVolver = alVolver) { relleno ->
        val lista = registros
        when {
            !viewModel.permitido -> EstadoVacio(
                titulo = "Sin permiso",
                texto = "Tu usuario no puede ver el registro de cambios.",
                icono = IconosShalom.Candado,
                modifier = Modifier.padding(relleno),
            )
            lista == null -> CargandoCentro(Modifier.padding(relleno))
            lista.isEmpty() -> EstadoVacio(
                titulo = "Sin cambios registrados",
                texto = "Acá aparecen las acciones delicadas: anulaciones, ajustes de stock, cambios de precio, copias, usuarios…",
                icono = IconosShalom.Registro,
                modifier = Modifier.padding(relleno),
            )
            else -> LazyColumn(
                modifier = Modifier
                    .padding(relleno)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 32.dp),
            ) {
                item {
                    Rotulo(
                        "Últimos ${RegistroViewModel.LIMITE} cambios · del más nuevo al más viejo",
                        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                    )
                }
                items(lista, key = { it.id }) { registro ->
                    // Línea de tiempo: punto dorado y un hilo que une cada cambio con el siguiente.
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(20.dp)) {
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Degradados.oro),
                            )
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .width(1.dp)
                                    .weight(1f)
                                    .background(Paleta.Borde),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.padding(bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(registro.accion, style = MaterialTheme.typography.titleSmall, color = Paleta.Marfil)
                            registro.detalle?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = Paleta.TextoSecundario)
                            }
                            Rotulo("${Fechas.fechaHora(registro.fecha)} · ${registro.usuario}", color = Paleta.TextoTenue)
                        }
                    }
                }
            }
        }
    }
}
