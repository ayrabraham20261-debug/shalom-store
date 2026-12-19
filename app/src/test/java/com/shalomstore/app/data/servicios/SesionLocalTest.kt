package com.shalomstore.app.data.servicios

import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.Rol
import com.shalomstore.app.core.util.Pin
import com.shalomstore.app.data.local.dao.FilaAuditoria
import com.shalomstore.app.data.local.dao.UsuarioDao
import com.shalomstore.app.data.local.entidades.PinLocalEntity
import com.shalomstore.app.data.local.entidades.SyncMeta
import com.shalomstore.app.data.local.entidades.UsuarioEntity
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.EstadoAcceso
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Base de datos de mentira, en memoria, para probar el acceso con PIN sin un celular. */
private class UsuarioDaoFalso : UsuarioDao {
    val usuarios = MutableStateFlow<Map<String, UsuarioEntity>>(emptyMap())
    val pines = MutableStateFlow<Map<String, PinLocalEntity>>(emptyMap())

    override fun observarUsuarios(): Flow<List<UsuarioEntity>> = usuarios.map { mapa -> mapa.values.filter { !it.sync.deleted } }
    override suspend fun usuarios(): List<UsuarioEntity> = usuarios.value.values.filter { !it.sync.deleted }
    override suspend fun usuario(id: String): UsuarioEntity? = usuarios.value[id]?.takeIf { !it.sync.deleted }
    override suspend fun dueno(): UsuarioEntity? = usuarios().firstOrNull { it.rol == Rol.DUENO }
    override suspend fun guardar(usuario: UsuarioEntity) {
        usuarios.value = usuarios.value + (usuario.id to usuario)
    }
    override fun observarIdsConPin(): Flow<List<String>> = pines.map { it.keys.toList() }
    override suspend fun pin(usuarioId: String): PinLocalEntity? = pines.value[usuarioId]
    override suspend fun guardarPin(pin: PinLocalEntity) {
        pines.value = pines.value + (pin.usuarioId to pin)
    }
    override fun observarAuditoria(limite: Int): Flow<List<FilaAuditoria>> = flowOf(emptyList())
}

class SesionLocalTest {

    private fun usuario(id: String, nombre: String, rol: Rol, activo: Boolean = true) = UsuarioEntity(
        id = id,
        nombre = nombre,
        email = "",
        rol = rol,
        permisos = rol.permisosPorDefecto(),
        activo = activo,
        sync = SyncMeta.nuevo(1L, null, "celu"),
    )

    private fun esperar(sesion: SesionLocal, estado: EstadoAcceso) = runBlocking {
        withTimeout(3_000) { sesion.estado.first { it == estado } }
    }

    private inline fun falla(bloque: () -> Unit): String {
        try {
            bloque()
        } catch (e: ErrorDeNegocio) {
            return e.message.orEmpty()
        }
        throw AssertionError("Se esperaba un ErrorDeNegocio")
    }

    @Test
    fun sinPerfilesSeUsaComoDuenoYAlActivarlosElDuenoSigueAdentro() {
        val dao = UsuarioDaoFalso()
        val sesion = SesionLocal(dao) { 1_000L }
        esperar(sesion, EstadoAcceso.LIBRE)
        assertEquals(Rol.DUENO, sesion.actual().rol)
        assertNull(sesion.actual().usuarioId)

        // El dueño/a activa los perfiles: queda adentro con su perfil.
        runBlocking {
            dao.guardar(usuario("d1", "Ana", Rol.DUENO))
            dao.guardarPin(PinLocalEntity("d1", Pin.calcular("2580"), null, 1L))
        }
        esperar(sesion, EstadoAcceso.ACTIVO)
        assertEquals("d1", sesion.actual().usuarioId)

        // "Cambiar de usuario" bloquea y no deja hacer nada hasta poner un PIN.
        sesion.bloquear()
        assertEquals(EstadoAcceso.BLOQUEADO, sesion.estado.value)
        assertTrue(sesion.actual().permisos.isEmpty())
        assertTrue(!sesion.actual().puede(Permiso.VENDER))
    }

    @Test
    fun cadaUnoEntraConSuPinYTieneSusPermisos() {
        val dao = UsuarioDaoFalso()
        runBlocking {
            dao.guardar(usuario("d1", "Ana", Rol.DUENO))
            dao.guardar(usuario("v1", "Dani", Rol.VENDEDOR))
            dao.guardarPin(PinLocalEntity("d1", Pin.calcular("2580"), null, 1L))
            dao.guardarPin(PinLocalEntity("v1", Pin.calcular("1357"), null, 1L))
        }
        // Al abrir la app con perfiles, arranca bloqueada.
        val sesion = SesionLocal(dao) { 1_000L }
        esperar(sesion, EstadoAcceso.BLOQUEADO)

        assertTrue(falla { runBlocking { sesion.ingresar("v1", "2580") } }.contains("PIN incorrecto"))
        assertEquals(EstadoAcceso.BLOQUEADO, sesion.estado.value)

        runBlocking { sesion.ingresar("v1", "1357") }
        assertEquals(EstadoAcceso.ACTIVO, sesion.estado.value)
        assertEquals("Dani", sesion.actual().nombre)
        assertTrue(sesion.actual().puede(Permiso.VENDER))
        assertTrue(!sesion.actual().puede(Permiso.VER_COSTOS_Y_GANANCIAS))

        // Si el dueño/a la desactiva, se cierra su sesión.
        runBlocking { dao.guardar(usuario("v1", "Dani", Rol.VENDEDOR, activo = false)) }
        esperar(sesion, EstadoAcceso.BLOQUEADO)
        assertTrue(falla { runBlocking { sesion.ingresar("v1", "1357") } }.contains("no está activo"))
    }

    @Test
    fun despuesDeCincoErroresHayQueEsperar() {
        var ahora = 1_000L
        val dao = UsuarioDaoFalso()
        runBlocking {
            dao.guardar(usuario("d1", "Ana", Rol.DUENO))
            dao.guardarPin(PinLocalEntity("d1", Pin.calcular("2580"), null, 1L))
        }
        val sesion = SesionLocal(dao) { ahora }
        esperar(sesion, EstadoAcceso.BLOQUEADO)
        repeat(4) { falla { runBlocking { sesion.ingresar("d1", "0000") } } }
        assertTrue(falla { runBlocking { sesion.ingresar("d1", "0000") } }.contains("Esperá"))
        // Ni con el PIN correcto entra mientras dura la espera.
        assertTrue(falla { runBlocking { sesion.ingresar("d1", "2580") } }.contains("Demasiados intentos"))
        ahora += 30_000
        runBlocking { sesion.ingresar("d1", "2580") }
        assertEquals(EstadoAcceso.ACTIVO, sesion.estado.value)
    }

    @Test
    fun conElCodigoDeRecuperacionElDuenoPoneUnPinNuevo() {
        val dao = UsuarioDaoFalso()
        val codigo = "K7MQ-3XPA"
        runBlocking {
            dao.guardar(usuario("d1", "Ana", Rol.DUENO))
            dao.guardarPin(PinLocalEntity("d1", Pin.calcular("2580"), Pin.calcular(Pin.normalizarCodigo(codigo)), 1L))
        }
        val sesion = SesionLocal(dao) { 1_000L }
        esperar(sesion, EstadoAcceso.BLOQUEADO)

        falla { runBlocking { sesion.recuperarDueno("AAAA-BBBB", "9999") } }
        val nuevoCodigo = runBlocking { sesion.recuperarDueno("k7mq 3xpa", "9999") }
        assertTrue(nuevoCodigo != codigo)
        // Todavía no entra: primero tiene que anotar el código nuevo.
        assertEquals(EstadoAcceso.BLOQUEADO, sesion.estado.value)
        falla { runBlocking { sesion.ingresar("d1", "2580") } }
        runBlocking { sesion.ingresar("d1", "9999") }
        assertEquals(EstadoAcceso.ACTIVO, sesion.estado.value)
        // El código viejo ya no sirve; el nuevo sí.
        falla { runBlocking { sesion.recuperarDueno(codigo, "1111") } }
        runBlocking { sesion.recuperarDueno(nuevoCodigo, "1111") }
    }
}
