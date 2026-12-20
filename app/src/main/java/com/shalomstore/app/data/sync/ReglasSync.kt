package com.shalomstore.app.data.sync

import com.shalomstore.app.core.modelo.EstadoItem
import com.shalomstore.app.data.local.entidades.EstadoSync

/** Qué guardar en el servidor después de mezclar. [guardar] null = no hace falta escribir. */
data class Mezcla(val guardar: Fila?, val conflicto: Boolean = false)

/** Qué hacer con una fila que llega de la nube. */
enum class AccionAlBajar { INSERTAR, ACTUALIZAR, NADA }

/**
 * Reglas de sincronización, en Kotlin puro (con pruebas automáticas).
 *
 * Cada fila del celular guarda en "serverUpdatedAt" la hora de la última versión del servidor que vio.
 * Si al subir el servidor sigue en esa misma versión, el cambio avanza sin discusión. Si no, alguien más
 * la cambió mientras tanto y se aplican las reglas de mezcla de cada tabla.
 */
object ReglasSync {

    fun mezclar(tabla: TablaSync, servidor: Fila?, local: Fila): Mezcla {
        val nueva = local.paraNube()
        if (servidor == null) return Mezcla(nueva)
        val base = local.horaServidor
        if (base != null && base == servidor.horaServidor) return Mezcla(nueva)

        val actual = servidor.paraNube()
        val resultado = when (tabla.tipo) {
            TipoMezcla.SOLO_AGREGAR -> return Mezcla(null)
            TipoMezcla.ULTIMO_GANA -> ultimoGana(actual, nueva)
            TipoMezcla.PAGO -> if (local.booleano("anulado") && !actual.booleano("anulado")) nueva else actual
            TipoMezcla.PRENDA -> prenda(actual, nueva) ?: return Mezcla(null, conflicto = true)
        }
        if (resultado == actual) return Mezcla(null)
        // Lo mezclado queda por delante de las dos versiones.
        return Mezcla(resultado + (Columnas.VERSION to maxOf(actual.version, nueva.version) + 1))
    }

    /** Gana la fila con más cambios; si empatan, la modificada más tarde. Un borrado no se deshace. */
    fun ultimoGana(a: Fila, b: Fila): Fila {
        val ganador = if (comparar(b, a) > 0) b else a
        return ganador + (Columnas.BORRADO to if (a.borrado || b.borrado) 1L else 0L)
    }

    private fun comparar(x: Fila, y: Fila): Int =
        compareValuesBy(x, y, { it.version }, { it.actualizado }, { it[Columnas.DISPOSITIVO] as? String })

    /** El estado solo avanza. Entregada contra cancelada no se decide sola: devuelve null (conflicto). */
    private fun prenda(servidor: Fila, local: Fila): Fila? {
        val enServidor = EstadoItem.valueOf(servidor["estado"] as String)
        val enCelular = EstadoItem.valueOf(local["estado"] as String)
        val final = EstadoItem.resolverConflicto(enServidor, enCelular) ?: return null
        // Los datos que acompañan al estado (motivo, fecha de cierre, entrega) vienen de la misma fila.
        val base = when {
            enServidor == enCelular -> ultimoGana(servidor, local)
            final == enCelular -> local
            else -> servidor
        }
        return base + (Columnas.BORRADO to if (servidor.borrado || local.borrado) 1L else 0L)
    }

    /**
     * Al bajar: si la fila no está, se agrega; si está sincronizada y cambió, se actualiza.
     * Nunca se pisan cambios del celular que todavía no se subieron, ni filas en conflicto.
     */
    fun accionAlBajar(actual: Fila?, nueva: Fila): AccionAlBajar = when {
        actual == null -> AccionAlBajar.INSERTAR
        actual[Columnas.ESTADO_SYNC] != EstadoSync.SINCRONIZADO.name -> AccionAlBajar.NADA
        nueva.all { (columna, valor) -> actual[columna] == valor } -> AccionAlBajar.NADA
        else -> AccionAlBajar.ACTUALIZAR
    }
}
