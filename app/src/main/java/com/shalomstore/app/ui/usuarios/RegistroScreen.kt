package com.shalomstore.app.ui.usuarios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
import com.shalomstore.app.ui.componentes.ViewModelBase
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
                modifier = Modifier.padding(relleno),
            )
            lista == null -> CargandoCentro(Modifier.padding(relleno))
            lista.isEmpty() -> EstadoVacio(
                titulo = "Sin cambios registrados",
                texto = "Acá aparecen las acciones delicadas: anulaciones, ajustes de stock, cambios de precio, copias, usuarios…",
                modifier = Modifier.padding(relleno),
            )
            else -> LazyColumn(
                modifier = Modifier
                    .padding(relleno)
                    .fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                item {
                    Text(
                        "Últimos ${RegistroViewModel.LIMITE} cambios, del más nuevo al más viejo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                items(lista, key = { it.id }) { registro ->
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(registro.accion, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        registro.detalle?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        Text(
                            "${Fechas.fechaHora(registro.fecha)} · ${registro.usuario}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
