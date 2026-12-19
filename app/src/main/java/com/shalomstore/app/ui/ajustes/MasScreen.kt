package com.shalomstore.app.ui.ajustes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.shalomstore.app.BuildConfig
import com.shalomstore.app.ui.componentes.PantallaPrincipal

data class OpcionMenu(val titulo: String, val descripcion: String, val icono: ImageVector, val alTocar: () -> Unit)

@Composable
fun MasScreen(opciones: List<OpcionMenu>, usuario: String? = null) {
    PantallaPrincipal(titulo = "Más") { relleno ->
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            if (usuario != null) {
                item {
                    Text(
                        text = "Usando la app: $usuario",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            items(opciones) { opcion ->
                ListItem(
                    headlineContent = { Text(opcion.titulo) },
                    supportingContent = { Text(opcion.descripcion) },
                    leadingContent = {
                        Icon(imageVector = opcion.icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    modifier = Modifier.clickable(onClick = opcion.alTocar),
                )
                HorizontalDivider()
            }
            item {
                Text(
                    text = "SHALOM STORE · versión ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}
