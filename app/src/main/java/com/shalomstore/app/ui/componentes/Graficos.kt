package com.shalomstore.app.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.Fuentes
import com.shalomstore.app.ui.tema.Paleta
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

// ---------------------------------------------------------------------------------------------
// Gráficos de SHALOM STORE: marcas finas en oro sobre negro, grilla casi invisible,
// una sola serie por gráfico y el valor elegido escrito arriba (se toca para ver otro).
// ---------------------------------------------------------------------------------------------

/** Línea de tendencia dorada (por ejemplo, las ventas de los últimos 7 días) con un velo suave debajo. */
@Composable
fun LineaTendencia(valores: List<Long>, modifier: Modifier = Modifier, descripcion: String = "") {
    val avance = remember { Animatable(0f) }
    LaunchedEffect(valores) {
        avance.snapTo(0f)
        avance.animateTo(1f, tween(1_100, easing = FastOutSlowInEasing))
    }
    Canvas(modifier = modifier.semantics { if (descripcion.isNotEmpty()) contentDescription = descripcion }) {
        if (valores.size < 2) return@Canvas
        val maximo = max(valores.max(), 1L).toFloat()
        val margen = 6.dp.toPx()
        val ancho = size.width - margen * 2
        val alto = size.height - margen * 2
        val puntos = valores.mapIndexed { i, valor ->
            Offset(margen + ancho * i / (valores.size - 1), margen + alto * (1f - valor.coerceAtLeast(0) / maximo))
        }
        val linea = Path().apply {
            moveTo(puntos[0].x, puntos[0].y)
            for (i in 1 until puntos.size) {
                val a = puntos[i - 1]
                val b = puntos[i]
                val medio = (a.x + b.x) / 2f
                cubicTo(medio, a.y, medio, b.y, b.x, b.y)
            }
        }
        val area = Path().apply {
            addPath(linea)
            lineTo(puntos.last().x, size.height)
            lineTo(puntos.first().x, size.height)
            close()
        }
        clipRect(right = size.width * avance.value) {
            drawPath(area, Brush.verticalGradient(listOf(Paleta.Oro.copy(alpha = 0.20f), Color.Transparent)))
            drawPath(
                linea,
                Brush.horizontalGradient(listOf(Paleta.OroOscuro, Paleta.Oro, Paleta.Champagne)),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        if (avance.value > 0.97f) {
            val fin = puntos.last()
            drawCircle(Paleta.Negro, radius = 6.dp.toPx(), center = fin)
            drawCircle(Paleta.Champagne, radius = 4.dp.toPx(), center = fin)
        }
    }
}

/** Un valor "redondo" para el tope del eje (1, 2, 5, 10, 20, 50…). */
private fun topeRedondo(valor: Long): Long {
    if (valor <= 0) return 1
    val potencia = 10.0.pow(floor(log10(valor.toDouble())))
    val base = valor / potencia
    val paso = when {
        base <= 1 -> 1.0
        base <= 2 -> 2.0
        base <= 5 -> 5.0
        else -> 10.0
    }
    return (paso * potencia).toLong()
}

/**
 * Columnas de ventas (una por hora, día o mes). Se toca una columna para ver su valor;
 * la elegida se pinta en oro y las demás en un dorado apagado.
 */
@Composable
fun ColumnasVentas(
    valores: List<Long>,
    etiquetas: List<String>,
    detalle: (Int) -> String,
    formatoValor: (Long) -> String,
    formatoEje: (Long) -> String,
    modifier: Modifier = Modifier,
    altoGrafico: Dp = 170.dp,
) {
    val medidor = rememberTextMeasurer()
    val ultimoConVentas = valores.indexOfLast { it > 0 }.takeIf { it >= 0 } ?: (valores.size - 1)
    var elegido by remember(valores) { mutableIntStateOf(ultimoConVentas) }
    val crecer = remember { Animatable(0f) }
    LaunchedEffect(valores) {
        crecer.snapTo(0f)
        crecer.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val estiloEje = TextStyle(fontFamily = Fuentes.Outfit, fontSize = 10.sp, color = Paleta.TextoTenue)
    val estiloValor = Estilos.cifraChica.copy(color = Paleta.Marfil, fontSize = 17.sp)
    val estiloDetalle = Estilos.rotulo.copy(fontSize = 9.sp, letterSpacing = 1.4.sp, color = Paleta.TextoSecundario)
    val total = valores.sum()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(altoGrafico + 64.dp)
            .semantics { contentDescription = "Gráfico de ventas: total ${formatoValor(total)}" }
            .pointerInput(valores) {
                detectTapGestures { toque ->
                    if (valores.isEmpty()) return@detectTapGestures
                    val ejeAncho = 44.dp.toPx()
                    val franja = (size.width - ejeAncho) / valores.size
                    elegido = ((toque.x - ejeAncho) / franja).toInt().coerceIn(0, valores.size - 1)
                }
            },
    ) {
        if (valores.isEmpty()) return@Canvas
        val ejeAncho = 44.dp.toPx()
        val arriba = 40.dp.toPx()
        val altoPlot = altoGrafico.toPx()
        val base = arriba + altoPlot
        val franja = (size.width - ejeAncho) / valores.size
        val anchoBarra = (franja - 2.dp.toPx()).coerceIn(2.dp.toPx(), 24.dp.toPx())
        val tope = topeRedondo(valores.max())

        // Grilla: tres líneas finas y sus montos a la izquierda.
        for (paso in 0..2) {
            val y = base - altoPlot * paso / 2f
            drawLine(Paleta.BordeSuave, Offset(ejeAncho, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            if (paso > 0) {
                val texto = medidor.measure(formatoEje(tope * paso / 2), estiloEje)
                drawText(texto, topLeft = Offset(0f, y - texto.size.height / 2f))
            }
        }

        // Columnas: crecen desde la base, punta redondeada de 4 dp.
        valores.forEachIndexed { i, valor ->
            if (valor <= 0) return@forEachIndexed
            val alto = altoPlot * (valor.toFloat() / tope) * crecer.value
            val x = ejeAncho + franja * i + (franja - anchoBarra) / 2f
            val radio = minOf(4.dp.toPx(), anchoBarra / 2f, alto)
            val forma = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = x, top = base - alto, right = x + anchoBarra, bottom = base,
                        topLeftCornerRadius = CornerRadius(radio), topRightCornerRadius = CornerRadius(radio),
                        bottomRightCornerRadius = CornerRadius.Zero, bottomLeftCornerRadius = CornerRadius.Zero,
                    ),
                )
            }
            if (i == elegido) {
                drawPath(forma, Brush.verticalGradient(listOf(Paleta.Champagne, Paleta.Oro, Paleta.OroOscuro), startY = base - alto, endY = base))
            } else {
                drawPath(forma, Paleta.Bronce.copy(alpha = 0.42f))
            }
        }

        // Etiquetas de abajo: todas si entran; si no, una cada tanto (y siempre la elegida).
        val cada = ceil(valores.size / 8f).toInt().coerceAtLeast(1)
        etiquetas.forEachIndexed { i, etiqueta ->
            if (i % cada != 0 && i != elegido) return@forEachIndexed
            if (i != elegido && kotlin.math.abs(i - elegido) < cada && i % cada == 0 && elegido % cada != 0) return@forEachIndexed
            val texto = medidor.measure(
                etiqueta,
                estiloEje.copy(color = if (i == elegido) Paleta.Champagne else Paleta.TextoTenue),
            )
            val centro = ejeAncho + franja * i + franja / 2f
            val x = (centro - texto.size.width / 2f).coerceIn(ejeAncho, size.width - texto.size.width)
            drawText(texto, topLeft = Offset(x, base + 6.dp.toPx()))
        }

        // Arriba: el valor de la columna elegida, como un cartelito.
        if (elegido in valores.indices) {
            val valorTexto = medidor.measure(formatoValor(valores[elegido]), estiloValor)
            val detalleTexto = medidor.measure(detalle(elegido), estiloDetalle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val centro = ejeAncho + franja * elegido + franja / 2f
            val ancho = max(valorTexto.size.width, detalleTexto.size.width)
            val x = (centro - ancho / 2f).coerceIn(ejeAncho, size.width - ancho)
            drawText(detalleTexto, topLeft = Offset(x + (ancho - detalleTexto.size.width) / 2f, 0f))
            drawText(valorTexto, topLeft = Offset(x + (ancho - valorTexto.size.width) / 2f, detalleTexto.size.height.toFloat()))
            val tope2 = arriba - 4.dp.toPx()
            val altoBarra = altoPlot * (valores[elegido].toFloat() / tope) * crecer.value
            guia(Offset(centro, tope2), Offset(centro, base - altoBarra - 3.dp.toPx()))
        }
    }
}

private fun DrawScope.guia(desde: Offset, hasta: Offset) {
    if (hasta.y <= desde.y) return
    drawLine(
        Brush.verticalGradient(listOf(Paleta.Oro.copy(alpha = 0.55f), Paleta.Oro.copy(alpha = 0.05f)), startY = desde.y, endY = hasta.y),
        desde,
        hasta,
        strokeWidth = 1.dp.toPx(),
    )
}

/** Una fila de un ranking: nombre y monto arriba, barra dorada fina abajo (largo = parte del mayor). */
data class FilaRanking(val nombre: String, val valor: Long, val detalle: String? = null)

/**
 * Barras horizontales ordenadas de mayor a menor (gastos por categoría, prendas más vendidas).
 * Mejor que una torta para comparar partes: todas arrancan de la misma línea.
 */
@Composable
fun BarrasRanking(filas: List<FilaRanking>, formato: (Long) -> String, modifier: Modifier = Modifier, referencia: Long? = null) {
    val maximo = max(referencia ?: filas.maxOfOrNull { it.valor } ?: 1L, 1L).toFloat()
    var mostrar by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { mostrar = true }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        filas.forEachIndexed { i, fila ->
            val fraccion by animateFloatAsState(
                targetValue = if (mostrar) (fila.valor.coerceAtLeast(0) / maximo).coerceAtMost(1f) else 0f,
                animationSpec = tween(800, delayMillis = i * 70, easing = FastOutSlowInEasing),
                label = "ranking",
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fila.nombre,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Paleta.Marfil,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (fila.detalle != null) {
                            Text(fila.detalle, style = MaterialTheme.typography.bodySmall, color = Paleta.TextoTenue, maxLines = 1)
                        }
                    }
                    Text(text = formato(fila.valor), style = Estilos.cifraChica.copy(fontSize = 16.sp), color = Paleta.Marfil)
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(6.dp)) {
                    val radio = CornerRadius(size.height / 2f)
                    drawRoundRect(Paleta.SuperficieMasAlta, cornerRadius = radio)
                    if (fraccion > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(Paleta.OroOscuro, Paleta.Oro, Paleta.Champagne), endX = size.width * fraccion),
                            size = Size(size.width * fraccion, size.height),
                            cornerRadius = radio,
                        )
                    }
                }
            }
        }
    }
}
