package com.shalomstore.app.data.sync

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/**
 * Una fila de la base tal como viaja entre el celular y la nube: nombre de columna → valor
 * (Long, Double, String o null; los Boolean de la base son 0/1). Así el motor de sincronización
 * sirve para todas las tablas sin código especial para cada una.
 */
typealias Fila = Map<String, Any?>

/** Columnas de control que tienen todas las tablas que se sincronizan (vienen de SyncMeta). */
object Columnas {
    const val ID = "id"
    const val VERSION = "version"
    const val ACTUALIZADO = "updatedAt"
    const val DISPOSITIVO = "deviceId"
    const val BORRADO = "deleted"
    const val ESTADO_SYNC = "syncState"
    const val HORA_SERVIDOR = "serverUpdatedAt"
}

val Fila.id: String get() = this[Columnas.ID] as String
val Fila.version: Long get() = numero(Columnas.VERSION) ?: 0L
val Fila.actualizado: Long get() = numero(Columnas.ACTUALIZADO) ?: 0L
val Fila.horaServidor: Long? get() = numero(Columnas.HORA_SERVIDOR)
val Fila.borrado: Boolean get() = booleano(Columnas.BORRADO)

fun Fila.numero(columna: String): Long? = (this[columna] as? Number)?.toLong()

fun Fila.booleano(columna: String): Boolean = when (val valor = this[columna]) {
    is Boolean -> valor
    is Number -> valor.toLong() != 0L
    else -> false
}

/** Lo que se guarda en la nube: sin el estado local de sincronización ni la hora (la pone el servidor). */
fun Fila.paraNube(): Fila = this - Columnas.ESTADO_SYNC - Columnas.HORA_SERVIDOR

/** Para guardar una fila como texto (por ejemplo, la versión del servidor en un conflicto). */
object JsonFila {

    fun aTexto(fila: Fila): String = JsonObject(
        fila.mapValues { (_, valor) ->
            when (valor) {
                null -> JsonNull
                is Number -> JsonPrimitive(valor)
                is Boolean -> JsonPrimitive(valor)
                else -> JsonPrimitive(valor.toString())
            }
        },
    ).toString()

    fun desdeTexto(texto: String): Fila = Json.parseToJsonElement(texto).jsonObject.mapValues { (_, elemento) ->
        val primitivo = elemento as? JsonPrimitive
        when {
            primitivo == null || primitivo is JsonNull -> null
            primitivo.isString -> primitivo.content
            else -> primitivo.longOrNull ?: primitivo.doubleOrNull ?: primitivo.booleanOrNull
        }
    }
}
