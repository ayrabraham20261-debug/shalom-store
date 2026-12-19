package com.shalomstore.app.domain.modelo

import com.shalomstore.app.core.modelo.EstadoCliente

/** Fila de la lista de clientes. */
data class ClienteResumen(
    val id: String,
    val numeroCaja: Int,
    val nombre: String,
    val apodo: String?,
    val usuarioTiktok: String?,
    val telefono: String?,
    val fotoRuta: String?,
    val estado: EstadoCliente,
    /** Centavos. Mayor a 0: debe. */
    val saldo: Long,
    val prendasEnCaja: Int,
)

/** Ficha completa del cliente. */
data class ClienteDetalle(
    val id: String,
    val numeroCaja: Int,
    val nombre: String,
    val apodo: String?,
    val usuarioTiktok: String?,
    val telefono: String?,
    val direccion: String?,
    val localidad: String?,
    val notas: String?,
    val fotoId: String?,
    val fotoRuta: String?,
    val estado: EstadoCliente,
    val creadoEn: Long,
)

data class SaldoCliente(
    val totalCargos: Long = 0,
    val totalPagado: Long = 0,
    /** Mayor a 0: debe. Menor a 0: tiene saldo a favor. */
    val saldo: Long = 0,
)

/** Lo que se completa en el formulario de cliente. */
data class DatosCliente(
    val nombre: String,
    val apodo: String = "",
    val usuarioTiktok: String = "",
    val telefono: String = "",
    val direccion: String = "",
    val localidad: String = "",
    val notas: String = "",
    val fotoId: String? = null,
)

data class ClienteCreado(val id: String, val numeroCaja: Int)
