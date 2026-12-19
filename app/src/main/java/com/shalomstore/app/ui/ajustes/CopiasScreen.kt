package com.shalomstore.app.ui.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shalomstore.app.ui.componentes.PantallaInterna

/** Pantalla de copias de seguridad y planillas (cada sección se muestra según los permisos). */
@Composable
fun CopiasScreen(alVolver: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    PantallaInterna(titulo = "Copias y planillas", alVolver = alVolver, snackbar = snackbar) { relleno ->
        Column(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SeccionCopias(snackbar = snackbar)
        }
    }
}
