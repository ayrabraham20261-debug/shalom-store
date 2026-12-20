package com.shalomstore.app.ui.tema

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FormasShalom = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Estilo visual de SHALOM STORE: siempre oscuro, negro profundo con dorado. */
@Composable
fun ShalomTheme(contenido: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaShalom,
        typography = TipografiaShalom,
        shapes = FormasShalom,
        content = contenido,
    )
}
