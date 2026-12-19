package com.shalomstore.app.ui.tema

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Paleta SHALOM STORE: ciruela elegante + dorado + rosa.
private val Ciruela = Color(0xFF5B2A86)
private val CiruelaClara = Color(0xFFEEDCFF)
private val CiruelaOscura = Color(0xFF2A0054)
private val Dorado = Color(0xFF7A5D00)
private val DoradoClaro = Color(0xFFFFE08A)
private val DoradoOscuro = Color(0xFF261A00)
private val Rosa = Color(0xFFA8326B)
private val RosaClara = Color(0xFFFFD9E4)
private val RosaOscura = Color(0xFF3E0021)

internal val EsquemaClaro = lightColorScheme(
    primary = Ciruela,
    onPrimary = Color.White,
    primaryContainer = CiruelaClara,
    onPrimaryContainer = CiruelaOscura,
    secondary = Dorado,
    onSecondary = Color.White,
    secondaryContainer = DoradoClaro,
    onSecondaryContainer = DoradoOscuro,
    tertiary = Rosa,
    onTertiary = Color.White,
    tertiaryContainer = RosaClara,
    onTertiaryContainer = RosaOscura,
    background = Color(0xFFFFFBFF),
    onBackground = Color(0xFF1D1B1E),
    surface = Color(0xFFFFFBFF),
    onSurface = Color(0xFF1D1B1E),
    surfaceVariant = Color(0xFFE9DFEB),
    onSurfaceVariant = Color(0xFF4A454E),
)

internal val EsquemaOscuro = darkColorScheme(
    primary = Color(0xFFD9B9FF),
    onPrimary = Color(0xFF430A75),
    primaryContainer = Ciruela,
    onPrimaryContainer = CiruelaClara,
    secondary = Color(0xFFE9C349),
    onSecondary = Color(0xFF3D2F00),
    secondaryContainer = Color(0xFF594400),
    onSecondaryContainer = DoradoClaro,
    tertiary = Color(0xFFFFB0CC),
    onTertiary = Color(0xFF5E1138),
    tertiaryContainer = Color(0xFF85194F),
    onTertiaryContainer = RosaClara,
    background = Color(0xFF1D1B1E),
    onBackground = Color(0xFFE7E1E6),
    surface = Color(0xFF1D1B1E),
    onSurface = Color(0xFFE7E1E6),
    surfaceVariant = Color(0xFF4A454E),
    onSurfaceVariant = Color(0xFFCCC4CE),
)
