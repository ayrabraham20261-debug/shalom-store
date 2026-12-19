package com.shalomstore.app.data.local.entidades

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shalomstore.app.core.modelo.CategoriaGasto
import com.shalomstore.app.core.modelo.MetodoPago

/**
 * Gastos del negocio. La compra de ropa NO va acá: es inventario (ingresos_stock)
 * y se convierte en costo recién cuando la prenda se vende.
 */
@Entity(tableName = "gastos", indices = [Index(value = ["fecha"]), Index(value = ["categoria"])])
data class GastoEntity(
    @PrimaryKey val id: String,
    val fecha: Long,
    val categoria: CategoriaGasto,
    val descripcion: String,
    /** Centavos. */
    val monto: Long,
    val metodo: MetodoPago,
    val comprobanteFotoId: String? = null,
    @Embedded val sync: SyncMeta,
)
