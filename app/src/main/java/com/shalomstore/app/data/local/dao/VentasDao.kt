package com.shalomstore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.shalomstore.app.data.local.entidades.EntregaEntity
import com.shalomstore.app.data.local.entidades.ItemCajaEntity
import com.shalomstore.app.data.local.entidades.PagoEntity
import com.shalomstore.app.data.local.entidades.TransmisionEntity
import com.shalomstore.app.domain.modelo.CajaAbierta
import com.shalomstore.app.domain.modelo.Deudor
import com.shalomstore.app.domain.modelo.EntregaVista
import com.shalomstore.app.domain.modelo.ItemCajaVista
import com.shalomstore.app.domain.modelo.PagoVista
import com.shalomstore.app.domain.modelo.TransmisionResumen
import kotlinx.coroutines.flow.Flow

private const val SELECT_TRANSMISION = """
    SELECT t.id, t.titulo, t.inicio, t.fin, t.estado,
           COALESCE((SELECT SUM(i.cantidad) FROM items_caja i
                     WHERE i.transmisionId = t.id AND i.deleted = 0 AND i.estado IN ('APARTADO', 'ENTREGADO')), 0) AS prendas,
           COALESCE((SELECT SUM(i.cantidad * i.precioUnitario - i.descuento) FROM items_caja i
                     WHERE i.transmisionId = t.id AND i.deleted = 0 AND i.estado IN ('APARTADO', 'ENTREGADO')), 0) AS total,
           (SELECT COUNT(DISTINCT i.clienteId) FROM items_caja i
             WHERE i.transmisionId = t.id AND i.deleted = 0 AND i.estado IN ('APARTADO', 'ENTREGADO')) AS clientes
    FROM transmisiones t
"""

private const val SELECT_ITEM = """
    SELECT i.id, i.clienteId, i.numeroCaja, c.nombre AS clienteNombre, i.descripcion, i.cantidad, i.precioUnitario,
           i.descuento, i.estado, i.transmisionId, t.titulo AS transmisionTitulo, i.entregaId, i.fechaApartado,
           i.fechaCierre, i.varianteId, i.productoId, i.motivo, fp.rutaLocal AS fotoRuta
    FROM items_caja i
    JOIN clientes c ON c.id = i.clienteId
    LEFT JOIN transmisiones t ON t.id = i.transmisionId
    LEFT JOIN productos p ON p.id = i.productoId
    LEFT JOIN fotos fp ON fp.id = p.fotoId
"""

@Dao
interface VentasDao {

    // ---- Lives ----
    @Query("$SELECT_TRANSMISION WHERE t.deleted = 0 AND t.estado = 'EN_VIVO' ORDER BY t.inicio DESC LIMIT 1")
    fun observarLiveActivo(): Flow<TransmisionResumen?>

    @Query("$SELECT_TRANSMISION WHERE t.deleted = 0 ORDER BY t.inicio DESC")
    fun observarTransmisiones(): Flow<List<TransmisionResumen>>

    @Query("$SELECT_TRANSMISION WHERE t.id = :id AND t.deleted = 0")
    fun observarTransmision(id: String): Flow<TransmisionResumen?>

    @Query("SELECT id FROM transmisiones WHERE estado = 'EN_VIVO' AND deleted = 0 LIMIT 1")
    suspend fun idLiveActivo(): String?

    @Query("SELECT * FROM transmisiones WHERE id = :id")
    suspend fun transmision(id: String): TransmisionEntity?

    @Upsert
    suspend fun guardarTransmision(transmision: TransmisionEntity)

    // ---- Prendas en cajas ----
    @Query("$SELECT_ITEM WHERE i.transmisionId = :transmisionId AND i.deleted = 0 ORDER BY i.fechaApartado DESC")
    fun observarItemsDeTransmision(transmisionId: String): Flow<List<ItemCajaVista>>

    @Query("$SELECT_ITEM WHERE i.clienteId = :clienteId AND i.deleted = 0 ORDER BY i.fechaApartado DESC")
    fun observarItemsDeCliente(clienteId: String): Flow<List<ItemCajaVista>>

    @Query(
        """SELECT c.id AS clienteId, c.numeroCaja, c.nombre, c.usuarioTiktok, c.telefono, f.rutaLocal AS fotoRuta,
                  SUM(i.cantidad) AS prendas, SUM(i.cantidad * i.precioUnitario - i.descuento) AS totalApartado,
                  COALESCE(s.saldo, 0) AS saldo, MIN(i.fechaApartado) AS primerApartado
           FROM items_caja i
           JOIN clientes c ON c.id = i.clienteId
           LEFT JOIN fotos f ON f.id = c.fotoId
           LEFT JOIN vista_saldo_clientes s ON s.clienteId = c.id
           WHERE i.deleted = 0 AND i.estado = 'APARTADO' AND c.deleted = 0
           GROUP BY c.id
           ORDER BY c.numeroCaja""",
    )
    fun observarCajasAbiertas(): Flow<List<CajaAbierta>>

    @Query("SELECT * FROM items_caja WHERE id = :id")
    suspend fun item(id: String): ItemCajaEntity?

    @Insert
    suspend fun insertarItem(item: ItemCajaEntity)

    @Upsert
    suspend fun guardarItem(item: ItemCajaEntity)

    @Upsert
    suspend fun guardarItems(items: List<ItemCajaEntity>)

    // ---- Pagos ----
    @Query(
        """SELECT id, clienteId, tipo, monto, metodo, fecha, referencia, nota, anulado, motivoAnulacion
           FROM pagos WHERE clienteId = :clienteId AND deleted = 0 ORDER BY fecha DESC""",
    )
    fun observarPagos(clienteId: String): Flow<List<PagoVista>>

    @Query("SELECT * FROM pagos WHERE id = :id")
    suspend fun pago(id: String): PagoEntity?

    @Insert
    suspend fun insertarPago(pago: PagoEntity)

    @Upsert
    suspend fun guardarPago(pago: PagoEntity)

    @Query(
        """SELECT s.clienteId, s.numeroCaja, s.nombre, c.usuarioTiktok, c.telefono, f.rutaLocal AS fotoRuta, s.saldo
           FROM vista_saldo_clientes s
           JOIN clientes c ON c.id = s.clienteId
           LEFT JOIN fotos f ON f.id = c.fotoId
           WHERE s.saldo > 0
           ORDER BY s.saldo DESC""",
    )
    fun observarDeudores(): Flow<List<Deudor>>

    // ---- Entregas ----
    @Query(
        """SELECT e.id, e.clienteId, e.fecha, e.tipo, e.costoEnvio, e.empresa, e.codigoSeguimiento, e.direccion, e.estado, e.nota,
                  COALESCE((SELECT SUM(i.cantidad) FROM items_caja i WHERE i.entregaId = e.id AND i.deleted = 0), 0) AS prendas,
                  COALESCE((SELECT SUM(i.cantidad * i.precioUnitario - i.descuento) FROM items_caja i
                            WHERE i.entregaId = e.id AND i.deleted = 0 AND i.estado = 'ENTREGADO'), 0) AS totalPrendas
           FROM entregas e
           WHERE e.clienteId = :clienteId AND e.deleted = 0
           ORDER BY e.fecha DESC""",
    )
    fun observarEntregas(clienteId: String): Flow<List<EntregaVista>>

    @Query("SELECT * FROM entregas WHERE id = :id")
    suspend fun entrega(id: String): EntregaEntity?

    @Insert
    suspend fun insertarEntrega(entrega: EntregaEntity)

    @Upsert
    suspend fun guardarEntrega(entrega: EntregaEntity)
}
