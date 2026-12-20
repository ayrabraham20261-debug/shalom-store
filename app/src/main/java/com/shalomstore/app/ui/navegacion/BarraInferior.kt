package com.shalomstore.app.ui.navegacion

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shalomstore.app.ui.componentes.IconoDorado
import com.shalomstore.app.ui.tema.Paleta

internal data class Pestana(val titulo: String, val icono: ImageVector, val ruta: Any)

/**
 * Barra inferior de la app: negro profundo con un filete dorado arriba.
 * La pestaña elegida se enciende en oro dentro de una cápsula con borde fino.
 */
@Composable
internal fun BarraInferiorShalom(
    pestanas: List<Pestana>,
    esElegida: (Pestana) -> Boolean,
    alElegir: (Pestana) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Paleta.Superficie, Paleta.NegroProfundo)))
            .navigationBarsPadding(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Paleta.Oro.copy(alpha = 0.5f), Paleta.Champagne.copy(alpha = 0.35f), Color.Transparent),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .padding(horizontal = 4.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            pestanas.forEach { pestana ->
                ItemBarra(
                    pestana = pestana,
                    elegida = esElegida(pestana),
                    alTocar = { alElegir(pestana) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ItemBarra(pestana: Pestana, elegida: Boolean, alTocar: () -> Unit, modifier: Modifier) {
    val avance by animateFloatAsState(
        targetValue = if (elegida) 1f else 0f,
        animationSpec = tween(340, easing = FastOutSlowInEasing),
        label = "pestana",
    )
    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(
                selected = elegida,
                onClick = alTocar,
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 34.dp, color = Paleta.Oro),
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(width = 60.dp, height = 32.dp)) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = avance
                        scaleX = 0.55f + 0.45f * avance
                    }
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Paleta.Oro.copy(alpha = 0.24f), Paleta.Oro.copy(alpha = 0.05f))))
                    .border(
                        1.dp,
                        Brush.verticalGradient(listOf(Paleta.Champagne.copy(alpha = 0.6f), Paleta.Oro.copy(alpha = 0.1f))),
                        CircleShape,
                    ),
            )
            if (elegida) {
                IconoDorado(icono = pestana.icono, tamano = 23.dp)
            } else {
                Icon(
                    imageVector = pestana.icono,
                    contentDescription = null,
                    tint = Paleta.TextoSecundario,
                    modifier = Modifier.size(23.dp),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = pestana.titulo,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.5.sp),
            color = lerp(Paleta.TextoSecundario, Paleta.Champagne, avance),
            maxLines = 1,
        )
    }
}
