package com.shalomstore.app.data.local.entidades

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shalomstore.app.core.modelo.EstadoEntrega
import com.shalomstore.app.core.modelo.EstadoItem
import com.shalomstore.app.core.modelo.EstadoTransmision
import com.shalomstore.app.core.modelo.MetodoPago
import com.shalomstore.app.core.modelo.TipoEntrega
import com.shalomstore.app.core.modelo.TipoPago

/** Cada live de TikTok. */
@Entity(tableName = "transmisiones", indices = [Index(value = ["inicio"])])
data class TransmisionEntity(
    @PrimaryKey val id: String,
    val titulo: String,
    val inicio: Long,
    val fin: Long? = null,
    val estado: EstadoTransmision = EstadoTransmision.EN_VIVO,
    val notas: String? = null,
    @Embedded val sync: SyncMeta,
)

/**
 * Una prenda dentro de la caja de un cliente. Se acumulan entre transmisiones hasta la entrega.
 * Total de la línea = cantidad × precioUnitario − descuento.
 */
@Entity(
    tableName = "items_caja",
    indices = [
        Index(value = ["clienteId"]),
        Index(value = ["numeroCaja"]),
        Index(value = ["transmisionId"]),
        Index(value = ["varianteId"]),
        Index(value = ["entregaId"]),
        Index(value = ["estado"]),
    ],
)
data class ItemCajaEntity(
    @PrimaryKey val id: String,
    val clienteId: String,
    /** Copia del número de caja (es permanente, así que nunca queda desactualizada). */
    val numeroCaja: Int,
    val productoId: String? = null,
    /** Puede ser null para una prenda suelta que no está cargada en el inventario. */
    val varianteId: String? = null,
    /** Descripción congelada al apartar: "Remera oversize · M · Negro". */
    val descripcion: String,
    val cantidad: Int = 1,
    /** Precio por unidad en centavos, congelado al momento de apartar. */
    val precioUnitario: Long,
    /** Descuento total de la línea, en centavos. */
    val descuento: Long = 0,
    val transmisionId: String? = null,
    val estado: EstadoItem = EstadoItem.APARTADO,
    val entregaId: String? = null,
    val fechaApartado: Long,
    val fechaCierre: Long? = null,
    /** Motivo de cancelación o devolución. */
    val motivo: String? = null,
    @Embedded val sync: SyncMeta,
)

/** Pagos y reintegros de un cliente. No se borran: se anulan con motivo. */
@Entity(tableName = "pagos", indices = [Index(value = ["clienteId"]), Index(value = ["fecha"])])
data class PagoEntity(
    @PrimaryKey val id: String,
    val clienteId: String,
    val numeroCaja: Int,
    val tipo: TipoPago = TipoPago.PAGO,
    /** Centavos, siempre positivo: el tipo dice si resta o suma deuda. */
    val monto: Long,
    val metodo: MetodoPago,
    val fecha: Long,
    /** Número de operación de la transferencia o de Mercado Pago. */
    val referencia: String? = null,
    val comprobanteFotoId: String? = null,
    val nota: String? = null,
    val anulado: Boolean = false,
    val motivoAnulacion: String? = null,
    @Embedded val sync: SyncMeta,
)

/** Entrega o envío de la caja de un cliente. */
@Entity(tableName = "entregas", indices = [Index(value = ["clienteId"]), Index(value = ["fecha"])])
data class EntregaEntity(
    @PrimaryKey val id: String,
    val clienteId: String,
    val numeroCaja: Int,
    val fecha: Long,
    val tipo: TipoEntrega,
    /** Lo que se le cobra al cliente por el envío, en centavos. */
    val costoEnvio: Long = 0,
    val empresa: String? = null,
    val codigoSeguimiento: String? = null,
    val direccion: String? = null,
    val estado: EstadoEntrega = EstadoEntrega.PREPARANDO,
    val nota: String? = null,
    @Embedded val sync: SyncMeta,
)
