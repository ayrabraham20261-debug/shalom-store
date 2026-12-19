package com.shalomstore.app.domain.modelo

import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.Rol
import com.shalomstore.app.core.modelo.tienePermiso
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ConfigTienda(
    val nombre: String = "SHALOM STORE",
    /** Días para pagar lo apartado antes de que la caja se marque como vencida. */
    val diasLimiteApartado: Int = 7,
    /** Los números menores a este quedan para clientes que ya tenían número. */
    val inicioNumeracionAutomatica: Int = 1,
    val tamanoBloqueNumeracion: Int = 10,
)

/** Quién está usando la app y qué puede hacer. Sin perfiles con PIN, el celular es del dueño/a. */
data class Sesion(
    val usuarioId: String?,
    val nombre: String,
    val rol: Rol,
    val permisos: Set<Permiso>,
) {
    fun puede(permiso: Permiso): Boolean = tienePermiso(rol, permisos, permiso)

    companion object {
        val DUENO_LOCAL = Sesion(
            usuarioId = null,
            nombre = "Dueño/a",
            rol = Rol.DUENO,
            permisos = Permiso.entries.toSet(),
        )

        /** Celular bloqueado: nadie entró todavía con su PIN. No puede hacer nada. */
        val SIN_ACCESO = Sesion(
            usuarioId = null,
            nombre = "Sin usuario",
            rol = Rol.PERSONALIZADO,
            permisos = emptySet(),
        )
    }
}

/** Períodos para reportes y listados. */
enum class Periodo(val etiqueta: String) {
    HOY("Hoy"),
    SEMANA("Esta semana"),
    MES("Este mes"),
    MES_ANTERIOR("Mes anterior"),
    TODO("Todo");

    /** Rango [desde, hasta) en milisegundos. */
    fun rango(ahora: Long, zona: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
        val hoy = Instant.ofEpochMilli(ahora).atZone(zona).toLocalDate()
        fun inicio(dia: LocalDate): Long = dia.atStartOfDay(zona).toInstant().toEpochMilli()
        return when (this) {
            HOY -> inicio(hoy) to inicio(hoy.plusDays(1))
            SEMANA -> {
                val lunes = hoy.with(DayOfWeek.MONDAY)
                inicio(lunes) to inicio(lunes.plusWeeks(1))
            }
            MES -> {
                val primero = hoy.withDayOfMonth(1)
                inicio(primero) to inicio(primero.plusMonths(1))
            }
            MES_ANTERIOR -> {
                val primero = hoy.withDayOfMonth(1).minusMonths(1)
                inicio(primero) to inicio(primero.plusMonths(1))
            }
            TODO -> 0L to Long.MAX_VALUE
        }
    }
}
