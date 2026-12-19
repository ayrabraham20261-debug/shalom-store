package com.shalomstore.app.data.servicios

import android.content.Context
import com.shalomstore.app.core.util.Ids
import com.shalomstore.app.core.util.Reloj
import com.shalomstore.app.data.local.dao.SistemaDao
import com.shalomstore.app.data.local.entidades.AuditoriaEntity
import com.shalomstore.app.data.local.entidades.SyncMeta
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Identificador único de este celular (se crea una sola vez). */
@Singleton
class Dispositivo @Inject constructor(@ApplicationContext contexto: Context) {
    val id: String = contexto.getSharedPreferences("shalom_dispositivo", Context.MODE_PRIVATE).let { prefs ->
        prefs.getString("id", null) ?: Ids.nuevo().also { nuevo -> prefs.edit().putString("id", nuevo).apply() }
    }
}

/** Corta la acción si la persona que usa la app no tiene el permiso necesario. */
@Singleton
class Guardia @Inject constructor(private val sesion: SesionRepositorio) {

    fun exigir(permiso: Permiso) {
        if (!sesion.actual().puede(permiso)) {
            throw ErrorDeNegocio("Tu usuario no tiene permiso para: ${permiso.descripcion.replaceFirstChar { it.lowercase() }}.")
        }
    }

    fun exigirAlguno(vararg permisos: Permiso) {
        if (permisos.none { sesion.actual().puede(it) }) throw ErrorDeNegocio("Tu usuario no tiene permiso para hacer esto.")
    }
}

/** Pone los campos de control (fecha, usuario, celular, versión) en cada registro que se guarda. */
@Singleton
class Sellos @Inject constructor(
    private val reloj: Reloj,
    private val dispositivo: Dispositivo,
    private val sesion: SesionRepositorio,
) {
    fun ahora(): Long = reloj.ahora()
    fun nuevo(): SyncMeta = SyncMeta.nuevo(reloj.ahora(), sesion.actual().usuarioId, dispositivo.id)
    fun modificado(meta: SyncMeta): SyncMeta = meta.modificado(reloj.ahora(), sesion.actual().usuarioId, dispositivo.id)
    fun borrado(meta: SyncMeta): SyncMeta = meta.borrado(reloj.ahora(), sesion.actual().usuarioId, dispositivo.id)
}

/** Deja asentado quién hizo cada acción delicada (anulaciones, ajustes, bajas...). */
@Singleton
class Auditor @Inject constructor(
    private val sistemaDao: SistemaDao,
    private val sellos: Sellos,
    private val sesion: SesionRepositorio,
) {
    suspend fun registrar(accion: String, entidad: String, entidadId: String?, detalle: String? = null) {
        sistemaDao.insertarAuditoria(
            AuditoriaEntity(
                id = Ids.nuevo(),
                fecha = sellos.ahora(),
                usuarioId = sesion.actual().usuarioId,
                accion = accion,
                entidad = entidad,
                entidadId = entidadId,
                detalle = detalle,
                sync = sellos.nuevo(),
            ),
        )
    }
}
