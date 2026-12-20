package com.shalomstore.app.ui.tema

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Íconos propios de SHALOM STORE: trazo fino de 1,5 sobre una grilla de 24 x 24, puntas redondeadas.
 * Se pintan del color que se les pida (o en dorado con IconoDorado).
 */
object IconosShalom {
    val Inicio: ImageVector by lazy { icono("inicio", "M4 10.6 12 4.2 l8 6.4 V19 a1.5 1.5 0 0 1 -1.5 1.5 H15 v-5.5 H9 v5.5 H5.5 A1.5 1.5 0 0 1 4 19 z") }
    val Live: ImageVector by lazy { icono("live", "M12 13.6 a1.6 1.6 0 1 0 0 -3.2 1.6 1.6 0 0 0 0 3.2 zM8.4 8.4 a5.1 5.1 0 0 0 0 7.2 M15.6 8.4 a5.1 5.1 0 0 1 0 7.2 M5.6 5.6 a9 9 0 0 0 0 12.8 M18.4 5.6 a9 9 0 0 1 0 12.8") }
    val Clientes: ImageVector by lazy { icono("clientes", "M9 11.2 a3.6 3.6 0 1 0 0 -7.2 3.6 3.6 0 0 0 0 7.2 zM2.8 20.2 c0 -3.6 2.8 -6.1 6.2 -6.1 s6.2 2.5 6.2 6.1 M15.6 4.4 a3.6 3.6 0 0 1 0 6.6 M17.8 14.5 c2 0.7 3.4 2.6 3.4 5.7") }
    val Persona: ImageVector by lazy { icono("persona", "M12 11.6 a3.9 3.9 0 1 0 0 -7.8 3.9 3.9 0 0 0 0 7.8 zM4.6 20.4 c0 -3.9 3.3 -6.5 7.4 -6.5 s7.4 2.6 7.4 6.5") }
    val Percha: ImageVector by lazy { icono("percha", "M10.1 6.1 A1.95 1.95 0 1 1 12 8.1 v0.9 M12 9 3.6 14.9 c-0.9 0.7 -0.5 2.1 0.7 2.1 h15.4 c1.2 0 1.6 -1.4 0.7 -2.1 z") }
    val Mas: ImageVector by lazy { icono("mas", "M5.5 4 h3 A1.5 1.5 0 0 1 10 5.5 v3 A1.5 1.5 0 0 1 8.5 10 h-3 A1.5 1.5 0 0 1 4 8.5 v-3 A1.5 1.5 0 0 1 5.5 4 zM15.5 4 h3 A1.5 1.5 0 0 1 20 5.5 v3 a1.5 1.5 0 0 1 -1.5 1.5 h-3 A1.5 1.5 0 0 1 14 8.5 v-3 A1.5 1.5 0 0 1 15.5 4 zM5.5 14 h3 a1.5 1.5 0 0 1 1.5 1.5 v3 A1.5 1.5 0 0 1 8.5 20 h-3 A1.5 1.5 0 0 1 4 18.5 v-3 A1.5 1.5 0 0 1 5.5 14 zM15.5 14 h3 a1.5 1.5 0 0 1 1.5 1.5 v3 a1.5 1.5 0 0 1 -1.5 1.5 h-3 a1.5 1.5 0 0 1 -1.5 -1.5 v-3 a1.5 1.5 0 0 1 1.5 -1.5 z") }
    val Caja: ImageVector by lazy { icono("caja", "M4 9.2 h16 v3 H4 zM5.5 12.2 v7.3 a1 1 0 0 0 1 1 h11 a1 1 0 0 0 1 -1 v-7.3 M12 9.2 v11.3 M12 9.2 c-1.1 -3.4 -4.6 -4.2 -5 -2.2 -0.3 1.6 2.4 2.2 5 2.2 zM12 9.2 c1.1 -3.4 4.6 -4.2 5 -2.2 0.3 1.6 -2.4 2.2 -5 2.2 z") }
    val Billetera: ImageVector by lazy { icono("billetera", "M4 7.6 A2.6 2.6 0 0 1 6.6 5 H17 v2.6 M4 7.6 V17.4 A2.6 2.6 0 0 0 6.6 20 H20 V10.2 H6.6 A2.6 2.6 0 0 1 4 7.6 zM16.2 15.1 h1.3") }
    val Monedas: ImageVector by lazy { icono("monedas", "M12 9.6 c3.6 0 6.5 -1.1 6.5 -2.6 S15.6 4.4 12 4.4 5.5 5.5 5.5 7 s2.9 2.6 6.5 2.6 zM5.5 7 v5 c0 1.5 2.9 2.6 6.5 2.6 s6.5 -1.1 6.5 -2.6 V7 M5.5 12 v5 c0 1.5 2.9 2.6 6.5 2.6 s6.5 -1.1 6.5 -2.6 v-5") }
    val Grafico: ImageVector by lazy { icono("grafico", "M4 20 h16 M6.5 16.5 v-4 M10.8 16.5 V8.5 M15.2 16.5 v-6 M19.5 16.5 V5") }
    val Tendencia: ImageVector by lazy { icono("tendencia", "M3.5 16.5 9 11 l4 4 7.5 -7.5 M15 7.5 h5.5 V13") }
    val Recibo: ImageVector by lazy { icono("recibo", "M6 3.5 h12 v17 l-2 -1.4 -2 1.4 -2 -1.4 -2 1.4 -2 -1.4 -2 1.4 zM9 8.2 h6 M9 11.7 h6 M9 15.2 h3.8") }
    val Ajustes: ImageVector by lazy { icono("ajustes", "M4 7 h9 M17 7 h3 M4 17 h3 M11 17 h9 M15 9 a2 2 0 1 0 0 -4 2 2 0 0 0 0 4 zM9 19 a2 2 0 1 0 0 -4 2 2 0 0 0 0 4 z") }
    val Escudo: ImageVector by lazy { icono("escudo", "M12 3.6 5.2 6.2 v5.1 c0 4.4 2.9 7.6 6.8 9.1 3.9 -1.5 6.8 -4.7 6.8 -9.1 V6.2 zM12 12.3 a2.2 2.2 0 1 0 0 -4.4 2.2 2.2 0 0 0 0 4.4 zM8.7 16.3 c0.8 -1.6 1.9 -2.4 3.3 -2.4 s2.5 0.8 3.3 2.4") }
    val Nube: ImageVector by lazy { icono("nube", "M7.2 18.5 a4.4 4.4 0 0 1 -0.6 -8.8 5.7 5.7 0 0 1 11 0.6 4.1 4.1 0 0 1 -0.4 8.2 zM12 10.8 v5.4 M9.8 13 12 10.8 l2.2 2.2") }
    val Registro: ImageVector by lazy { icono("registro", "M8.6 4.6 H7 A1.5 1.5 0 0 0 5.5 6.1 v12.9 A1.5 1.5 0 0 0 7 20.5 h10 a1.5 1.5 0 0 0 1.5 -1.5 V6.1 A1.5 1.5 0 0 0 17 4.6 h-1.6 M9.2 3.5 h5.6 v2.6 H9.2 zM9 10.2 h6 M9 13.6 h6 M9 17 h3.6") }
    val Etiqueta: ImageVector by lazy { icono("etiqueta", "M3.6 12.3 V4.6 a1 1 0 0 1 1 -1 h7.7 l8.2 8.2 a1.4 1.4 0 0 1 0 2 l-6.7 6.7 a1.4 1.4 0 0 1 -2 0 zM8.1 9.1 a1 1 0 1 0 0 -2 1 1 0 0 0 0 2 z") }
    val Paquete: ImageVector by lazy { icono("paquete", "M3.6 7.9 12 4 l8.4 3.9 v8.2 L12 20 l-8.4 -3.9 zM3.6 7.9 12 11.8 l8.4 -3.9 M12 11.8 V20 M7.8 6 16.2 9.9") }
    val Corona: ImageVector by lazy { icono("corona", "M4.5 17.8 h15 M4.5 17.8 3.5 8.2 l4.8 3.6 L12 5.6 l3.7 6.2 4.8 -3.6 -1 9.6") }
    val Diamante: ImageVector by lazy { icono("diamante", "M6.6 4.2 h10.8 l3.6 4.9 -9 10.8 -9 -10.8 zM3 9.1 h18 M9.6 4.2 8.1 9.1 12 19.9 l3.9 -10.8 -1.5 -4.9") }
    val Buscar: ImageVector by lazy { icono("buscar", "M10.8 17.4 a6.6 6.6 0 1 0 0 -13.2 6.6 6.6 0 0 0 0 13.2 zM20 20 l-4.5 -4.5") }
    val Agregar: ImageVector by lazy { icono("agregar", "M12 5 v14 M5 12 h14") }
    val Menos: ImageVector by lazy { icono("menos", "M5 12 h14") }
    val Atras: ImageVector by lazy { icono("atras", "M14.8 5.2 8 12 l6.8 6.8") }
    val Adelante: ImageVector by lazy { icono("adelante", "M9.2 5.2 16 12 l-6.8 6.8") }
    val Cerrar: ImageVector by lazy { icono("cerrar", "M6.5 6.5 l11 11 M17.5 6.5 l-11 11") }
    val Check: ImageVector by lazy { icono("check", "M5 12.6 l4.4 4.4 L19 7.4") }
    val Editar: ImageVector by lazy { icono("editar", "M4.5 19.5 h3.8 L18.9 8.9 a2.7 2.7 0 0 0 -3.8 -3.8 L4.5 15.7 zM13.6 6.6 l3.8 3.8") }
    val Borrar: ImageVector by lazy { icono("borrar", "M4.5 6.6 h15 M9.6 6.6 V4.5 h4.8 v2.1 M6.6 6.6 l0.8 12.5 a1.5 1.5 0 0 0 1.5 1.4 h6.2 a1.5 1.5 0 0 0 1.5 -1.4 l0.8 -12.5 M10.2 10.6 v5.9 M13.8 10.6 v5.9") }
    val Mensaje: ImageVector by lazy { icono("mensaje", "M5.4 18.8 6.3 15 A7.4 7.4 0 1 1 9 17.9 zM9 11.6 h0.01 M12 11.6 h0.01 M15 11.6 h0.01") }
    val Camara: ImageVector by lazy { icono("camara", "M4 8.6 A1.6 1.6 0 0 1 5.6 7 h2.2 l1.5 -2.1 h5.4 L16.2 7 h2.2 A1.6 1.6 0 0 1 20 8.6 v9.1 a1.6 1.6 0 0 1 -1.6 1.6 H5.6 A1.6 1.6 0 0 1 4 17.7 zM12 16.3 a3.1 3.1 0 1 0 0 -6.2 3.1 3.1 0 0 0 0 6.2 z") }
    val Calendario: ImageVector by lazy { icono("calendario", "M5.5 6.2 h13 a1 1 0 0 1 1 1 v11.8 a1 1 0 0 1 -1 1 h-13 a1 1 0 0 1 -1 -1 V7.2 a1 1 0 0 1 1 -1 zM4.5 10.2 h15 M8.5 4 v4 M15.5 4 v4") }
    val Candado: ImageVector by lazy { icono("candado", "M6.6 10.8 h10.8 a1 1 0 0 1 1 1 v7.7 a1 1 0 0 1 -1 1 H6.6 a1 1 0 0 1 -1 -1 v-7.7 a1 1 0 0 1 1 -1 zM8.8 10.8 V8.3 a3.2 3.2 0 0 1 6.4 0 v2.5 M12 14.6 v2.2") }
    val Salir: ImageVector by lazy { icono("salir", "M13.6 4.5 h4.4 a1.5 1.5 0 0 1 1.5 1.5 v12 a1.5 1.5 0 0 1 -1.5 1.5 h-4.4 M9.6 8 5.6 12 l4 4 M5.8 12 h9") }
    val Alerta: ImageVector by lazy { icono("alerta", "M10.7 5.1 3.5 17.7 A1.5 1.5 0 0 0 4.8 20 h14.4 a1.5 1.5 0 0 0 1.3 -2.3 L13.3 5.1 a1.5 1.5 0 0 0 -2.6 0 zM12 9.8 v4.4 M12 17 h0.01") }
    val Telefono: ImageVector by lazy { icono("telefono", "M8.1 4.5 5.6 5.4 c-0.8 0.3 -1.2 1.2 -1 2 1.6 6 6 10.4 12 12 0.8 0.2 1.7 -0.2 2 -1 l0.9 -2.5 a1.2 1.2 0 0 0 -0.6 -1.5 l-2.8 -1.2 a1.2 1.2 0 0 0 -1.4 0.3 l-1 1.2 a10 10 0 0 1 -4.3 -4.3 l1.2 -1 a1.2 1.2 0 0 0 0.3 -1.4 L9.6 5.1 a1.2 1.2 0 0 0 -1.5 -0.6 z") }
    val Compartir: ImageVector by lazy { icono("compartir", "M17.5 8.2 a2.6 2.6 0 1 0 0 -5.2 2.6 2.6 0 0 0 0 5.2 zM6.5 14.6 a2.6 2.6 0 1 0 0 -5.2 2.6 2.6 0 0 0 0 5.2 zM17.5 21 a2.6 2.6 0 1 0 0 -5.2 2.6 2.6 0 0 0 0 5.2 zM8.8 10.7 l6.4 -3.4 M8.8 13.3 l6.4 3.4") }
    val Reloj: ImageVector by lazy { icono("reloj", "M12 20.5 a8.5 8.5 0 1 0 0 -17 8.5 8.5 0 0 0 0 17 zM12 7.5 V12 l3 2") }
    val Opciones: ImageVector by lazy { icono("opciones", "M12 6.4 a1.15 1.15 0 1 0 0 -2.3 1.15 1.15 0 0 0 0 2.3 zM12 13.15 a1.15 1.15 0 1 0 0 -2.3 1.15 1.15 0 0 0 0 2.3 zM12 19.9 a1.15 1.15 0 1 0 0 -2.3 1.15 1.15 0 0 0 0 2.3 z") }
    val Abajo: ImageVector by lazy { icono("abajo", "M5.2 9.2 12 16 l6.8 -6.8") }
    val Imagen: ImageVector by lazy { icono("imagen", "M5.5 4.5 h13 a1.5 1.5 0 0 1 1.5 1.5 v12 a1.5 1.5 0 0 1 -1.5 1.5 h-13 A1.5 1.5 0 0 1 4 18 V6 a1.5 1.5 0 0 1 1.5 -1.5 zM4 16 l4.5 -4.5 3.5 3.5 2.5 -2.5 L20 18 M15.5 9.6 a1.6 1.6 0 1 0 0 -3.2 1.6 1.6 0 0 0 0 3.2 z") }
    val Ojo: ImageVector by lazy { icono("ojo", "M2.8 12 S6.2 5.8 12 5.8 21.2 12 21.2 12 17.8 18.2 12 18.2 2.8 12 2.8 12 zM12 14.8 a2.8 2.8 0 1 0 0 -5.6 2.8 2.8 0 0 0 0 5.6 z") }

    private fun icono(nombre: String, trazos: String): ImageVector = ImageVector.Builder(
        name = "Shalom.$nombre",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(trazos),
        fill = null,
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
}
