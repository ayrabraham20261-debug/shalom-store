package com.shalomstore.app.ui.tema

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.shalomstore.app.R

/**
 * Tipografías (todas con licencia SIL Open Font License, en assets/licencias):
 * - Italiana: la marca y los títulos grandes, fina y de moda.
 * - Gloock: cifras y destacados, con contraste de revista.
 * - Outfit: todo el resto, moderna y muy legible.
 */
object Fuentes {
    val Italiana = FontFamily(Font(R.font.italiana_regular, FontWeight.Normal))
    val Gloock = FontFamily(Font(R.font.gloock_regular, FontWeight.Normal))
    val Outfit = FontFamily(
        Font(R.font.outfit_regular, FontWeight.Normal),
        Font(R.font.outfit_bold, FontWeight.Bold),
    )
}

internal val TipografiaShalom = Typography(
    displayLarge = TextStyle(fontFamily = Fuentes.Italiana, fontSize = 54.sp, lineHeight = 60.sp, letterSpacing = 2.sp),
    displayMedium = TextStyle(fontFamily = Fuentes.Italiana, fontSize = 44.sp, lineHeight = 50.sp, letterSpacing = 1.5.sp),
    displaySmall = TextStyle(fontFamily = Fuentes.Italiana, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = 1.sp),
    headlineLarge = TextStyle(fontFamily = Fuentes.Italiana, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = 1.sp),
    headlineMedium = TextStyle(fontFamily = Fuentes.Italiana, fontSize = 29.sp, lineHeight = 36.sp, letterSpacing = 0.8.sp),
    headlineSmall = TextStyle(fontFamily = Fuentes.Gloock, fontSize = 23.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = Fuentes.Gloock, fontSize = 21.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Fuentes.Outfit, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp),
    titleSmall = TextStyle(fontFamily = Fuentes.Outfit, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontFamily = Fuentes.Outfit, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.2.sp),
    bodyMedium = TextStyle(fontFamily = Fuentes.Outfit, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.2.sp),
    bodySmall = TextStyle(fontFamily = Fuentes.Outfit, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp),
    labelLarge = TextStyle(fontFamily = Fuentes.Outfit, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.6.sp),
    labelMedium = TextStyle(fontFamily = Fuentes.Outfit, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.8.sp),
    labelSmall = TextStyle(fontFamily = Fuentes.Outfit, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 1.2.sp),
)

/** Estilos propios que no están en Material. */
object Estilos {
    /** Rótulo chico en mayúsculas espaciadas, como en las etiquetas de las marcas de moda. */
    val rotulo = TextStyle(fontFamily = Fuentes.Outfit, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 2.2.sp)

    /** Cifras grandes (plata, cantidades destacadas). */
    val cifraGrande = TextStyle(fontFamily = Fuentes.Gloock, fontSize = 34.sp, lineHeight = 40.sp)
    val cifra = TextStyle(fontFamily = Fuentes.Gloock, fontSize = 24.sp, lineHeight = 30.sp)
    val cifraChica = TextStyle(fontFamily = Fuentes.Gloock, fontSize = 18.sp, lineHeight = 24.sp)

    /** La marca escrita: SHALOM. */
    val marca = TextStyle(fontFamily = Fuentes.Italiana, fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = 9.sp)
}
