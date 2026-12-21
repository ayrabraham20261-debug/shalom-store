package com.shalomstore.app.ui.componentes

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.shalomstore.app.core.util.Telefonos

/**
 * Abre WhatsApp con el mensaje listo para enviar. Si el teléfono no sirve para WhatsApp,
 * abre el menú de compartir de Android para elegir la app.
 */
fun abrirWhatsApp(contexto: Context, telefono: String?, texto: String) {
    val numero = Telefonos.paraWhatsApp(telefono)
    val intent = if (numero != null) {
        Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$numero?text=" + Uri.encode(texto)))
    } else {
        Intent.createChooser(
            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto),
            "Enviar mensaje",
        )
    }
    try {
        contexto.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        compartirTexto(contexto, texto)
    }
}

/** Abre el perfil de TikTok del cliente: en la app de TikTok si está instalada; si no, en el navegador. */
fun abrirPerfilTiktok(contexto: Context, usuario: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com/@" + Uri.encode(usuario)))
    try {
        contexto.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Sin TikTok ni navegador no hay dónde abrirlo: no se hace nada.
    }
}

fun compartirTexto(contexto: Context, texto: String) {
    contexto.startActivity(
        Intent.createChooser(
            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto),
            "Compartir",
        ),
    )
}
