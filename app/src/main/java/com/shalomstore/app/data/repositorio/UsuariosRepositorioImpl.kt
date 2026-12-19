package com.shalomstore.app.data.repositorio

import androidx.room.withTransaction
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.Rol
import com.shalomstore.app.core.util.Ids
import com.shalomstore.app.core.util.Pin
import com.shalomstore.app.data.local.ShalomDatabase
import com.shalomstore.app.data.local.dao.UsuarioDao
import com.shalomstore.app.data.local.entidades.PinLocalEntity
import com.shalomstore.app.data.local.entidades.UsuarioEntity
import com.shalomstore.app.data.servicios.Auditor
import com.shalomstore.app.data.servicios.Sellos
import com.shalomstore.app.data.servicios.aDominio
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.DatosUsuario
import com.shalomstore.app.domain.modelo.RegistroCambio
import com.shalomstore.app.domain.modelo.Usuario
import com.shalomstore.app.domain.reglas.ReglasUsuarios
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.domain.repositorio.UsuariosRepositorio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UsuariosRepositorioImpl @Inject constructor(
    private val db: ShalomDatabase,
    private val dao: UsuarioDao,
    private val sesion: SesionRepositorio,
    private val sellos: Sellos,
    private val auditor: Auditor,
) : UsuariosRepositorio {

    override fun observarUsuarios(): Flow<List<Usuario>> =
        combine(dao.observarUsuarios(), dao.observarIdsConPin()) { usuarios, conPin ->
            val ids = conPin.toSet()
            usuarios.map { it.aDominio(tienePin = it.id in ids) }
        }

    override suspend fun usuario(id: String): Usuario? = dao.usuario(id)?.aDominio(tienePin = dao.pin(id) != null)

    override suspend fun activarPerfiles(nombreDueno: String, pin: String): String {
        if (sesion.actual().rol != Rol.DUENO) throw ErrorDeNegocio("Solo el dueño/a puede activar los perfiles.")
        val duenoActual = dao.dueno()
        if (duenoActual != null && dao.pin(duenoActual.id) != null) throw ErrorDeNegocio("Los perfiles ya están activados.")
        ReglasUsuarios.validarNombre(nombreDueno, dao.usuarios().filter { it.id != duenoActual?.id }.map { it.nombre })
        ReglasUsuarios.validarPin(pin)

        val codigo = Pin.codigoRecuperacion()
        val (pinHash, codigoHash) = withContext(Dispatchers.Default) {
            Pin.calcular(pin) to Pin.calcular(Pin.normalizarCodigo(codigo))
        }
        db.withTransaction {
            val dueno = duenoActual?.copy(nombre = nombreDueno.trim(), sync = sellos.modificado(duenoActual.sync))
                ?: UsuarioEntity(
                    id = Ids.nuevo(),
                    nombre = nombreDueno.trim(),
                    email = "",
                    rol = Rol.DUENO,
                    permisos = Permiso.entries.toSet(),
                    activo = true,
                    sync = sellos.nuevo(),
                )
            dao.guardar(dueno)
            dao.guardarPin(PinLocalEntity(dueno.id, pinHash, codigoHash, sellos.ahora()))
        }
        auditor.registrar("PERFILES_ACTIVADOS", "usuarios", null, nombreDueno.trim())
        return codigo
    }

    override suspend fun guardar(id: String?, datos: DatosUsuario, pinNuevo: String?): String {
        val editor = sesion.actual()
        val dueno = dao.dueno()
        if (dueno == null || dao.pin(dueno.id) == null) throw ErrorDeNegocio("Primero activá los perfiles con tu PIN de dueño/a.")
        val existente = id?.let { dao.usuario(it) }
        if (id != null && existente == null) throw ErrorDeNegocio("Ese usuario ya no existe.")
        val objetivo = existente?.aDominio(tienePin = dao.pin(existente.id) != null)

        val rol = ReglasUsuarios.rolFinal(datos.rol, datos.permisos)
        val permisos = if (rol == Rol.DUENO) Permiso.entries.toSet() else datos.permisos
        val limpio = datos.copy(nombre = datos.nombre.trim(), rol = rol, permisos = permisos)
        ReglasUsuarios.validarGestion(editor, objetivo, limpio)
        ReglasUsuarios.validarNombre(limpio.nombre, dao.usuarios().filter { it.id != id }.map { it.nombre })
        if (existente == null && pinNuevo == null) throw ErrorDeNegocio("Poné un PIN para que pueda entrar.")
        if (pinNuevo != null) ReglasUsuarios.validarPin(pinNuevo)
        val pinHash = pinNuevo?.let { withContext(Dispatchers.Default) { Pin.calcular(it) } }

        val usuarioId = existente?.id ?: Ids.nuevo()
        db.withTransaction {
            val entidad = existente?.copy(
                nombre = limpio.nombre,
                rol = rol,
                permisos = permisos,
                activo = limpio.activo,
                sync = sellos.modificado(existente.sync),
            ) ?: UsuarioEntity(
                id = usuarioId,
                nombre = limpio.nombre,
                email = "",
                rol = rol,
                permisos = permisos,
                activo = limpio.activo,
                sync = sellos.nuevo(),
            )
            dao.guardar(entidad)
            if (pinHash != null) {
                dao.guardarPin(PinLocalEntity(usuarioId, pinHash, dao.pin(usuarioId)?.recuperacionHash, sellos.ahora()))
            }
        }
        val detalle = buildString {
            append("${limpio.nombre} · ${rol.etiqueta}")
            if (existente != null && existente.activo != limpio.activo) append(if (limpio.activo) " · reactivado" else " · desactivado")
            if (existente != null && existente.permisos != permisos) append(" · permisos cambiados")
        }
        auditor.registrar(if (existente == null) "USUARIO_CREADO" else "USUARIO_EDITADO", "usuarios", usuarioId, detalle)
        return usuarioId
    }

    override suspend fun cambiarPin(usuarioId: String, pinNuevo: String) {
        val objetivo = usuario(usuarioId) ?: throw ErrorDeNegocio("Ese usuario ya no existe.")
        ReglasUsuarios.validarCambioDePin(sesion.actual(), objetivo)
        ReglasUsuarios.validarPin(pinNuevo)
        val pinHash = withContext(Dispatchers.Default) { Pin.calcular(pinNuevo) }
        dao.guardarPin(PinLocalEntity(usuarioId, pinHash, dao.pin(usuarioId)?.recuperacionHash, sellos.ahora()))
        auditor.registrar("PIN_CAMBIADO", "usuarios", usuarioId, objetivo.nombre)
    }

    override fun observarRegistro(limite: Int): Flow<List<RegistroCambio>> =
        dao.observarAuditoria(limite).map { filas ->
            filas.map {
                RegistroCambio(
                    id = it.id,
                    fecha = it.fecha,
                    usuario = it.usuarioNombre ?: "Dueño/a",
                    accion = ReglasUsuarios.textoAccion(it.accion),
                    entidad = it.entidad,
                    detalle = it.detalle,
                )
            }
        }
}
