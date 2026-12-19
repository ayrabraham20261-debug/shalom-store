package com.shalomstore.app.data.local.entidades

/** Estado de sincronización de un registro (solo existe en el celular). */
enum class EstadoSync { PENDIENTE, SINCRONIZADO, CONFLICTO }

/**
 * Campos de control que llevan TODAS las tablas que se sincronizan entre celulares.
 * Se agregan a cada entidad con @Embedded, así quedan como columnas normales de la tabla.
 */
data class SyncMeta(
    val createdAt: Long,
    val updatedAt: Long,
    val createdBy: String? = null,
    val updatedBy: String? = null,
    val deviceId: String,
    val version: Int = 1,
    val deleted: Boolean = false,
    val syncState: EstadoSync = EstadoSync.PENDIENTE,
    val serverUpdatedAt: Long? = null,
) {
    /** Cambio hecho en este celular: sube la versión y queda pendiente de subir a la nube. */
    fun modificado(ahora: Long, usuarioId: String?, dispositivoId: String): SyncMeta = copy(
        updatedAt = ahora,
        updatedBy = usuarioId,
        deviceId = dispositivoId,
        version = version + 1,
        syncState = EstadoSync.PENDIENTE,
    )

    /** Borrado lógico: el registro no se elimina, se marca (así el borrado también se sincroniza). */
    fun borrado(ahora: Long, usuarioId: String?, dispositivoId: String): SyncMeta =
        modificado(ahora, usuarioId, dispositivoId).copy(deleted = true)

    companion object {
        fun nuevo(ahora: Long, usuarioId: String?, dispositivoId: String): SyncMeta = SyncMeta(
            createdAt = ahora,
            updatedAt = ahora,
            createdBy = usuarioId,
            updatedBy = usuarioId,
            deviceId = dispositivoId,
        )
    }
}
