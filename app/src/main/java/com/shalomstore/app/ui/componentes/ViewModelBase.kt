package com.shalomstore.app.ui.componentes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.domain.ErrorDeNegocio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Base de todos los ViewModels: muestra mensajes y atrapa errores sin que la app se cierre. */
abstract class ViewModelBase : ViewModel() {

    private val canalMensajes = Channel<String>(Channel.BUFFERED)

    /** Mensajes cortos para mostrar abajo de la pantalla. */
    val mensajes: Flow<String> = canalMensajes.receiveAsFlow()

    protected fun avisar(texto: String) {
        canalMensajes.trySend(texto)
    }

    /** Corre una tarea; si falla, avisa con un mensaje claro en vez de cerrar la app. */
    protected fun ejecutar(bloque: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                bloque()
            } catch (e: ErrorDeNegocio) {
                avisar(e.message ?: "No se pudo completar.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar("Ocurrió un error: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }
}
