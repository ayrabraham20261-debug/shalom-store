package com.shalomstore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.shalomstore.app.data.local.entidades.AuditoriaEntity
import com.shalomstore.app.data.local.entidades.BloqueNumeracionEntity
import com.shalomstore.app.data.local.entidades.FotoEntity
import com.shalomstore.app.data.local.entidades.TiendaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SistemaDao {

    // ---- Tienda ----
    @Query("SELECT * FROM tienda LIMIT 1")
    suspend fun tienda(): TiendaEntity?

    @Query("SELECT * FROM tienda LIMIT 1")
    fun observarTienda(): Flow<TiendaEntity?>

    @Upsert
    suspend fun guardarTienda(tienda: TiendaEntity)

    // ---- Bloques de numeración de cajas ----
    @Query("SELECT * FROM bloques_numeracion WHERE siguiente <= hasta ORDER BY desde LIMIT 1")
    suspend fun bloqueActivo(): BloqueNumeracionEntity?

    @Query("SELECT MAX(hasta) FROM bloques_numeracion")
    suspend fun maxHastaBloques(): Int?

    @Insert
    suspend fun insertarBloque(bloque: BloqueNumeracionEntity)

    @Query("UPDATE bloques_numeracion SET siguiente = :siguiente WHERE id = :id")
    suspend fun actualizarSiguiente(id: String, siguiente: Int)

    /** Se usa cuando cambia el inicio de la numeración automática. */
    @Query("UPDATE bloques_numeracion SET siguiente = hasta + 1")
    suspend fun agotarBloques()

    // ---- Fotos ----
    @Insert
    suspend fun insertarFoto(foto: FotoEntity)

    // ---- Auditoría ----
    @Insert
    suspend fun insertarAuditoria(registro: AuditoriaEntity)
}
