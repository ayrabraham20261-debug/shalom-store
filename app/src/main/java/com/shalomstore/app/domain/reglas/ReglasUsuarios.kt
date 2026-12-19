package com.shalomstore.app.domain.reglas

import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.Rol
import com.shalomstore.app.core.util.Pin
import com.shalomstore.app.core.util.Reloj
import com.shalomstore.app.core.util.Textos
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.DatosUsuario
import com.shalomstore.app.domain.modelo.Sesion
import com.shalomstore.app.domain.modelo.Usuario

object ReglasUsuarios {

    const val MAX_NOMBRE = 40

    /** Roles que se pueden elegir para un empleado (el dueño/a es uno solo). */
    val ROLES_EMPLEADOS = listOf(Rol.ADMINISTRADOR, Rol.ENCARGADO, Rol.VENDEDOR, Rol.PERSONALIZADO)

    fun validarNombre(nombre: String, otrosNombres: List<String>) {
        val limpio = nombre.trim()
        if (limpio.isEmpty()) throw ErrorDeNegocio("Escribí el nombre.")
        if (limpio.length > MAX_NOMBRE) throw ErrorDeNegocio("El nombre es muy largo (máximo $MAX_NOMBRE letras).")
        if (otrosNombres.any { Textos.normalizar(it) == Textos.normalizar(limpio) }) {
            throw ErrorDeNegocio("Ya hay un usuario que se llama así. Agregá el apellido o una inicial.")
        }
    }

    fun validarPin(pin: String, confirmacion: String = pin) {
        if (!Pin.esValido(pin)) throw ErrorDeNegocio("El PIN tiene que tener entre ${Pin.LARGO_MINIMO} y ${Pin.LARGO_MAXIMO} números.")
        if (pin != confirmacion) throw ErrorDeNegocio("Los dos PIN no son iguales.")
    }

    /** Si los permisos marcados no son los del rol elegido, el rol pasa a "Personalizado". */
    fun rolFinal(rolElegido: Rol, permisos: Set<Permiso>): Rol = when {
        rolElegido == Rol.DUENO -> Rol.DUENO
        rolElegido != Rol.PERSONALIZADO && permisos == rolElegido.permisosPorDefecto() -> rolElegido
        else -> Rol.PERSONALIZADO
    }

    /** Controla quién puede crear o cambiar a quién, y que nadie dé permisos que no tiene. */
    fun validarGestion(editor: Sesion, objetivo: Usuario?, datos: DatosUsuario) {
        if (!editor.puede(Permiso.GESTIONAR_USUARIOS)) throw ErrorDeNegocio("Tu usuario no puede gestionar usuarios.")
        val esElDueno = objetivo?.esDueno == true
        if (datos.rol == Rol.DUENO && !esElDueno) throw ErrorDeNegocio("Solo puede haber un dueño/a.")
        if (esElDueno && datos.rol != Rol.DUENO) throw ErrorDeNegocio("El dueño/a no puede cambiar de rol.")
        if (esElDueno && editor.rol != Rol.DUENO) throw ErrorDeNegocio("Solo el dueño/a puede cambiar su propio perfil.")
        if (esElDueno && !datos.activo) throw ErrorDeNegocio("El dueño/a no se puede desactivar.")
        if (objetivo != null && objetivo.id == editor.usuarioId && !datos.activo) {
            throw ErrorDeNegocio("No podés desactivar tu propio usuario.")
        }
        // Solo se controlan los permisos que se agregan: los que ya tenía la persona pueden quedar.
        val agregados = datos.permisos - (objetivo?.permisos ?: emptySet())
        val sinPermiso = agregados.filterNot { editor.puede(it) }
        if (sinPermiso.isNotEmpty()) {
            throw ErrorDeNegocio("No podés dar permisos que vos no tenés: ${sinPermiso.joinToString { it.descripcion.lowercase() }}.")
        }
    }

    /** Quién puede cambiarle el PIN a quién. */
    fun validarCambioDePin(editor: Sesion, objetivo: Usuario) {
        val esUnoMismo = objetivo.id == editor.usuarioId
        if (esUnoMismo) return
        if (!editor.puede(Permiso.GESTIONAR_USUARIOS)) throw ErrorDeNegocio("Solo podés cambiar tu propio PIN.")
        if (objetivo.esDueno) throw ErrorDeNegocio("Solo el dueño/a puede cambiar su PIN.")
    }

    /** "PAGO_ANULADO" → "Pago anulado". */
    fun textoAccion(accion: String): String =
        accion.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}

/**
 * Frena a quien prueba PIN al azar: después de 5 errores seguidos hay que esperar
 * 30 segundos, y cada error más duplica la espera (hasta 8 minutos).
 */
class ControlIntentos(private val reloj: Reloj) {

    private val fallos = mutableMapOf<String, Int>()
    private val esperarHasta = mutableMapOf<String, Long>()

    /** Milisegundos que faltan para poder probar de nuevo (0 = ya se puede). */
    @Synchronized
    fun espera(clave: String): Long = ((esperarHasta[clave] ?: 0L) - reloj.ahora()).coerceAtLeast(0L)

    @Synchronized
    fun fallo(clave: String) {
        val cantidad = (fallos[clave] ?: 0) + 1
        fallos[clave] = cantidad
        if (cantidad >= ERRORES_LIBRES) {
            val factor = 1L shl (cantidad - ERRORES_LIBRES).coerceAtMost(4)
            esperarHasta[clave] = reloj.ahora() + ESPERA_BASE_MS * factor
        }
    }

    @Synchronized
    fun exito(clave: String) {
        fallos.remove(clave)
        esperarHasta.remove(clave)
    }

    companion object {
        const val ERRORES_LIBRES = 5
        const val ESPERA_BASE_MS = 30_000L
    }
}
