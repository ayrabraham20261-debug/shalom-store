package com.shalomstore.app.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.domain.modelo.ResumenTienda
import com.shalomstore.app.domain.repositorio.ResumenRepositorio
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class InicioUiState(
    val cargando: Boolean = true,
    val resumen: ResumenTienda = ResumenTienda(),
)

@HiltViewModel
class InicioViewModel @Inject constructor(
    repositorio: ResumenRepositorio,
) : ViewModel() {

    /** Números reales leídos de la base de datos del celular; se actualizan solos. */
    val estado: StateFlow<InicioUiState> = repositorio.observarResumen()
        .map { resumen -> InicioUiState(cargando = false, resumen = resumen) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = InicioUiState(),
        )
}
