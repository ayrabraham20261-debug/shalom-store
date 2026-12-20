package com.shalomstore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.shalomstore.app.data.local.entidades.GastoEntity
import com.shalomstore.app.domain.modelo.GastoPorCategoria
import com.shalomstore.app.domain.modelo.GastoVista
import com.shalomstore.app.domain.modelo.ProductoVendido
import com.shalomstore.app.domain.modelo.ResumenPeriodo
import com.shalomstore.app.domain.modelo.TransmisionResumen
import com.shalomstore.app.domain.modelo.VarianteStockBajo
import com.shalomstore.app.domain.modelo.VentaFechada
import kotlinx.coroutines.flow.Flow

/** Prendas vendidas en el período: apartadas o entregadas (no cuenta canceladas ni devueltas). */
private const val VENDIDAS = """
    FROM items_caja i
    WHERE i.deleted = 0 AND i.estado IN ('APARTADO', 'ENTREGADO') AND i.fechaApartado >= :desde AND i.fechaApartado < :hasta
"""

@Dao
interface FinanzasDao {

    // ---- Gastos ----
    @Query(
        """SELECT id, fecha, categoria, descripcion, monto, metodo FROM gastos
           WHERE deleted = 0 AND fecha >= :desde AND fecha < :hasta ORDER BY fecha DESC""",
    )
    fun observarGastos(desde: Long, hasta: Long): Flow<List<GastoVista>>

    @Query("SELECT * FROM gastos WHERE id = :id")
    suspend fun gasto(id: String): GastoEntity?

    @Upsert
    suspend fun guardarGasto(gasto: GastoEntity)

    @Query(
        """SELECT categoria, SUM(monto) AS total FROM gastos
           WHERE deleted = 0 AND fecha >= :desde AND fecha < :hasta
           GROUP BY categoria ORDER BY total DESC""",
    )
    fun observarGastosPorCategoria(desde: Long, hasta: Long): Flow<List<GastoPorCategoria>>

    // ---- Reportes ----
    @Query(
        """SELECT
             COALESCE((SELECT SUM(i.cantidad * i.precioUnitario - i.descuento) $VENDIDAS), 0) AS ventas,
             COALESCE((SELECT SUM(i.cantidad) $VENDIDAS), 0) AS prendas,
             COALESCE((SELECT SUM(CASE WHEN p.tipo = 'REINTEGRO' THEN -p.monto ELSE p.monto END) FROM pagos p
                       WHERE p.deleted = 0 AND p.anulado = 0 AND p.fecha >= :desde AND p.fecha < :hasta), 0) AS cobrado,
             COALESCE((SELECT SUM(g.monto) FROM gastos g
                       WHERE g.deleted = 0 AND g.fecha >= :desde AND g.fecha < :hasta), 0) AS gastos,
             COALESCE((SELECT SUM(i.cantidad * COALESCE(
                          (SELECT SUM(ig.cantidad * ig.costoUnitario) / SUM(ig.cantidad) FROM ingresos_stock ig
                           WHERE ig.productoId = i.productoId AND ig.deleted = 0),
                          (SELECT cp.costoUnitario FROM costos_productos cp WHERE cp.id = i.productoId AND cp.deleted = 0),
                          0)) $VENDIDAS), 0) AS costoVendido,
             COALESCE((SELECT SUM(i.cantidad) $VENDIDAS
                         AND NOT EXISTS (SELECT 1 FROM ingresos_stock ig WHERE ig.productoId = i.productoId AND ig.deleted = 0)
                         AND NOT EXISTS (SELECT 1 FROM costos_productos cp WHERE cp.id = i.productoId AND cp.deleted = 0)), 0) AS prendasSinCosto""",
    )
    fun observarResumen(desde: Long, hasta: Long): Flow<ResumenPeriodo>

    /** Cada prenda vendida con su fecha y monto, para los gráficos (se agrupa en ReglasFinanzas). */
    @Query("""SELECT i.fechaApartado AS fecha, (i.cantidad * i.precioUnitario - i.descuento) AS monto, i.cantidad AS prendas $VENDIDAS""")
    fun observarVentasFechadas(desde: Long, hasta: Long): Flow<List<VentaFechada>>

    @Query(
        """SELECT COALESCE(i.productoId, i.descripcion) AS clave, MAX(COALESCE(p.nombre, i.descripcion)) AS descripcion,
                  SUM(i.cantidad) AS prendas, SUM(i.cantidad * i.precioUnitario - i.descuento) AS total
           FROM items_caja i LEFT JOIN productos p ON p.id = i.productoId
           WHERE i.deleted = 0 AND i.estado IN ('APARTADO', 'ENTREGADO') AND i.fechaApartado >= :desde AND i.fechaApartado < :hasta
           GROUP BY clave ORDER BY prendas DESC, total DESC LIMIT 10""",
    )
    fun observarTopProductos(desde: Long, hasta: Long): Flow<List<ProductoVendido>>

    @Query(
        """SELECT t.id, t.titulo, t.inicio, t.fin, t.estado,
                  COALESCE((SELECT SUM(i.cantidad) FROM items_caja i
                            WHERE i.transmisionId = t.id AND i.deleted = 0 AND i.estado IN ('APARTADO', 'ENTREGADO')), 0) AS prendas,
                  COALESCE((SELECT SUM(i.cantidad * i.precioUnitario - i.descuento) FROM items_caja i
                            WHERE i.transmisionId = t.id AND i.deleted = 0 AND i.estado IN ('APARTADO', 'ENTREGADO')), 0) AS total,
                  (SELECT COUNT(DISTINCT i.clienteId) FROM items_caja i
                    WHERE i.transmisionId = t.id AND i.deleted = 0 AND i.estado IN ('APARTADO', 'ENTREGADO')) AS clientes
           FROM transmisiones t
           WHERE t.deleted = 0 AND t.inicio >= :desde AND t.inicio < :hasta
           ORDER BY total DESC""",
    )
    fun observarLives(desde: Long, hasta: Long): Flow<List<TransmisionResumen>>

    @Query(
        """SELECT p.id AS productoId, p.codigo, p.nombre, v.talle, v.color, COALESCE(vs.stock, 0) AS stock
           FROM variantes v
           JOIN productos p ON p.id = v.productoId
           LEFT JOIN vista_stock_variantes vs ON vs.varianteId = v.id
           WHERE v.deleted = 0 AND v.activo = 1 AND p.deleted = 0 AND p.activo = 1 AND COALESCE(vs.stock, 0) <= :umbral
           ORDER BY stock, p.nombre LIMIT 50""",
    )
    fun observarStockBajo(umbral: Int): Flow<List<VarianteStockBajo>>
}
