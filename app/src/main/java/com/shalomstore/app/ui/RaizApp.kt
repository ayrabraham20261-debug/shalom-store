package com.shalomstore.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shalomstore.app.domain.modelo.EstadoAcceso
import com.shalomstore.app.domain.modelo.Sesion
import com.shalomstore.app.domain.repositorio.AccesoRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.ui.acceso.AccesoScreen
import com.shalomstore.app.ui.bienvenida.BienvenidaScreen
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.navegacion.ShalomNavHost
import com.shalomstore.app.ui.tema.Paleta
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

    /** La bienvenida se ve una vez cada vez que la app se abre de cero. */
    var mostrarBienvenida by mutableStateOf(true)
        private set

    fun bienvenidaVista() {
        mostrarBienvenida = false
    }

    fun cambiarUsuario() = acceso.bloquear()
}

/** Decide qué se ve: la bienvenida, la pantalla de perfiles (si hay que poner PIN) o la app. */
@Composable
fun RaizApp(viewModel: RaizViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val sesion by viewModel.sesion.collectAsStateWithLifecycle()
    Box(modifier = Modifier.fillMaxSize().background(Paleta.Negro)) {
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
        AnimatedVisibility(
            visible = viewModel.mostrarBienvenida,
            enter = EnterTransition.None,
            exit = fadeOut(tween(520)),
        ) {
            BienvenidaScreen(alTerminar = viewModel::bienvenidaVista)
        }
    }
}
