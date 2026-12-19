package com.shalomstore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.shalomstore.app.data.local.entidades.PinLocalEntity
import com.shalomstore.app.data.local.entidades.UsuarioEntity
import kotlinx.coroutines.flow.Flow

data class FilaAuditoria(
    val id: String,
    val fecha: Long,
    val usuarioNombre: String?,
    val accion: String,
    val entidad: String,
    val detalle: String?,
)

@Dao
interface UsuarioDao {

    @Query(
        """SELECT * FROM usuarios WHERE deleted = 0
           ORDER BY CASE rol WHEN 'DUENO' THEN 0 ELSE 1 END, activo DESC, nombre COLLATE NOCASE""",
    )
    fun observarUsuarios(): Flow<List<UsuarioEntity>>

    @Query("SELECT * FROM usuarios WHERE deleted = 0")
    suspend fun usuarios(): List<UsuarioEntity>

    @Query("SELECT * FROM usuarios WHERE id = :id AND deleted = 0")
    suspend fun usuario(id: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE rol = 'DUENO' AND deleted = 0 LIMIT 1")
    suspend fun dueno(): UsuarioEntity?

    @Upsert
    suspend fun guardar(usuario: UsuarioEntity)

    // ---- PIN de este celular ----
    @Query("SELECT usuarioId FROM pines_locales")
    fun observarIdsConPin(): Flow<List<String>>

    @Query("SELECT * FROM pines_locales WHERE usuarioId = :usuarioId")
    suspend fun pin(usuarioId: String): PinLocalEntity?

    @Upsert
    suspend fun guardarPin(pin: PinLocalEntity)

    // ---- Registro de cambios ----
    @Query(
        """SELECT a.id, a.fecha, u.nombre AS usuarioNombre, a.accion, a.entidad, a.detalle
           FROM auditoria a LEFT JOIN usuarios u ON u.id = a.usuarioId
           ORDER BY a.fecha DESC LIMIT :limite""",
    )
    fun observarAuditoria(limite: Int): Flow<List<FilaAuditoria>>
}
