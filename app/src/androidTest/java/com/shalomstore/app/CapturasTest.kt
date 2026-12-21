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
            // La bienvenida dura unos 2 segundos: se sacan tres cuadros seguidos.
            repeat(3) { cuadro ->
                capturar("bienvenida-${cuadro + 1}")
                Thread.sleep(450)
            }
            dispositivo.wait(Until.gone(By.text("SHALOM")), 15_000)
            cerrarAvisosDelSistema()
            paso("perfiles") {
                esperar(By.text("¿Quién usa el celular?"))
                Thread.sleep(900)
            }
            paso("pin") {
                tocar(By.text(DatosDeMuestra.DUENA))
                esperar(By.text(Pattern.compile("(?i)ingresá tu pin")))
                DatosDeMuestra.PIN_DUENA.take(2).forEach { tocar(By.text(it.toString())) }
            }
            paso("inicio") {
                DatosDeMuestra.PIN_DUENA.drop(2).forEach { tocar(By.text(it.toString())) }
                tocar(By.desc("Entrar"))
                esperar(By.text("Inventario"))
                Thread.sleep(1_500)
            }
            // Aviso de cajas vencidas: lleva a Cobranzas mostrando solo esas.
            paso("cobranzas-vencidas") {
                val aviso = By.textContains("vencida")
                if (!dispositivo.wait(Until.hasObject(aviso), 4_000)) desplazar()
                tocar(aviso)
                esperar(By.text("Cajas y cobranzas"))
            }
            volver()
            paso("inicio-abajo") {
                desplazar(arriba = true)
                desplazar()
            }
            paso("inicio-actividad") { desplazar() }
            paso("inicio-actividad-abajo") { desplazar() }

            paso("live") { pestana("Live") }
            paso("live-apartados") { desplazar() }

            paso("clientes") { pestana("Clientes") }
            // Filtros de la lista: los que deben, con su total.
            paso("clientes-deben") { tocar(By.text("Deben")) }
            paso("cliente-detalle") {
                tocar(By.text("Todos"))
                tocar(By.text("Valentina Gómez"))
                esperar(By.text("Caja 1"))
            }
            paso("cliente-caja") { desplazar() }
            paso("cliente-pagos") {
                desplazar(arriba = true)
                tocar(By.text("Pagos"))
                desplazar()
            }
            // Historial: cada live con sus prendas y su estado de hoy, y las entregas.
            paso("cliente-historial") {
                desplazar(arriba = true)
                tocar(By.text("Historial"))
                desplazar()
            }
            paso("cliente-historial-abajo") { desplazar() }
            // Ventana para cobrar (pagos, señas y reintegros).
            paso("cliente-cobrar") {
                desplazar(arriba = true)
                desplazar(arriba = true)
                tocar(boton("Cobrar"))
                esperar(By.text("Registrar pago"))
            }
            volver()
            // Formulario para editar al cliente, por secciones.
            paso("cliente-editar") {
                tocar(By.desc("Editar"))
                esperar(By.text("Editar cliente"))
            }
            paso("cliente-editar-abajo") { desplazar() }
            volver()
            volver()
            // Formulario de cliente nuevo (campos de la casa).
            paso("cliente-nuevo") {
                tocar(boton("Nuevo cliente"))
                esperar(By.text("Nuevo cliente"))
            }
            volver()

            paso("inventario") { pestana("Inventario") }
            paso("inventario-abajo") { desplazar() }
            // Filtro "Poco stock": agotadas, con pocas unidades o con algún talle o color agotado.
            paso("inventario-poco-stock") {
                desplazar(arriba = true)
                tocar(By.text("Poco stock"))
            }
            // Ficha de una prenda con dos colores y cuatro talles: grilla, ajuste, ingreso y formulario.
            paso("producto-detalle") {
                tocar(By.text("Todas"))
                buscarEnInventario("REM-004")
                tocar(By.text(DatosDeMuestra.PRENDA_DOS_COLORES))
                esperar(By.desc("Editar"))
            }
            paso("producto-detalle-abajo") { desplazar() }
            paso("producto-ajuste") {
                tocar(By.descStartsWith("Ajustar"))
                esperar(By.textStartsWith("Ajustar "))
            }
            volver()
            paso("producto-ingreso") {
                desplazar(arriba = true)
                tocar(boton("Ingreso de mercadería"))
                esperar(By.text("Ingreso de mercadería"))
            }
            volver()
            paso("producto-form") {
                tocar(By.desc("Editar"))
                esperar(By.text("Editar prenda"))
            }
            paso("producto-form-abajo") { desplazar() }
            volver()
            volver()

            // Eliminar prendas desde la grilla (manteniendo apretada la tarjeta).
            paso("eliminar-bloqueada") {
                pestana("Inventario")
                buscarEnInventario("pollera")
                mantener(By.text(DatosDeMuestra.PRENDA_APARTADA))
                esperar(boton("Eliminar"))
                tocar(boton("Eliminar"))
                // Tiene prendas apartadas en cajas: no se elimina y avisa por qué.
                esperar(By.textContains("apartadas"))
                check(dispositivo.hasObject(By.text(DatosDeMuestra.PRENDA_APARTADA))) { "Se eliminó una prenda apartada" }
            }
            paso("eliminar-confirmar") {
                buscarEnInventario("capri")
                mantener(By.text(DatosDeMuestra.PRENDA_PARA_ELIMINAR))
                esperar(boton("Eliminar"))
            }
            paso("eliminar-listo") {
                tocar(boton("Eliminar"))
                check(dispositivo.wait(Until.gone(By.text(DatosDeMuestra.PRENDA_PARA_ELIMINAR)), 8_000)) { "La prenda no se eliminó" }
                buscarEnInventario("")
            }

            // Menú Más: cada opción se abre desde el menú y se vuelve.
            val marcaMas = By.text("Datos de la tienda y números de caja")
            for ((nombre, opcion) in listOf(
                "mas" to null,
                "cobranzas" to "Cajas y cobranzas",
                "reportes" to "Reportes",
                "gastos" to "Gastos",
                "copias" to "Copias de seguridad y planillas",
                "usuarios" to "Usuarios y permisos",
                "registro" to "Registro de cambios",
                "ajustes" to "Ajustes",
            )) {
                paso(nombre) {
                    if (!dispositivo.hasObject(marcaMas)) {
                        hastaLaBarra("Más")
                        pestana("Más")
                        esperar(marcaMas)
                    }
                    if (opcion != null) {
                        val objetivo = By.text(opcion)
                        if (!dispositivo.wait(Until.hasObject(objetivo), 3_000)) desplazar()
                        tocar(objetivo)
                        check(dispositivo.wait(Until.gone(marcaMas), 8_000)) { "No se abrió $opcion" }
                        Thread.sleep(1_200)
                    }
                }
                if (nombre == "cobranzas") paso("cobranzas-deudores") { tocar(By.textStartsWith("Deudores")) }
                if (nombre == "reportes") paso("reportes-abajo") { desplazar() }
                if (nombre == "usuarios") {
                    // Permisos de una vendedora: los interruptores de la casa.
                    paso("usuario-permisos") {
                        tocar(By.text("Rocío"))
                        esperar(By.text("Editar empleado"))
                        desplazar()
                    }
                    volver()
                }
                if (opcion != null) {
                    volver()
                    dispositivo.wait(Until.hasObject(marcaMas), 6_000)
                }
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
            Thread.sleep(1_600)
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

    /** Los botones de la app escriben su texto en mayúsculas: se buscan sin importar mayúsculas. */
    private fun boton(texto: String): BySelector =
        By.text(Pattern.compile(Pattern.quote(texto), Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE))

    private fun esperar(selector: BySelector, ms: Long = 15_000) {
        if (dispositivo.wait(Until.hasObject(selector), ms)) return
        // El emulador lento de GitHub a veces muestra "Pixel Launcher isn't responding" encima de la app.
        check(cerrarAvisosDelSistema() && dispositivo.wait(Until.hasObject(selector), ms)) { "No apareció $selector" }
    }

    /**
     * Si el sistema muestra que una app "no responde": si es otra app (el lanzador del emulador) se cierra;
     * si fuera la nuestra, se espera. Devuelve si había algún aviso.
     */
    private fun cerrarAvisosDelSistema(): Boolean {
        var habia = false
        repeat(4) {
            val aviso = dispositivo.findObject(By.textContains("isn't responding"))
                ?: dispositivo.findObject(By.textContains("no responde"))
                ?: return habia
            habia = true
            val esLaApp = aviso.text.orEmpty().contains("SHALOM", ignoreCase = true)
            val opciones = if (esLaApp) listOf("Wait", "Esperar") else listOf("Close app", "Cerrar app", "Cerrar aplicación")
            opciones.firstNotNullOfOrNull { dispositivo.findObject(By.text(it)) }?.click()
            Thread.sleep(1_500)
        }
        return habia
    }

    private fun tocar(selector: BySelector) {
        esperar(selector, 8_000)
        val objeto = dispositivo.findObject(selector) ?: error("Desapareció $selector")
        objeto.click()
        Thread.sleep(700)
    }

    /** Toca la pestaña de la barra inferior (el texto más abajo en la pantalla). */
    private fun pestana(texto: String) {
        esperar(By.text(texto), 8_000)
        dispositivo.findObjects(By.text(texto)).maxByOrNull { it.visibleBounds.top }!!.click()
        Thread.sleep(1_800)
    }

    /** Mantiene apretado un segundo y medio: en un emulador lento, el "toque largo" corto a veces se toma como toque. */
    private fun mantener(selector: BySelector) {
        esperar(selector, 8_000)
        (dispositivo.findObject(selector) ?: error("Desapareció $selector")).click(1_500L)
        Thread.sleep(900)
    }

    /** Vuelve atrás hasta que aparezca la barra de abajo (por si un paso anterior quedó en otra pantalla). */
    private fun hastaLaBarra(texto: String) {
        repeat(3) {
            if (dispositivo.hasObject(By.text(texto))) return
            volver()
        }
    }

    /** Escribe en el buscador del inventario (vacío = mostrar todo). */
    private fun buscarEnInventario(texto: String) {
        val campo = dispositivo.findObject(By.clazz("android.widget.EditText")) ?: error("No está el buscador")
        campo.text = texto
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
