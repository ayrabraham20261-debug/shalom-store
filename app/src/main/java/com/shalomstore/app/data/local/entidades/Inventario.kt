package com.shalomstore.app.data.local.entidades

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shalomstore.app.core.modelo.TipoMovimiento

@Entity(tableName = "categorias")
data class CategoriaEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val orden: Int = 0,
    @Embedded val sync: SyncMeta,
)

/** La prenda. El stock va por variante (talle + color). */
@Entity(
    tableName = "productos",
    indices = [Index(value = ["codigo"]), Index(value = ["categoriaId"])],
)
data class ProductoEntity(
    @PrimaryKey val id: String,
    /** Código corto para cargar rápido en el live (ej.: "R12"). */
    val codigo: String,
    val nombre: String,
    val categoriaId: String? = null,
    val descripcion: String? = null,
    /** Precio de venta en centavos. */
    val precioVenta: Long,
    val fotoId: String? = null,
    val activo: Boolean = true,
    val textoBusqueda: String = "",
    @Embedded val sync: SyncMeta,
)

/** Combinación de talle y color. El stock NO se guarda acá: sale de movimientos_stock. */
@Entity(
    tableName = "variantes",
    indices = [Index(value = ["productoId"]), Index(value = ["codigoBarras"])],
)
data class VarianteEntity(
    /** Id fijo: Ids.variante(productoId, talle, color). */
    @PrimaryKey val id: String,
    val productoId: String,
    val talle: String,
    val color: String,
    val codigoBarras: String? = null,
    /** Precio especial para esta variante, en centavos (null = usa el del producto). */
    val precioVenta: Long? = null,
    val activo: Boolean = true,
    @Embedded val sync: SyncMeta,
)

/** Cada entrada o salida de stock. Solo se agregan filas (libro de movimientos). */
@Entity(
    tableName = "movimientos_stock",
    indices = [Index(value = ["varianteId"]), Index(value = ["referenciaId"]), Index(value = ["fecha"])],
)
data class MovimientoStockEntity(
    @PrimaryKey val id: String,
    val varianteId: String,
    val productoId: String,
    val tipo: TipoMovimiento,
    /** Positivo suma stock; negativo resta. */
    val cantidad: Int,
    /** Ítem de caja, ingreso o ajuste que originó el movimiento. */
    val referenciaId: String? = null,
    val nota: String? = null,
    val fecha: Long,
    @Embedded val sync: SyncMeta,
)

/** Compra de mercadería con su costo. PRIVADA: solo con permiso VER_COSTOS_Y_GANANCIAS. */
@Entity(
    tableName = "ingresos_stock",
    indices = [Index(value = ["varianteId"]), Index(value = ["loteId"]), Index(value = ["fecha"])],
)
data class IngresoStockEntity(
    @PrimaryKey val id: String,
    /** Agrupa los renglones de una misma compra. */
    val loteId: String,
    val fecha: Long,
    val proveedor: String? = null,
    val productoId: String,
    val varianteId: String,
    val cantidad: Int,
    /** Costo por unidad en centavos. */
    val costoUnitario: Long,
    val nota: String? = null,
    @Embedded val sync: SyncMeta,
)

/** Costo de referencia de un producto. PRIVADA (mismo permiso). */
@Entity(tableName = "costos_productos")
data class CostoProductoEntity(
    /** Mismo id que el producto. */
    @PrimaryKey val id: String,
    /** Centavos. */
    val costoUnitario: Long,
    @Embedded val sync: SyncMeta,
)
