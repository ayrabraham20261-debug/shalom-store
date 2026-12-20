package com.shalomstore.app.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shalomstore.app.core.util.ColoresDePrenda
import com.shalomstore.app.domain.modelo.EstadoStock
import com.shalomstore.app.domain.reglas.ReglasInventario
import com.shalomstore.app.ui.tema.Degradados
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.Paleta

// ---------------------------------------------------------------------------------------------
// Piezas de las prendas: etiqueta del código, puntos de color, talles y estado del stock
// ---------------------------------------------------------------------------------------------

/**
 * Código de la prenda como una etiqueta de ropa de diseñador: fondo negro translúcido,
 * filo dorado y un ojalito dorado a la izquierda.
 */
@Composable
fun EtiquetaCodigo(codigo: String, modifier: Modifier = Modifier, grande: Boolean = false) {
    val forma = RoundedCornerShape(if (grande) 10.dp else 8.dp)
    Row(
        modifier = modifier
            .clip(forma)
            .background(Paleta.Negro.copy(alpha = 0.74f))
            .border(1.dp, Degradados.oroHorizontal, forma)
            .padding(horizontal = if (grande) 10.dp else 8.dp, vertical = if (grande) 5.dp else 4.dp)
            .semantics { contentDescription = "Código $codigo" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(if (grande) 6.dp else 5.dp)
                .clip(CircleShape)
                .background(Degradados.oro),
        )
        Spacer(Modifier.width(if (grande) 7.dp else 6.dp))
        Text(
            text = codigo.uppercase(),
            style = Estilos.rotulo.copy(
                fontSize = if (grande) 12.sp else 10.sp,
                lineHeight = if (grande) 15.sp else 12.sp,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = Paleta.Champagne,
            maxLines = 1,
        )
    }
}

/** El color real de una prenda ("Bordó", "Gris melange"), o null si el nombre no es un color conocido. */
fun colorDePrenda(nombre: String): Color? = ColoresDePrenda.argb(nombre)?.let { Color(it) }

/** Punto con el color de la prenda. Si el color no se conoce, un aro vacío. */
@Composable
fun PuntoDeColor(nombre: String, modifier: Modifier = Modifier, tamano: Dp = 12.dp) {
    val color = colorDePrenda(nombre)
    Box(
        modifier = modifier
            .size(tamano)
            .clip(CircleShape)
            .then(if (color != null) Modifier.background(color) else Modifier)
            // Aro claro y fino: así también se ven los colores oscuros (negro, marino) sobre el fondo negro.
            .border(1.dp, if (color != null) Paleta.Marfil.copy(alpha = 0.3f) else Paleta.TextoTenue, CircleShape),
    )
}

/** Los colores de una prenda en puntitos; si son muchos, los primeros y "+N". Sin colores (o "Único"), nada. */
@Composable
fun PuntosDeColor(colores: List<String>, modifier: Modifier = Modifier, maximo: Int = 4, tamano: Dp = 11.dp) {
    val visibles = colores.filterNot(ReglasInventario::esUnico)
    if (visibles.isEmpty()) return
    Row(
        modifier = modifier.semantics { contentDescription = "Colores: " + visibles.joinToString(", ") },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        visibles.take(maximo).forEach { PuntoDeColor(it, tamano = tamano) }
        if (visibles.size > maximo) {
            Text(
                text = "+${visibles.size - maximo}",
                style = Estilos.rotulo.copy(fontSize = 10.sp, letterSpacing = 0.4.sp),
                color = Paleta.TextoSecundario,
            )
        }
    }
}

/** "S · M · L", "36 a 46" si son muchos, o "Talle único". */
fun textoTalles(talles: List<String>): String = when {
    talles.isEmpty() -> ""
    talles.all(ReglasInventario::esUnico) -> "Talle único"
    talles.size > 4 -> "${talles.first()} a ${talles.last()}"
    else -> talles.joinToString(" · ")
}

/** "Quedan 2", "Agotada", "Pausada"… y su color, para la vidriera y la ficha. */
fun textoEstadoStock(estado: EstadoStock, stockTotal: Int): String = when (estado) {
    EstadoStock.PAUSADA -> "Pausada"
    EstadoStock.AGOTADA -> "Agotada"
    EstadoStock.ULTIMAS -> if (stockTotal == 1) "Queda 1" else "Quedan $stockTotal"
    EstadoStock.INCOMPLETA, EstadoStock.DISPONIBLE -> "$stockTotal en stock"
}

fun colorEstadoStock(estado: EstadoStock): Color = when (estado) {
    EstadoStock.PAUSADA -> Paleta.TextoSecundario
    EstadoStock.AGOTADA -> Paleta.Coral
    EstadoStock.ULTIMAS, EstadoStock.INCOMPLETA -> Paleta.Ambar
    EstadoStock.DISPONIBLE -> Paleta.Champagne
}

/** Píldora con el estado del stock de una prenda. */
@Composable
fun PildoraStock(estado: EstadoStock, stockTotal: Int, modifier: Modifier = Modifier) {
    Pildora(
        texto = textoEstadoStock(estado, stockTotal),
        color = colorEstadoStock(estado),
        solida = true,
        modifier = modifier,
    )
}
