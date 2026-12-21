package com.shalomstore.app.domain.modelo

import com.shalomstore.app.core.modelo.EstadoCliente

/** Filtros de la lista de clientes. */
enum class FiltroClientes(val etiqueta: String) {
    TODOS("Todos"),
    DEBEN("Deben"),
    CAJA_ABIERTA("Caja abierta"),
    BLOQUEADOS("Bloqueados"),
}

/** Cómo compra un cliente, sin contar lo cancelado ni lo devuelto. */
data class ResumenCompras(
    /** Prendas apartadas o entregadas. */
    val prendas: Int = 0,
    /** Centavos. */
    val total: Long = 0,
    /** En cuántos lives distintos compró. */
    val lives: Int = 0,
    val ultimaCompra: Long? = null,
)

/** Un momento del historial del cliente. */
sealed interface EntradaHistorial {
    val fecha: Long

    /** Lo que compró en un live (o un mismo día fuera del live), con el estado de hoy de cada prenda. */
    data class Compra(
        /** Cuándo apartó la primera prenda de esa compra. */
        override val fecha: Long,
        val transmisionId: String?,
        val transmisionTitulo: String?,
        val items: List<ItemCajaVista>,
    ) : EntradaHistorial {
        /** Prendas que siguen sumando (sin canceladas ni devueltas). */
        val prendas: Int get() = items.filter { it.vigente() }.sumOf { it.cantidad }

        /** Centavos, sin canceladas ni devueltas. */
        val total: Long get() = items.filter { it.vigente() }.sumOf { it.total() }
    }

    /** Una entrega en mano, un envío o un punto de encuentro. */
    data class Entrega(val entrega: EntregaVista) : EntradaHistorial {
        override val fecha: Long get() = entrega.fecha
    }
}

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
