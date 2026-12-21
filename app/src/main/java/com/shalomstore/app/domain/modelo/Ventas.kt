package com.shalomstore.app.domain.modelo

import com.shalomstore.app.core.modelo.EstadoEntrega
import com.shalomstore.app.core.modelo.EstadoItem
import com.shalomstore.app.core.modelo.EstadoTransmision
import com.shalomstore.app.core.modelo.MetodoPago
import com.shalomstore.app.core.modelo.TipoEntrega
import com.shalomstore.app.core.modelo.TipoPago

data class TransmisionResumen(
    val id: String,
    val titulo: String,
    val inicio: Long,
    val fin: Long?,
    val estado: EstadoTransmision,
    val prendas: Int,
    /** Centavos. */
    val total: Long,
    val clientes: Int,
)

/** Una prenda en la caja de un cliente, con los datos para mostrarla. */
data class ItemCajaVista(
    val id: String,
    val clienteId: String,
    val numeroCaja: Int,
    val clienteNombre: String,
    val descripcion: String,
    val cantidad: Int,
    val precioUnitario: Long,
    val descuento: Long,
    val estado: EstadoItem,
    val transmisionId: String?,
    val transmisionTitulo: String?,
    val entregaId: String?,
    val fechaApartado: Long,
    val fechaCierre: Long?,
    val varianteId: String?,
    val productoId: String?,
    val motivo: String?,
    /** Foto de la prenda (la del inventario); null en las prendas sueltas o sin foto. */
    val fotoRuta: String? = null,
) {
    /** Total de la línea en centavos. */
    fun total(): Long = cantidad * precioUnitario - descuento

    /** true si la prenda suma en la cuenta: apartada o entregada (no cancelada ni devuelta). */
    fun vigente(): Boolean = estado == EstadoItem.APARTADO || estado == EstadoItem.ENTREGADO
}

/** Cliente con prendas apartadas esperando entrega. */
data class CajaAbierta(
    val clienteId: String,
    val numeroCaja: Int,
    val nombre: String,
    val usuarioTiktok: String?,
    val telefono: String?,
    val fotoRuta: String?,
    val prendas: Int,
    val totalApartado: Long,
    val saldo: Long,
    val primerApartado: Long,
)

/** Pedido de apartar una prenda (desde el Modo Live o la ficha del cliente). */
data class SolicitudApartado(
    val clienteId: String,
    val productoId: String?,
    val varianteId: String?,
    val descripcion: String,
    val cantidad: Int,
    /** Centavos. */
    val precioUnitario: Long,
    val descuento: Long = 0,
    val transmisionId: String?,
    /** true = apartar aunque el sistema diga que no hay stock. */
    val forzarSinStock: Boolean = false,
)

data class PagoVista(
    val id: String,
    val clienteId: String,
    val tipo: TipoPago,
    val monto: Long,
    val metodo: MetodoPago,
    val fecha: Long,
    val referencia: String?,
    val nota: String?,
    val anulado: Boolean,
    val motivoAnulacion: String?,
)

data class EntregaVista(
    val id: String,
    val clienteId: String,
    val fecha: Long,
    val tipo: TipoEntrega,
    val costoEnvio: Long,
    val empresa: String?,
    val codigoSeguimiento: String?,
    val direccion: String?,
    val estado: EstadoEntrega,
    val nota: String?,
    val prendas: Int,
    val totalPrendas: Long,
)

data class Deudor(
    val clienteId: String,
    val numeroCaja: Int,
    val nombre: String,
    val usuarioTiktok: String?,
    val telefono: String?,
    val fotoRuta: String?,
    val saldo: Long,
)

/** Datos de una entrega o envío. */
data class DatosEntrega(
    val tipo: TipoEntrega,
    /** Lo que se le cobra al cliente por el envío, en centavos. */
    val costoEnvio: Long = 0,
    val empresa: String = "",
    val codigoSeguimiento: String = "",
    val direccion: String = "",
    val nota: String = "",
)
