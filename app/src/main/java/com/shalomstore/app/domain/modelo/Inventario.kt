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
)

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
