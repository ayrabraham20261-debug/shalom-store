package com.shalomstore.app.domain.modelo

import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.Rol
import com.shalomstore.app.core.modelo.tienePermiso

/** Una persona de la tienda (dueño/a o empleado/a). */
data class Usuario(
    val id: String,
    val nombre: String,
    val rol: Rol,
    val permisos: Set<Permiso>,
    val activo: Boolean,
    /** Si tiene PIN en este celular (puede entrar acá). */
    val tienePin: Boolean,
) {
    val esDueno: Boolean get() = rol == Rol.DUENO
    fun puede(permiso: Permiso): Boolean = tienePermiso(rol, permisos, permiso)
}

data class DatosUsuario(
    val nombre: String,
    val rol: Rol,
    val permisos: Set<Permiso>,
    val activo: Boolean = true,
)

/** Cómo está el acceso a la app en este celular. */
enum class EstadoAcceso {
    /** Leyendo la base de datos al abrir. */
    CARGANDO,

    /** Sin perfiles: la app se usa como dueño/a, sin PIN. */
    LIBRE,

    /** Hay perfiles y nadie entró: se muestra "¿Quién usa el celular?". */
    BLOQUEADO,

    /** Alguien entró con su PIN. */
    ACTIVO,
}

/** Una línea del registro de cambios (auditoría). */
data class RegistroCambio(
    val id: String,
    val fecha: Long,
    val usuario: String,
    val accion: String,
    val entidad: String,
    val detalle: String?,
)
