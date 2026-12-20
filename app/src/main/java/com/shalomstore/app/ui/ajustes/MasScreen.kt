package com.shalomstore.app.ui.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shalomstore.app.BuildConfig
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.IconoEnCirculo
import com.shalomstore.app.ui.componentes.PantallaPrincipal
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.aparecer
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Monograma
import com.shalomstore.app.ui.tema.Paleta

data class OpcionMenu(val titulo: String, val descripcion: String, val icono: ImageVector, val alTocar: () -> Unit)

/** Menú "Más": quién usa la app y el acceso a cada sección, en tarjetas con ícono dorado. */
@Composable
fun MasScreen(opciones: List<OpcionMenu>, usuario: String? = null) {
    PantallaPrincipal(titulo = "Más") { relleno ->
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (usuario != null) {
                item {
                    TarjetaShalom(modifier = Modifier.fillMaxWidth().aparecer(0), destacada = true, relleno = PaddingValues(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FotoRedonda(ruta = null, nombre = usuario.substringBefore(" ·"), tamano = 48.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Rotulo("Usando la app", color = Paleta.OroClaro)
                                Text(usuario, style = MaterialTheme.typography.titleMedium, color = Paleta.Marfil, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            itemsIndexed(opciones) { indice, opcion ->
                TarjetaShalom(
                    modifier = Modifier.fillMaxWidth().aparecer(indice + 1),
                    alTocar = opcion.alTocar,
                    forma = RoundedCornerShape(20.dp),
                    relleno = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconoEnCirculo(opcion.icono, tamano = 44.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(opcion.titulo, style = MaterialTheme.typography.titleMedium, color = Paleta.Marfil)
                            Text(opcion.descripcion, style = MaterialTheme.typography.bodySmall, color = Paleta.TextoSecundario)
                        }
                        Icon(imageVector = IconosShalom.Adelante, contentDescription = null, tint = Paleta.TextoTenue, modifier = Modifier.size(18.dp))
                    }
                }
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Monograma(tamano = 40.dp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "SHALOM STORE · versión ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Paleta.TextoTenue,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
