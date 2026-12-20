package com.shalomstore.app.ui.tema

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Paleta SHALOM STORE: lujo tecnológico y boutique internacional.
 * Negro profundo de fondo, dorado metálico y champagne como acentos, texto marfil.
 */
object Paleta {
    val Negro = Color(0xFF08080A)
    val NegroProfundo = Color(0xFF050506)
    val Superficie = Color(0xFF111114)
    val SuperficieAlta = Color(0xFF18181C)
    val SuperficieMasAlta = Color(0xFF202026)
    val Borde = Color(0xFF2B2822)
    val BordeSuave = Color(0xFF1F1D19)

    val Oro = Color(0xFFC9A54C)
    val OroClaro = Color(0xFFE8D3A2)
    val Champagne = Color(0xFFF1E3C6)
    val OroOscuro = Color(0xFF8C6A2F)
    val Bronce = Color(0xFF9E7A35)
    val SobreOro = Color(0xFF1A1407)

    val Marfil = Color(0xFFF3EEE6)
    val TextoSecundario = Color(0xFFA39E95)
    val TextoTenue = Color(0xFF6F6A62)

    val Jade = Color(0xFF7DBF9E)
    val Coral = Color(0xFFE8857A)
    val Ambar = Color(0xFFE3B55B)
    val RojoLive = Color(0xFFFF4D4F)
}

/** Degradados de la marca. */
object Degradados {
    /** Dorado metálico con brillo champagne en el medio. */
    val oro: Brush = Brush.linearGradient(
        0f to Paleta.OroOscuro,
        0.42f to Paleta.Oro,
        0.58f to Paleta.Champagne,
        1f to Paleta.Bronce,
    )

    /** Dorado horizontal, para textos y barras. */
    val oroHorizontal: Brush = Brush.horizontalGradient(
        0f to Paleta.OroOscuro,
        0.4f to Paleta.Oro,
        0.55f to Paleta.Champagne,
        0.75f to Paleta.Oro,
        1f to Paleta.Bronce,
    )

    /** Tarjeta: negro con apenas más luz arriba. */
    val tarjeta: Brush = Brush.verticalGradient(listOf(Color(0xFF17171B), Color(0xFF0E0E11)))

    /** Borde de tarjeta: un filo dorado que se apaga hacia abajo. */
    val bordeTarjeta: Brush = Brush.verticalGradient(
        listOf(Paleta.Oro.copy(alpha = 0.38f), Paleta.Oro.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f)),
    )

    /** Tarjeta destacada: negro con brillo dorado en una esquina. */
    val tarjetaDestacada: Brush = Brush.linearGradient(
        listOf(Color(0xFF2A2214), Color(0xFF16130D), Color(0xFF0D0C0A)),
    )

    /** Velo inferior para escribir sobre fotos. */
    val veloFoto: Brush = Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC050506)))

    /** Ventanas emergentes y avisos: un escalón más claro que las tarjetas, para que floten sobre la pantalla. */
    val ventana: Brush = Brush.verticalGradient(listOf(Color(0xFF1E1D23), Color(0xFF131216)))

    /** Tarjeta del live en curso: negro con un resplandor rojo apagado. */
    val enVivo: Brush = Brush.linearGradient(listOf(Color(0xFF2A1012), Color(0xFF140C0C), Color(0xFF0D0C0C)))
}

internal val EsquemaShalom = darkColorScheme(
    primary = Paleta.Oro,
    onPrimary = Paleta.SobreOro,
    primaryContainer = Color(0xFF3A2E17),
    onPrimaryContainer = Paleta.Champagne,
    inversePrimary = Paleta.OroOscuro,
    secondary = Paleta.OroClaro,
    onSecondary = Paleta.SobreOro,
    secondaryContainer = Color(0xFF2A2416),
    onSecondaryContainer = Paleta.Champagne,
    tertiary = Paleta.Jade,
    onTertiary = Color(0xFF0C1F16),
    tertiaryContainer = Color(0xFF16261E),
    onTertiaryContainer = Color(0xFFC6EBD7),
    error = Paleta.Coral,
    onError = Color(0xFF2B0E0A),
    errorContainer = Color(0xFF3A1712),
    onErrorContainer = Color(0xFFFFD9D3),
    background = Paleta.Negro,
    onBackground = Paleta.Marfil,
    surface = Paleta.Negro,
    onSurface = Paleta.Marfil,
    surfaceVariant = Paleta.SuperficieMasAlta,
    onSurfaceVariant = Paleta.TextoSecundario,
    surfaceTint = Paleta.OroOscuro,
    inverseSurface = Paleta.Champagne,
    inverseOnSurface = Paleta.SobreOro,
    outline = Color(0xFF3A352C),
    outlineVariant = Paleta.Borde,
    scrim = Color.Black,
    surfaceBright = Color(0xFF26262C),
    surfaceDim = Paleta.Negro,
    surfaceContainerLowest = Paleta.NegroProfundo,
    surfaceContainerLow = Color(0xFF0F0F12),
    surfaceContainer = Paleta.Superficie,
    surfaceContainerHigh = Paleta.SuperficieAlta,
    surfaceContainerHighest = Paleta.SuperficieMasAlta,
)
