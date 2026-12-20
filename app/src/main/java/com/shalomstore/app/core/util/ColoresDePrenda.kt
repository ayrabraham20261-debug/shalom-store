package com.shalomstore.app.core.util

/**
 * El color real de una prenda a partir de su nombre ("Bordó", "Gris melange", "Azul marino"),
 * para dibujar un punto de color en la vidriera y en la ficha.
 *
 * No son colores de la marca (esos están en `ui/tema/Colores.kt`): muestran cómo es la prenda.
 * Es el único lugar de la app con estos colores.
 */
object ColoresDePrenda {

    /** Nombre (sin acentos, en minúscula) → color en ARGB. */
    private val colores: Map<String, Long> = mapOf(
        "negro" to 0xFF141414,
        "blanco" to 0xFFF4F1EA,
        "crudo" to 0xFFEDE3CF,
        "hueso" to 0xFFE9E1D0,
        "crema" to 0xFFF2E6C9,
        "marfil" to 0xFFF3EEE0,
        "arena" to 0xFFD9C7A3,
        "beige" to 0xFFD8C3A0,
        "nude" to 0xFFD9B8A0,
        "camel" to 0xFFC19A6B,
        "caqui" to 0xFFB5A26E,
        "khaki" to 0xFFB5A26E,
        "marron" to 0xFF6B4A33,
        "chocolate" to 0xFF4E3424,
        "suela" to 0xFF8B5A2B,
        "topo" to 0xFF8B7D72,
        "gris" to 0xFF8E8E93,
        "gris oscuro" to 0xFF4A4A4F,
        "gris claro" to 0xFFC4C4C8,
        "grafito" to 0xFF3C3C40,
        "plata" to 0xFFC0C0C8,
        "plateado" to 0xFFC0C0C8,
        "dorado" to 0xFFC9A54C,
        "oro" to 0xFFC9A54C,
        "champagne" to 0xFFE9D9B8,
        "azul" to 0xFF2F5FA7,
        "azul marino" to 0xFF1F2A44,
        "marino" to 0xFF1F2A44,
        "francia" to 0xFF2D5DB0,
        "celeste" to 0xFF8EC5E8,
        "jean" to 0xFF4A6FA5,
        "denim" to 0xFF4A6FA5,
        "turquesa" to 0xFF2BB3B1,
        "verde" to 0xFF3E7D4F,
        "verde agua" to 0xFF8FD3C7,
        "verde oliva" to 0xFF6B7A3A,
        "oliva" to 0xFF6B7A3A,
        "militar" to 0xFF5B6238,
        "esmeralda" to 0xFF1F7A5A,
        "rojo" to 0xFFC0392B,
        "bordo" to 0xFF6E1E2B,
        "vino" to 0xFF5E1A2A,
        "rosa" to 0xFFE8A3B8,
        "rosa viejo" to 0xFFC48E91,
        "rosa palo" to 0xFFD9A9A6,
        "fucsia" to 0xFFD6338A,
        "coral" to 0xFFF08A73,
        "salmon" to 0xFFF3A48C,
        "durazno" to 0xFFF6C29F,
        "naranja" to 0xFFE67E22,
        "terracota" to 0xFFC0673E,
        "ladrillo" to 0xFFA14B32,
        "mostaza" to 0xFFD4A62A,
        "amarillo" to 0xFFF2D04B,
        "lila" to 0xFFC3A6DB,
        "lavanda" to 0xFFB9A8D9,
        "violeta" to 0xFF7D4BA0,
        "morado" to 0xFF6A3D8F,
        "purpura" to 0xFF6A3D8F,
    )

    /** El color en ARGB (por ejemplo 0xFF6E1E2B para "Bordó"), o null si no es un color conocido. */
    fun argb(nombre: String): Long? {
        val limpio = Textos.normalizar(nombre)
        if (limpio.isEmpty()) return null
        colores[limpio]?.let { return it }
        // "Gris melange", "Negro mate", "Azul francia": se prueba palabra por palabra (primero de a dos).
        val palabras = limpio.split(" ")
        for (i in 0 until palabras.size - 1) {
            colores["${palabras[i]} ${palabras[i + 1]}"]?.let { return it }
        }
        return palabras.firstNotNullOfOrNull { colores[it] }
    }
}
