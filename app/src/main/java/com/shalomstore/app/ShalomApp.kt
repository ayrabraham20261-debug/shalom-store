package com.shalomstore.app

import android.app.Application
import com.shalomstore.app.data.copias.CopiaDiariaWorker
import com.shalomstore.app.domain.repositorio.CopiasRepositorio
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Punto de entrada de la aplicación. Hilt arma acá todas las dependencias. */
@HiltAndroidApp
class ShalomApp : Application() {

    @Inject
    lateinit var copias: CopiasRepositorio

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Copia de seguridad automática una vez por día (se programa una sola vez).
        CopiaDiariaWorker.programar(this)
        // Si se acaba de restaurar una copia, queda anotado en el registro de cambios.
        alcance.launch { runCatching { copias.completarRestauracionPendiente() } }
    }
}
