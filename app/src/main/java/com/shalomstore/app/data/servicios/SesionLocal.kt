package com.shalomstore.app.data.servicios

import com.shalomstore.app.core.modelo.Rol
import com.shalomstore.app.core.util.Pin
import com.shalomstore.app.core.util.Reloj
import com.shalomstore.app.data.local.dao.UsuarioDao
import com.shalomstore.app.data.local.entidades.PinLocalEntity
import com.shalomstore.app.data.local.entidades.UsuarioEntity
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.EstadoAcceso
import com.shalomstore.app.domain.modelo.Sesion
import com.shalomstore.app.domain.modelo.Usuario
import com.shalomstore.app.domain.reglas.ControlIntentos
import com.shalomstore.app.domain.reglas.ReglasUsuarios
import com.shalomstore.app.domain.repositorio.AccesoRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

internal fun UsuarioEntity.aDominio(tienePin: Boolean) = Usuario(
    id = id,
    nombre = nombre,
    rol = rol,
    permisos = permisos,
    activo = activo,
    tienePin = tienePin,
)

/**
 * Quién está usando la app en este celular.
 * - Sin perfiles (nadie puso PIN): se usa como dueño/a, sin pedir nada.
 * - Con perfiles: al abrir la app se elige quién la usa y se pone el PIN.
 *   El PIN se pide de nuevo cada vez que la app se abre de cero o se toca "Cambiar de usuario".
 */
@Singleton
class SesionLocal @Inject constructor(
    private val dao: UsuarioDao,
    private val reloj: Reloj,
) : SesionRepositorio, AccesoRepositorio {

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val intentos = ControlIntentos(reloj)
    private val activoId = MutableStateFlow<String?>(null)
    private var perfiles: List<UsuarioEntity> = emptyList()

    private val _sesion = MutableStateFlow(Sesion.SIN_ACCESO)
    override val sesion: StateFlow<Sesion> = _sesion.asStateFlow()

    private val _estado = MutableStateFlow(EstadoAcceso.CARGANDO)
    override val estado: StateFlow<EstadoAcceso> = _estado.asStateFlow()

    init {
        alcance.launch {
            combine(dao.observarUsuarios(), dao.observarIdsConPin(), activoId) { usuarios, conPin, id ->
                val ids = conPin.toSet()
                Pair(usuarios.filter { it.activo && it.id in ids }, id)
            }.collect { (lista, _) -> recalcular(lista) }
        }
    }

    @Synchronized
    private fun recalcular(lista: List<UsuarioEntity>) {
        perfiles = lista
        if (lista.isEmpty()) {
            publicar(Sesion.DUENO_LOCAL, EstadoAcceso.LIBRE)
            return
        }
        // Se usa quién está elegido AHORA (no el dato que trajo la emisión, que puede ser viejo):
        // así "Cambiar de usuario" nunca queda pisado por una actualización atrasada.
        var elegido = activoId.value
        // El dueño/a acaba de activar los perfiles en este celular: sigue adentro, ya puso su PIN.
        if (elegido == null && _estado.value == EstadoAcceso.LIBRE) {
            elegido = lista.firstOrNull { it.rol == Rol.DUENO }?.id
            activoId.value = elegido
        }
        val actual = lista.firstOrNull { it.id == elegido }
        if (actual == null) {
            if (activoId.value != null) activoId.value = null
            publicar(Sesion.SIN_ACCESO, EstadoAcceso.BLOQUEADO)
        } else {
            publicar(Sesion(actual.id, actual.nombre, actual.rol, actual.permisos), EstadoAcceso.ACTIVO)
        }
    }

    /** Primero la sesión y después el estado, así la pantalla siempre lee la sesión correcta. */
    private fun publicar(sesion: Sesion, estado: EstadoAcceso) {
        _sesion.value = sesion
        _estado.value = estado
    }

    override fun observarPerfiles(): Flow<List<Usuario>> =
        combine(dao.observarUsuarios(), dao.observarIdsConPin()) { usuarios, conPin ->
            val ids = conPin.toSet()
            usuarios.filter { it.activo && it.id in ids }.map { it.aDominio(tienePin = true) }
        }

    override suspend fun ingresar(usuarioId: String, pin: String) = withContext(Dispatchers.Default) {
        esperarSiHaceFalta(usuarioId)
        val usuario = dao.usuario(usuarioId)?.takeIf { it.activo } ?: throw ErrorDeNegocio("Ese usuario no está activo.")
        val guardado = dao.pin(usuarioId) ?: throw ErrorDeNegocio("Ese usuario no tiene PIN en este celular.")
        if (!Pin.verificar(pin, guardado.pinHash)) {
            intentos.fallo(usuarioId)
            val espera = intentos.espera(usuarioId)
            throw ErrorDeNegocio(if (espera > 0) "PIN incorrecto. Esperá ${segundos(espera)} para probar de nuevo." else "PIN incorrecto.")
        }
        intentos.exito(usuarioId)
        synchronized(this@SesionLocal) {
            activoId.value = usuario.id
            publicar(Sesion(usuario.id, usuario.nombre, usuario.rol, usuario.permisos), EstadoAcceso.ACTIVO)
        }
    }

    override suspend fun recuperarDueno(codigo: String, pinNuevo: String): String = withContext(Dispatchers.Default) {
        esperarSiHaceFalta(CLAVE_RECUPERACION)
        ReglasUsuarios.validarPin(pinNuevo)
        val dueno = dao.dueno() ?: throw ErrorDeNegocio("No hay dueño/a configurado.")
        val guardado = dao.pin(dueno.id)?.recuperacionHash ?: throw ErrorDeNegocio("No hay código de recuperación guardado.")
        if (!Pin.verificar(Pin.normalizarCodigo(codigo), guardado)) {
            intentos.fallo(CLAVE_RECUPERACION)
            throw ErrorDeNegocio("El código no es correcto.")
        }
        intentos.exito(CLAVE_RECUPERACION)
        intentos.exito(dueno.id)
        val nuevoCodigo = Pin.codigoRecuperacion()
        dao.guardarPin(
            PinLocalEntity(
                usuarioId = dueno.id,
                pinHash = Pin.calcular(pinNuevo),
                recuperacionHash = Pin.calcular(Pin.normalizarCodigo(nuevoCodigo)),
                actualizado = reloj.ahora(),
            ),
        )
        // No entra solo: primero se muestra el código nuevo para que lo anote.
        nuevoCodigo
    }

    @Synchronized
    override fun bloquear() {
        if (perfiles.isEmpty()) return
        activoId.value = null
        publicar(Sesion.SIN_ACCESO, EstadoAcceso.BLOQUEADO)
    }

    private fun esperarSiHaceFalta(clave: String) {
        val espera = intentos.espera(clave)
        if (espera > 0) throw ErrorDeNegocio("Demasiados intentos. Esperá ${segundos(espera)} y probá de nuevo.")
    }

    private fun segundos(ms: Long): String {
        val total = (ms + 999) / 1000
        return if (total >= 60) "${(total + 59) / 60} min" else "$total segundos"
    }

    private companion object {
        const val CLAVE_RECUPERACION = "recuperacion"
    }
}
