package com.shalomstore.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shalomstore.app.domain.modelo.EstadoAcceso
import com.shalomstore.app.domain.modelo.Sesion
import com.shalomstore.app.domain.repositorio.AccesoRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.acceso.AccesoScreen
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.navegacion.ShalomNavHost
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class RaizViewModel @Inject constructor(
    private val acceso: AccesoRepositorio,
    sesion: SesionRepositorio,
) : ViewModel() {
    val estado: StateFlow<EstadoAcceso> = acceso.estado
    val sesion: StateFlow<Sesion> = sesion.sesion

    fun cambiarUsuario() = acceso.bloquear()
}

/** Decide qué se ve: la pantalla de perfiles (si hay que poner PIN) o la app. */
@Composable
fun RaizApp(viewModel: RaizViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val sesion by viewModel.sesion.collectAsStateWithLifecycle()
    when (estado) {
        EstadoAcceso.CARGANDO -> CargandoCentro(Modifier.fillMaxSize())
        EstadoAcceso.BLOQUEADO -> AccesoScreen()
        EstadoAcceso.LIBRE, EstadoAcceso.ACTIVO -> {
            // Si cambian los permisos de quien usa la app, se arma todo de nuevo con los permisos nuevos.
            key(sesion.rol, sesion.permisos) {
                ShalomNavHost(
                    sesion = sesion,
                    perfilesActivos = estado == EstadoAcceso.ACTIVO,
                    alCambiarUsuario = viewModel::cambiarUsuario,
                )
            }
        }
    }
}
