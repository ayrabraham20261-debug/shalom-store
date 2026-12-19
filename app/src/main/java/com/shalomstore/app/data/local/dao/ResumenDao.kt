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
}
