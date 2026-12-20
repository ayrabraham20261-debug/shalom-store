package com.shalomstore.app.domain.modelo

import com.shalomstore.app.core.modelo.TipoMovimiento

data class Categoria(val id: String, val nombre: String)

/** Fila de la lista de prendas. */
data class ProductoResumen(
    val id: String,
    val codigo: String,
    val nombre: String,
    val categoriaId: String?,
    val categoriaNombre: String?,
    /** Centavos. */
    val precioVenta: Long,
    val fotoRuta: String?,
    val activo: Boolean,
    val stockTotal: Int,
    val variantes: Int,
    val variantesSinStock: Int,
    /** Talles a la venta, sin repetir (ordenados como en una tienda). */
    val talles: List<String> = emptyList(),
    /** Colores a la venta, sin repetir. */
    val colores: List<String> = emptyList(),
)

/** Cómo está el stock de una prenda, para avisarlo en la vidriera. */
enum class EstadoStock {
    /** Hay stock de todos sus talles y colores. */
    DISPONIBLE,

    /** Hay stock, pero algún talle o color se agotó. */
    INCOMPLETA,

    /** Quedan pocas unidades en total. */
    ULTIMAS,

    /** No queda ninguna. */
    AGOTADA,

    /** No se vende por ahora (no aparece en el Modo Live). */
    PAUSADA,
}

data class ProductoDetalle(
    val id: String,
    val codigo: String,
    val nombre: String,
    val categoriaId: String?,
    val categoriaNombre: String?,
    val descripcion: String?,
    val precioVenta: Long,
    val fotoId: String?,
    val fotoRuta: String?,
    val activo: Boolean,
)

/** Talle + color con su stock actual. */
data class VarianteConStock(
    val id: String,
    val productoId: String,
    val talle: String,
    val color: String,
    /** Precio especial en centavos (null = el del producto). */
    val precioVenta: Long?,
    val activo: Boolean,
    val stock: Int,
)

data class MovimientoVista(
    val id: String,
    val fecha: Long,
    val tipo: TipoMovimiento,
    val cantidad: Int,
    val talle: String,
    val color: String,
    val nota: String?,
)

/** Costos en centavos. Solo se muestran con el permiso VER_COSTOS_Y_GANANCIAS. */
data class CostoProducto(
    val costoReferencia: Long?,
    val costoPromedio: Long?,
)

/** Lo que se completa en el formulario de prenda. */
data class DatosProducto(
    val codigo: String,
    val nombre: String,
    val categoriaId: String?,
    val descripcion: String,
    /** Centavos. */
    val precioVenta: Long,
    /** Centavos. null = no se informa. */
    val costo: Long?,
    val fotoId: String?,
    val talles: List<String>,
    val colores: List<String>,
)

data class LineaIngreso(val varianteId: String, val cantidad: Int)
