package com.shalomstore.app.core.util

import java.text.Normalizer
import java.util.Locale

object Textos {

    private val marcasDeAcento = "\\p{Mn}+".toRegex()
    private val espacios = "\\s+".toRegex()

    /** "  Remera  ROSA Bebé " → "remera rosa bebe" (para buscar sin importar tildes ni mayúsculas). */
    fun normalizar(texto: String): String =
        Normalizer.normalize(texto.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(marcasDeAcento, "")
            .replace(espacios, " ")

    /** " @Maria.Perez " → "maria.perez" (así se guarda el usuario de TikTok). */
    fun usuarioTiktok(texto: String): String =
        texto.trim().removePrefix("@").trim().lowercase(Locale.ROOT)
}
