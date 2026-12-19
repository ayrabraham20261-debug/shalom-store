package com.shalomstore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.shalomstore.app.core.modelo.CategoriaGasto
import com.shalomstore.app.core.modelo.EstadoCliente
import com.shalomstore.app.core.modelo.EstadoItem
import com.shalomstore.app.core.modelo.MetodoPago
import com.shalomstore.app.core.modelo.TipoPago

data class FilaClienteCsv(
    val numeroCaja: Int,
    val nombre: String,
    val apodo: String?,
    val usuarioTiktok: String?,
    val telefono: String?,
    val direccion: String?,
    val localidad: String?,
    val estado: EstadoCliente,
    val saldo: Long,
)

data class FilaVentaCsv(
    val fechaApartado: Long,
    val numeroCaja: Int,
    val cliente: String,
    val descripcion: String,
    val cantidad: Int,
    val precioUnitario: Long,
    val descuento: Long,
    val estado: EstadoItem,
    val live: String?,
)

data class FilaStockCsv(
    val codigo: String,
    val nombre: String,
    val categoria: String?,
    val talle: String,
    val color: String,
    val stock: Int,
    val precio: Long,
)

data class FilaPagoCsv(
    val fecha: Long,
    val numeroCaja: Int,
    val cliente: String,
    val tipo: TipoPago,
    val metodo: MetodoPago,
    val monto: Long,
    val referencia: String?,
    val anulado: Boolean,
)

data class FilaGastoCsv(
    val fecha: Long,
    val categoria: CategoriaGasto,
    val descripcion: String,
    val metodo: MetodoPago,
    val monto: Long,
)

/** Cantidades generales que se guardan dentro de cada copia de seguridad. */
data class ConteosBase(
    val clientes: Int,
    val productos: Int,
    val prendas: Int,
    val pagos: Int,
)

@Dao
interface ExportacionDao {

    @Query(
        """SELECT c.numeroCaja, c.nombre, c.apodo, c.usuarioTiktok, c.telefono, c.direccion, c.localidad, c.estado,
                  COALESCE(s.saldo, 0) AS saldo
           FROM clientes c LEFT JOIN vista_saldo_clientes s ON s.clienteId = c.id
           WHERE c.deleted = 0 ORDER BY c.numeroCaja""",
    )
    suspend fun clientes(): List<FilaClienteCsv>

    @Query(
        """SELECT i.fechaApartado, i.numeroCaja, c.nombre AS cliente, i.descripcion, i.cantidad, i.precioUnitario, i.descuento,
                  i.estado, t.titulo AS live
           FROM items_caja i
           JOIN clientes c ON c.id = i.clienteId
           LEFT JOIN transmisiones t ON t.id = i.transmisionId
           WHERE i.deleted = 0 ORDER BY i.fechaApartado DESC""",
    )
    suspend fun ventas(): List<FilaVentaCsv>

    @Query(
        """SELECT p.codigo, p.nombre, cat.nombre AS categoria, v.talle, v.color, COALESCE(vs.stock, 0) AS stock,
                  COALESCE(v.precioVenta, p.precioVenta) AS precio
           FROM variantes v
           JOIN productos p ON p.id = v.productoId
           LEFT JOIN categorias cat ON cat.id = p.categoriaId
           LEFT JOIN vista_stock_variantes vs ON vs.varianteId = v.id
           WHERE v.deleted = 0 AND v.activo = 1 AND p.deleted = 0
           ORDER BY p.codigo, v.talle, v.color""",
    )
    suspend fun stock(): List<FilaStockCsv>

    @Query(
        """SELECT p.fecha, p.numeroCaja, c.nombre AS cliente, p.tipo, p.metodo, p.monto, p.referencia, p.anulado
           FROM pagos p JOIN clientes c ON c.id = p.clienteId
           WHERE p.deleted = 0 ORDER BY p.fecha DESC""",
    )
    suspend fun pagos(): List<FilaPagoCsv>

    @Query("SELECT fecha, categoria, descripcion, metodo, monto FROM gastos WHERE deleted = 0 ORDER BY fecha DESC")
    suspend fun gastos(): List<FilaGastoCsv>

    @Query(
        """SELECT (SELECT COUNT(*) FROM clientes WHERE deleted = 0) AS clientes,
                  (SELECT COUNT(*) FROM productos WHERE deleted = 0) AS productos,
                  (SELECT COALESCE(SUM(cantidad), 0) FROM items_caja WHERE deleted = 0) AS prendas,
                  (SELECT COUNT(*) FROM pagos WHERE deleted = 0) AS pagos""",
    )
    suspend fun conteos(): ConteosBase
}
