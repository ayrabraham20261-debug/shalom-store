package com.shalomstore.app.ui.bienvenida

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shalomstore.app.ui.componentes.FileteDorado
import com.shalomstore.app.ui.componentes.FondoShalom
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.Monograma
import com.shalomstore.app.ui.tema.Paleta
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Bienvenida al abrir la app: el anillo dorado se dibuja, aparece la "S", un reflejo de luz
 * la cruza y se escribe SHALOM STORE. Dura unos dos segundos; tocando se saltea.
 */
@Composable
fun BienvenidaScreen(alTerminar: () -> Unit) {
    val anillo = remember { Animatable(0f) }
    val letra = remember { Animatable(0f) }
    val texto = remember { Animatable(0f) }
    val linea = remember { Animatable(0f) }
    val brillo = remember { Animatable(-1f) }

    LaunchedEffect(Unit) {
        launch { anillo.animateTo(1f, tween(950, easing = FastOutSlowInEasing)) }
        delay(260)
        launch { letra.animateTo(1f, tween(760, easing = FastOutSlowInEasing)) }
        delay(480)
        launch { texto.animateTo(1f, tween(760, easing = FastOutSlowInEasing)) }
        launch { linea.animateTo(1f, tween(1000, easing = FastOutSlowInEasing)) }
        delay(380)
        brillo.snapTo(0f)
        brillo.animateTo(1f, tween(820, easing = LinearEasing))
        brillo.snapTo(-1f)
        delay(260)
        alTerminar()
    }

    FondoShalom(
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = alTerminar,
        ),
    ) {
        Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Monograma(tamano = 136.dp, anillo = anillo.value, letra = letra.value, brillo = brillo.value)
            Spacer(Modifier.height(38.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = texto.value
                    translationY = (1f - texto.value) * 14.dp.toPx()
                },
            ) {
                Text(
                    text = "SHALOM",
                    style = Estilos.marca.copy(fontSize = 44.sp, letterSpacing = (18f - 7f * texto.value).sp),
                    color = Paleta.Champagne,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "STORE",
                    style = Estilos.rotulo.copy(fontSize = 13.sp, letterSpacing = 10.sp),
                    color = Paleta.Oro,
                )
            }
            Spacer(Modifier.height(22.dp))
            FileteDorado(ancho = (140f * linea.value).dp)
        }
        Rotulo(
            texto = "Boutique · Live · Moda",
            color = Paleta.TextoSecundario,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp)
                .graphicsLayer { alpha = texto.value },
        )
    }
}
