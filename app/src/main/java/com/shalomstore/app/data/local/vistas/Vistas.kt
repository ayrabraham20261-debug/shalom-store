package com.shalomstore.app.data.local.vistas

import androidx.room.DatabaseView

/** Stock actual de cada variante = suma de sus movimientos. */
@DatabaseView(
    viewName = "vista_stock_variantes",
    value = """
        SELECT v.id AS varianteId,
               v.productoId AS productoId,
               v.talle AS talle,
               v.color AS color,
               COALESCE((SELECT SUM(m.cantidad) FROM movimientos_stock m
                         WHERE m.varianteId = v.id AND m.deleted = 0), 0) AS stock
        FROM variantes v
        WHERE v.deleted = 0
    """,
)
data class VistaStockVariante(
    val varianteId: String,
    val productoId: String,
    val talle: String,
    val color: String,
    val stock: Int,
)

/**
 * Saldo de cada cliente, calculado siempre desde sus movimientos:
 * cargos (prendas apartadas o entregadas + envíos) − pagos + reintegros.
 */
@DatabaseView(
    viewName = "vista_saldo_clientes",
    value = """
        SELECT c.id AS clienteId,
               c.numeroCaja AS numeroCaja,
               c.nombre AS nombre,
               COALESCE((SELECT SUM(i.cantidad * i.precioUnitario - i.descuento) FROM items_caja i
                         WHERE i.clienteId = c.id AND i.deleted = 0
                           AND i.estado IN ('APARTADO', 'ENTREGADO')), 0)
             + COALESCE((SELECT SUM(e.costoEnvio) FROM entregas e
                         WHERE e.clienteId = c.id AND e.deleted = 0), 0) AS totalCargos,
               COALESCE((SELECT SUM(CASE WHEN p.tipo = 'REINTEGRO' THEN -p.monto ELSE p.monto END)
                         FROM pagos p
                         WHERE p.clienteId = c.id AND p.deleted = 0 AND p.anulado = 0), 0) AS totalPagado,
               COALESCE((SELECT SUM(i.cantidad * i.precioUnitario - i.descuento) FROM items_caja i
                         WHERE i.clienteId = c.id AND i.deleted = 0
                           AND i.estado IN ('APARTADO', 'ENTREGADO')), 0)
             + COALESCE((SELECT SUM(e.costoEnvio) FROM entregas e
                         WHERE e.clienteId = c.id AND e.deleted = 0), 0)
             - COALESCE((SELECT SUM(CASE WHEN p.tipo = 'REINTEGRO' THEN -p.monto ELSE p.monto END)
                         FROM pagos p
                         WHERE p.clienteId = c.id AND p.deleted = 0 AND p.anulado = 0), 0) AS saldo
        FROM clientes c
        WHERE c.deleted = 0
    """,
)
data class VistaSaldoCliente(
    val clienteId: String,
    val numeroCaja: Int,
    val nombre: String,
    /** Prendas apartadas o entregadas + envíos, en centavos. */
    val totalCargos: Long,
    /** Pagos − reintegros, en centavos. */
    val totalPagado: Long,
    /** Mayor a 0: debe. Menor a 0: tiene saldo a favor. */
    val saldo: Long,
)
