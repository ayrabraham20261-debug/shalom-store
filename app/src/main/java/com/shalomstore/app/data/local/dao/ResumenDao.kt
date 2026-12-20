package com.shalomstore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Consultas para el resumen de la pantalla de inicio. Se actualizan solas con cada cambio. */
@Dao
interface ResumenDao {

    @Query("SELECT COUNT(*) FROM clientes WHERE deleted = 0")
    fun observarCantidadClientes(): Flow<Int>

    @Query("SELECT COUNT(*) FROM productos WHERE deleted = 0 AND activo = 1")
    fun observarCantidadProductos(): Flow<Int>

    @Query("SELECT COUNT(*) FROM items_caja WHERE deleted = 0 AND estado = 'APARTADO'")
    fun observarCantidadApartados(): Flow<Int>

    @Query("SELECT COALESCE(SUM(saldo), 0) FROM vista_saldo_clientes WHERE saldo > 0")
    fun observarDeudaTotal(): Flow<Long>

    @Query("SELECT COUNT(DISTINCT clienteId) FROM items_caja WHERE deleted = 0 AND estado = 'APARTADO'")
    fun observarCajasAbiertas(): Flow<Int>

    /** Clientes distintos con prendas apartadas o entregadas en el rango [desde, hasta). */
    @Query(
        """SELECT COUNT(DISTINCT clienteId) FROM items_caja
           WHERE deleted = 0 AND estado IN ('APARTADO', 'ENTREGADO') AND fechaApartado >= :desde AND fechaApartado < :hasta""",
    )
    fun observarClientesQueCompraron(desde: Long, hasta: Long): Flow<Int>

    /**
     * Lo último que pasó en la tienda: prendas apartadas (sin las canceladas), pagos y reintegros no anulados
     * y entregas. Cada parte trae sus [limite] más nuevas y después se ordenan todas juntas.
     */
    @Query(
        """SELECT * FROM (
             SELECT 'APARTADO' AS tipo, i.fechaApartado AS fecha, i.clienteId AS clienteId, i.numeroCaja AS numeroCaja,
                    c.nombre AS cliente, i.descripcion AS detalle, (i.cantidad * i.precioUnitario - i.descuento) AS monto
             FROM items_caja i LEFT JOIN clientes c ON c.id = i.clienteId
             WHERE i.deleted = 0 AND i.estado != 'CANCELADO'
             ORDER BY i.fechaApartado DESC LIMIT :limite)
           UNION ALL
           SELECT * FROM (
             SELECT p.tipo AS tipo, p.fecha AS fecha, p.clienteId AS clienteId, p.numeroCaja AS numeroCaja,
                    c.nombre AS cliente, p.metodo AS detalle, p.monto AS monto
             FROM pagos p LEFT JOIN clientes c ON c.id = p.clienteId
             WHERE p.deleted = 0 AND p.anulado = 0
             ORDER BY p.fecha DESC LIMIT :limite)
           UNION ALL
           SELECT * FROM (
             SELECT 'ENTREGA' AS tipo, e.fecha AS fecha, e.clienteId AS clienteId, e.numeroCaja AS numeroCaja,
                    c.nombre AS cliente, e.tipo AS detalle, 0 AS monto
             FROM entregas e LEFT JOIN clientes c ON c.id = e.clienteId
             WHERE e.deleted = 0
             ORDER BY e.fecha DESC LIMIT :limite)
           ORDER BY fecha DESC LIMIT :limite""",
    )
    fun observarActividad(limite: Int): Flow<List<FilaActividad>>
}

/** Un renglón de la actividad reciente tal como sale de la base (los tipos y medios van por nombre). */
data class FilaActividad(
    val tipo: String,
    val fecha: Long,
    val clienteId: String,
    val numeroCaja: Int,
    val cliente: String?,
    val detalle: String?,
    val monto: Long,
)
