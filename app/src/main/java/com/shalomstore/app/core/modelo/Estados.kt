package com.shalomstore.app.core.modelo

// Todos estos valores se guardan por NOMBRE en la base de datos: no renombrar constantes existentes.

enum class EstadoCliente { ACTIVO, BLOQUEADO }

/**
 * Estado de una prenda dentro de la caja de un cliente.
 * Solo avanza: APARTADO → ENTREGADO o CANCELADO; ENTREGADO → DEVUELTO.
 */
enum class EstadoItem(val nivel: Int, val etiqueta: String) {
    APARTADO(0, "Apartada"),
    ENTREGADO(1, "Entregada"),
    CANCELADO(1, "Cancelada"),
    DEVUELTO(2, "Devuelta");

    companion object {
        /**
         * Si dos celulares cambiaron el estado de la misma prenda sin conexión, gana el más avanzado.
         * Devuelve null cuando no se puede decidir solo (uno la entregó y otro la canceló):
         * en ese caso la revisa una persona.
         */
        fun resolverConflicto(a: EstadoItem, b: EstadoItem): EstadoItem? = when {
            a == b -> a
            a.nivel > b.nivel -> a
            b.nivel > a.nivel -> b
            else -> null
        }
    }
}

/** PAGO resta deuda; REINTEGRO es plata que se le devuelve al cliente. */
enum class TipoPago(val etiqueta: String) { PAGO("Pago"), REINTEGRO("Reintegro") }

enum class MetodoPago(val etiqueta: String) {
    EFECTIVO("Efectivo"),
    TRANSFERENCIA("Transferencia"),
    MERCADO_PAGO("Mercado Pago"),
    TARJETA("Tarjeta"),
    OTRO("Otro"),
}

/** Motivo de cada movimiento de stock. */
enum class TipoMovimiento(val etiqueta: String) {
    INGRESO("Ingreso"),
    APARTADO("Apartado"),
    CANCELACION("Cancelación"),
    DEVOLUCION("Devolución"),
    AJUSTE("Ajuste"),
    COMPENSACION("Compensación"),
}

enum class TipoEntrega(val etiqueta: String) {
    RETIRO("Retira"),
    ENVIO("Envío"),
    PUNTO_DE_ENCUENTRO("Punto de encuentro"),
}

enum class EstadoEntrega(val etiqueta: String) {
    PREPARANDO("Preparando"),
    DESPACHADA("Despachada"),
    ENTREGADA("Entregada"),
}

enum class EstadoTransmision { EN_VIVO, FINALIZADA }

enum class CategoriaGasto(val etiqueta: String) {
    ENVIOS("Envíos"),
    PUBLICIDAD("Publicidad"),
    PACKAGING("Bolsas y packaging"),
    SERVICIOS("Servicios"),
    SUELDOS("Sueldos"),
    ALQUILER("Alquiler"),
    IMPUESTOS("Impuestos"),
    COMISIONES("Comisiones (Mercado Pago, etc.)"),
    OTROS("Otros"),
}

enum class TipoFoto { CLIENTE, PRODUCTO, COMPROBANTE }
