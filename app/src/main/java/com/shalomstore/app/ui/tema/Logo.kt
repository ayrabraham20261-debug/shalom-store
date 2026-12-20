package com.shalomstore.app.ui.tema

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** La "S" del monograma (letra Italiana) dibujada sobre una grilla de 108 x 108, centrada en 54,54. */
private const val TRAZO_S = "M65.36 34.75 Q59.66 32.56 54.63 32.56 Q49.59 32.56 46.77 34.69 Q43.95 36.82 43.95 40.57 Q43.95 45.14 48.71 47.65 Q50.84 48.71 53.37 49.62 Q55.91 50.53 58.48 51.65 Q61.04 52.78 63.17 54.22 Q65.3 55.66 66.61 58.19 Q67.93 60.73 67.93 64.64 Q67.93 68.55 65.74 71.31 Q63.54 74.06 60.45 75.03 Q57.35 76 53.22 76 Q45.52 76 40.07 72.18 L40.39 71.68 Q42.45 73.31 45.74 74.34 Q49.02 75.37 52.47 75.37 Q57.54 75.37 61.14 73.03 Q64.73 70.68 64.73 66.11 Q64.73 61.1 59.98 58.29 Q57.85 57.04 55.31 55.97 Q52.78 54.91 50.21 53.75 Q47.65 52.59 45.52 51.15 Q40.76 48.02 40.76 42.26 Q40.76 37.7 43.83 34.85 Q46.9 32 53.06 32 Q59.23 32 65.61 34.13 Z"

private val caminoS: Path by lazy { addPathNodes(TRAZO_S).toPath() }

/**
 * Monograma SHALOM STORE: doble anillo dorado con la "S".
 * [anillo] y [letra] van de 0 a 1 para animarlo (0 = no se ve, 1 = completo).
 */
@Composable
fun Monograma(
    modifier: Modifier = Modifier,
    tamano: Dp = 96.dp,
    anillo: Float = 1f,
    letra: Float = 1f,
    brillo: Float = -1f,
) {
    Canvas(modifier = modifier.size(tamano)) {
        val escala = size.minDimension / 58f
        // El dibujo original ocupa de 25 a 83 en la grilla de 108: se recorta a ese cuadro.
        translate(left = -25f * escala, top = -25f * escala) {
            scale(scale = escala, pivot = Offset.Zero) {
                val oro = Brush.linearGradient(
                    0f to Paleta.OroOscuro,
                    0.42f to Paleta.Oro,
                    0.58f to Paleta.Champagne,
                    1f to Paleta.Bronce,
                    start = Offset(25f, 25f),
                    end = Offset(83f, 83f),
                )
                if (anillo > 0f) {
                    drawArc(
                        brush = oro,
                        startAngle = -90f,
                        sweepAngle = 360f * anillo,
                        useCenter = false,
                        topLeft = Offset(25f, 25f),
                        size = Size(58f, 58f),
                        style = Stroke(width = 1.6f),
                    )
                    drawArc(
                        brush = oro,
                        startAngle = 90f,
                        sweepAngle = 360f * anillo,
                        useCenter = false,
                        topLeft = Offset(28.4f, 28.4f),
                        size = Size(51.2f, 51.2f),
                        style = Stroke(width = 0.6f),
                        alpha = 0.7f,
                    )
                }
                if (letra > 0f) {
                    scale(scale = 0.92f + 0.08f * letra, pivot = Offset(54f, 54f)) {
                        drawPath(caminoS, brush = oro, alpha = letra.coerceIn(0f, 1f))
                    }
                }
                // Un reflejo de luz que cruza la letra (brillo de 0 a 1; negativo = sin reflejo).
                if (brillo in 0f..1f) {
                    val x = 20f + 70f * brillo
                    drawPath(
                        caminoS,
                        brush = Brush.linearGradient(
                            0f to Paleta.Champagne.copy(alpha = 0f),
                            0.5f to Paleta.Champagne.copy(alpha = 0.9f),
                            1f to Paleta.Champagne.copy(alpha = 0f),
                            start = Offset(x - 12f, 30f),
                            end = Offset(x + 12f, 80f),
                        ),
                    )
                }
            }
        }
    }
}

/** La marca escrita: SHALOM grande y STORE chico, espaciados. */
@Composable
fun MarcaShalom(modifier: Modifier = Modifier, grande: Boolean = true) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (grande) 6.dp else 2.dp),
    ) {
        Text(
            text = "SHALOM",
            style = Estilos.marca.copy(
                fontSize = if (grande) 40.sp else 24.sp,
                letterSpacing = if (grande) 10.sp else 6.sp,
            ),
            color = Paleta.Champagne,
        )
        Text(
            text = "STORE",
            style = Estilos.rotulo.copy(
                fontSize = if (grande) 13.sp else 10.sp,
                letterSpacing = if (grande) 9.sp else 6.sp,
            ),
            color = Paleta.Oro,
        )
    }
}
