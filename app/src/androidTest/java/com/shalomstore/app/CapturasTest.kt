package com.shalomstore.app

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.regex.Pattern

/**
 * Recorre la app con datos de muestra y saca una captura de cada pantalla.
 * Corre en un emulador de GitHub Actions; las imágenes quedan como artefacto para revisar el diseño.
 * Si un paso no se puede hacer, lo anota y sigue con el resto.
 */
@RunWith(AndroidJUnit4::class)
class CapturasTest {
    private val instrumentacion = InstrumentationRegistry.getInstrumentation()
    private val dispositivo = UiDevice.getInstance(instrumentacion)
    private val carpeta by lazy {
        File(instrumentacion.targetContext.filesDir, "capturas").apply {
            deleteRecursively()
            mkdirs()
        }
    }
    private val registro = StringBuilder()
    private var numero = 0

    @Test
    fun recorrerLaApp() {
        // La app tiene animaciones que no paran (el pulso del live, el reloj): no se espera a que "quede quieta".
        Configurator.getInstance()
            .setWaitForIdleTimeout(300)
            .setActionAcknowledgmentTimeout(300)
        val app = instrumentacion.targetContext.applicationContext as Application
        Log.i("Capturas", "Cargando datos de muestra")
        runBlocking { DatosDeMuestra.cargar(instrumentacion.context, app) }
        Log.i("Capturas", "Datos cargados; abriendo la app")

        ActivityScenario.launch(MainActivity::class.java).use {
            Thread.sleep(1_400)
            capturar("bienvenida")
            dispositivo.wait(Until.gone(By.text("SHALOM")), 15_000)
            paso("perfiles") {
                esperar(By.text("¿Quién usa el celular?"))
                Thread.sleep(900)
            }
            paso("pin") {
                tocar(By.text(DatosDeMuestra.DUENA))
                esperar(By.text(Pattern.compile("(?i)ingresá tu pin")))
                DatosDeMuestra.PIN_DUENA.take(2).forEach { tocar(By.text(it.toString())) }
                Thread.sleep(400)
            }
            paso("inicio") {
                DatosDeMuestra.PIN_DUENA.drop(2).forEach { tocar(By.text(it.toString())) }
                tocar(By.desc("Entrar"))
                esperar(By.text("Inventario"))
                Thread.sleep(1_800)
            }
            paso("inicio-abajo") { desplazar() }

            paso("live") { pestana("Live") }
            paso("live-transmision") { tocar(By.text("Live de los jueves")) }
            volver()

            paso("clientes") { pestana("Clientes") }
            paso("cliente-detalle") { tocar(By.text("Valentina Gómez")) }
            paso("cliente-detalle-abajo") { desplazar() }
            volver()

            paso("inventario") { pestana("Inventario") }
            paso("inventario-abajo") { desplazar() }
            paso("producto-detalle") {
                desplazar(arriba = true)
                tocar(By.text("Vestido satinado Milán"))
            }
            volver()

            paso("mas") { pestana("Más") }
            for ((nombre, opcion) in listOf(
                "cobranzas" to "Cajas y cobranzas",
                "reportes" to "Reportes",
                "gastos" to "Gastos",
                "copias" to "Copias de seguridad y planillas",
                "usuarios" to "Usuarios y permisos",
                "registro" to "Registro de cambios",
                "ajustes" to "Ajustes",
            )) {
                paso(nombre) {
                    if (!dispositivo.hasObject(By.text(opcion))) pestana("Más")
                    if (!dispositivo.wait(Until.hasObject(By.text(opcion)), 3_000)) desplazar()
                    tocar(By.text(opcion))
                }
                if (nombre == "reportes") paso("reportes-abajo") { desplazar() }
                volver()
            }
        }
        File(carpeta, "pasos.txt").writeText(registro.toString())
        assertTrue("No se pudo sacar ninguna captura", numero > 0)
    }

    /** Hace el paso y saca la captura; si algo falla, lo anota y sigue. */
    private fun paso(nombre: String, accion: () -> Unit) {
        Log.i("Capturas", "Paso: $nombre")
        try {
            accion()
            Thread.sleep(700)
            capturar(nombre)
            registro.appendLine("OK    $nombre")
        } catch (e: Throwable) {
            registro.appendLine("FALLÓ $nombre: ${e.message}")
            Log.w("Capturas", "Falló $nombre", e)
            capturar("$nombre-FALLO")
        }
    }

    private fun capturar(nombre: String) {
        numero++
        val imagen: Bitmap = instrumentacion.uiAutomation.takeScreenshot() ?: return
        File(carpeta, "%02d-%s.png".format(numero, nombre)).outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
        imagen.recycle()
    }

    private fun esperar(selector: BySelector, ms: Long = 15_000) {
        check(dispositivo.wait(Until.hasObject(selector), ms)) { "No apareció $selector" }
    }

    private fun tocar(selector: BySelector) {
        esperar(selector, 8_000)
        dispositivo.findObject(selector).click()
        Thread.sleep(600)
    }

    /** Toca la pestaña de la barra inferior (el texto más abajo en la pantalla). */
    private fun pestana(texto: String) {
        esperar(By.text(texto), 8_000)
        dispositivo.findObjects(By.text(texto)).maxByOrNull { it.visibleBounds.top }!!.click()
        Thread.sleep(1_200)
    }

    private fun desplazar(arriba: Boolean = false) {
        val x = dispositivo.displayWidth / 2
        val alto = dispositivo.displayHeight
        if (arriba) dispositivo.swipe(x, alto * 3 / 10, x, alto * 3 / 4, 30) else dispositivo.swipe(x, alto * 3 / 4, x, alto * 3 / 10, 30)
        Thread.sleep(900)
    }

    private fun volver() {
        dispositivo.pressBack()
        Thread.sleep(900)
    }
}
