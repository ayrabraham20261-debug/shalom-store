package com.shalomstore.app.domain.reglas

import com.shalomstore.app.core.util.Textos
import com.shalomstore.app.domain.modelo.DatosProducto
import com.shalomstore.app.domain.modelo.EstadoStock
import com.shalomstore.app.domain.modelo.VarianteConStock

object ReglasInventario {

    const val UNICO = "Único"

    val TALLES_SUGERIDOS = listOf(UNICO, "XS", "S", "M", "L", "XL", "XXL", "XXXL", "36", "38", "40", "42", "44", "46")

    val COLORES_SUGERIDOS = listOf(
        "Negro", "Blanco", "Gris", "Beige", "Azul", "Celeste", "Rojo", "Rosa", "Verde", "Marrón", "Bordó", "Amarillo",
    )

    private val ordenLetras = listOf("XXS", "XS", "S", "M", "L", "XL", "XXL", "XXXL", "XXXXL")

    fun esUnico(texto: String): Boolean = Textos.normalizar(texto) == "unico"

    /** Para ordenar talles como se leen en una tienda: S, M, L, XL… y después los números. */
    fun ordenTalle(talle: String): Int {
        val limpio = talle.trim().uppercase()
        val numero = limpio.toIntOrNull()
        val posicion = ordenLetras.indexOf(limpio)
        return when {
            esUnico(talle) -> -1
            posicion >= 0 -> posicion
            numero != null -> 100 + numero
            else -> 10_000
        }
    }

    fun ordenar(variantes: List<VarianteConStock>): List<VarianteConStock> =
        variantes.sortedWith(compareBy({ ordenTalle(it.talle) }, { it.talle }, { Textos.normalizar(it.color) }))

    /** Los talles de una prenda, sin repetir, ordenados como en una tienda. */
    fun ordenarTalles(talles: List<String>): List<String> =
        limpiar(talles).sortedWith(compareBy({ ordenTalle(it) }, { it }))

    /** Con esta cantidad o menos en total, la vidriera avisa "Quedan pocas". */
    const val POCAS_UNIDADES = 2

    fun estadoStock(stockTotal: Int, variantesSinStock: Int, activo: Boolean): EstadoStock = when {
        !activo -> EstadoStock.PAUSADA
        stockTotal <= 0 -> EstadoStock.AGOTADA
        stockTotal <= POCAS_UNIDADES -> EstadoStock.ULTIMAS
        variantesSinStock > 0 -> EstadoStock.INCOMPLETA
        else -> EstadoStock.DISPONIBLE
    }

    /** Para el filtro "Poco stock": agotadas, con pocas unidades o con algún talle o color agotado (sin las pausadas). */
    fun tienePocoStock(estado: EstadoStock): Boolean =
        estado == EstadoStock.AGOTADA || estado == EstadoStock.ULTIMAS || estado == EstadoStock.INCOMPLETA

    private fun limpiar(lista: List<String>): List<String> =
        lista.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { Textos.normalizar(it) }

    /** Todas las combinaciones talle × color. Sin talles o sin colores se usa "Único". */
    fun combinaciones(talles: List<String>, colores: List<String>): List<Pair<String, String>> {
        val listaTalles = limpiar(talles).ifEmpty { listOf(UNICO) }
        val listaColores = limpiar(colores).ifEmpty { listOf(UNICO) }
        return listaTalles.flatMap { talle -> listaColores.map { color -> talle to color } }
    }

    fun validar(datos: DatosProducto): String? = when {
        datos.codigo.isBlank() -> "Escribí un código corto (ej.: R12)."
        datos.codigo.trim().length > 12 -> "El código es muy largo (máximo 12 caracteres)."
        datos.nombre.isBlank() -> "Escribí el nombre de la prenda."
        datos.precioVenta <= 0 -> "Escribí el precio de venta."
        datos.costo != null && datos.costo < 0 -> "El costo no puede ser negativo."
        combinaciones(datos.talles, datos.colores).size > 200 -> "Demasiadas combinaciones de talle y color (máximo 200)."
        else -> null
    }

    fun sugerirCodigo(cantidadProductos: Int): String = "P" + (cantidadProductos + 1).toString().padStart(3, '0')

    fun textoBusqueda(codigo: String, nombre: String): String = Textos.normalizar("$codigo $nombre")

    /** "Remera oversize · M · Negro" (sin repetir "Único"). */
    fun descripcion(nombre: String, talle: String, color: String): String =
        listOfNotNull(nombre, talle.takeUnless(::esUnico), color.takeUnless(::esUnico)).joinToString(" · ")

    /**
     * Separa la descripción guardada en la caja en el nombre y el resto, para mostrarlos en dos renglones:
     * "Remera oversize · M · Negro" → ("Remera oversize", "M · Negro"). Sin talle ni color, el resto es null.
     */
    fun partesDescripcion(descripcion: String): Pair<String, String?> {
        val partes = descripcion.split(" · ").map { it.trim() }.filter { it.isNotEmpty() }
        if (partes.isEmpty()) return descripcion.trim() to null
        return partes.first() to partes.drop(1).joinToString(" · ").ifEmpty { null }
    }

    /** "M · Negro", o "Única" si no tiene talle ni color. */
    fun textoVariante(talle: String, color: String): String =
        listOfNotNull(talle.takeUnless(::esUnico), color.takeUnless(::esUnico)).joinToString(" · ").ifEmpty { "Única" }

    /** Margen de ganancia sobre el precio, en porcentaje entero. */
    fun margen(precio: Long, costo: Long): Int? = if (precio <= 0) null else (((precio - costo) * 100) / precio).toInt()

    /** Si la prenda no se puede eliminar, el motivo para mostrarlo tal cual; null si se puede. */
    fun motivoParaNoEliminar(prendasApartadas: Int): String? = when {
        prendasApartadas == 1 -> "Tiene 1 prenda apartada en una caja. Entregala o cancelala antes de eliminarla."
        prendasApartadas > 1 -> "Tiene $prendasApartadas prendas apartadas en cajas. Entregalas o cancelalas antes de eliminarla."
        else -> null
    }

    /**
     * Al eliminar una prenda, cada talle/color con stock queda en cero con un ajuste
     * (así el historial de movimientos sigue cerrando). Devuelve id de variante → cantidad a sumar.
     */
    fun ajustesParaEliminar(stockPorVariante: Map<String, Int>): Map<String, Int> =
        stockPorVariante.filterValues { it != 0 }.mapValues { (_, stock) -> -stock }
}
