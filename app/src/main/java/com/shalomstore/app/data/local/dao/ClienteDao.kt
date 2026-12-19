package com.shalomstore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.shalomstore.app.data.local.entidades.ClienteEntity
import com.shalomstore.app.domain.modelo.ClienteDetalle
import com.shalomstore.app.domain.modelo.ClienteResumen
import com.shalomstore.app.domain.modelo.SaldoCliente
import kotlinx.coroutines.flow.Flow

private const val SELECT_RESUMEN = """
    SELECT c.id, c.numeroCaja, c.nombre, c.apodo, c.usuarioTiktok, c.telefono,
           f.rutaLocal AS fotoRuta, c.estado,
           COALESCE(s.saldo, 0) AS saldo,
           COALESCE((SELECT SUM(i.cantidad) FROM items_caja i
                     WHERE i.clienteId = c.id AND i.deleted = 0 AND i.estado = 'APARTADO'), 0) AS prendasEnCaja
    FROM clientes c
    LEFT JOIN fotos f ON f.id = c.fotoId
    LEFT JOIN vista_saldo_clientes s ON s.clienteId = c.id
"""

@Dao
interface ClienteDao {

    @Query(
        """$SELECT_RESUMEN
        WHERE c.deleted = 0
          AND (:texto = '' OR c.textoBusqueda LIKE '%' || :texto || '%' OR CAST(c.numeroCaja AS TEXT) = :texto)
        ORDER BY c.numeroCaja""",
    )
    fun observarResumenes(texto: String): Flow<List<ClienteResumen>>

    @Query("$SELECT_RESUMEN WHERE c.deleted = 0 AND c.numeroCaja = :numero LIMIT 1")
    suspend fun resumenPorNumero(numero: Int): ClienteResumen?

    @Query(
        """SELECT c.id, c.numeroCaja, c.nombre, c.apodo, c.usuarioTiktok, c.telefono, c.direccion, c.localidad,
                  c.notas, c.fotoId, f.rutaLocal AS fotoRuta, c.estado, c.createdAt AS creadoEn
           FROM clientes c LEFT JOIN fotos f ON f.id = c.fotoId
           WHERE c.id = :id AND c.deleted = 0""",
    )
    fun observarDetalle(id: String): Flow<ClienteDetalle?>

    @Query("SELECT totalCargos, totalPagado, saldo FROM vista_saldo_clientes WHERE clienteId = :id")
    fun observarSaldo(id: String): Flow<SaldoCliente?>

    @Query("SELECT totalCargos, totalPagado, saldo FROM vista_saldo_clientes WHERE clienteId = :id")
    suspend fun saldo(id: String): SaldoCliente?

    @Query("SELECT * FROM clientes WHERE id = :id")
    suspend fun obtener(id: String): ClienteEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM clientes WHERE numeroCaja = :numero)")
    suspend fun existeNumero(numero: Int): Boolean

    @Query("SELECT MAX(numeroCaja) FROM clientes")
    suspend fun maxNumero(): Int?

    @Query("SELECT id FROM clientes WHERE usuarioTiktok = :usuario AND deleted = 0 LIMIT 1")
    suspend fun idPorTiktok(usuario: String): String?

    @Query("SELECT COUNT(*) FROM items_caja WHERE clienteId = :id AND deleted = 0 AND estado = 'APARTADO'")
    suspend fun prendasApartadas(id: String): Int

    @Upsert
    suspend fun guardar(cliente: ClienteEntity)
}
