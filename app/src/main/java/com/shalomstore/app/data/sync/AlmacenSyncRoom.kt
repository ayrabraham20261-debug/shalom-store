package com.shalomstore.app.data.sync

import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.shalomstore.app.core.util.Reloj
import com.shalomstore.app.data.local.ShalomDatabase
import com.shalomstore.app.data.local.entidades.EstadoSync
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * La base Room vista como filas genéricas, para el motor de sincronización.
 * Usa SQL directo (dentro de transacciones de Room, así las pantallas se actualizan solas).
 */
@Singleton
class AlmacenSyncRoom @Inject constructor(
    private val db: ShalomDatabase,
    private val reloj: Reloj,
) : AlmacenSync {

    private val sql get() = db.openHelper.writableDatabase
    private val columnasPorTabla = ConcurrentHashMap<String, Set<String>>()

    override suspend fun pendientes(tabla: String, limite: Int): List<Fila> = db.withTransaction {
        sql.query(
            "SELECT * FROM `${validar(tabla)}` WHERE syncState = ? ORDER BY updatedAt LIMIT ?",
            arrayOf(EstadoSync.PENDIENTE.name, limite),
        ).use(::leerTodas)
    }

    override suspend fun marcarSubidas(tabla: String, filas: List<Fila>) {
        db.withTransaction {
            filas.forEach { fila ->
                sql.execSQL(
                    "UPDATE `${validar(tabla)}` SET syncState = ? WHERE id = ? AND version = ? AND syncState = ?",
                    arrayOf(EstadoSync.SINCRONIZADO.name, fila.id, fila.version, EstadoSync.PENDIENTE.name),
                )
            }
        }
    }

    override suspend fun marcarConflictos(tabla: String, conflictos: List<Pair<Fila, Fila>>) {
        db.withTransaction {
            conflictos.forEach { (fila, servidor) ->
                // La fila queda en conflicto y "ve" la versión del servidor: al resolverla, el cambio avanza.
                sql.execSQL(
                    "UPDATE `${validar(tabla)}` SET syncState = ?, serverUpdatedAt = ? WHERE id = ? AND version = ?",
                    arrayOf(EstadoSync.CONFLICTO.name, servidor.horaServidor, fila.id, fila.version),
                )
                guardarConflicto(tabla, servidor)
            }
        }
    }

    override suspend fun aplicar(tabla: String, filas: List<Fila>): Int = db.withTransaction {
        val nombre = validar(tabla)
        val columnas = columnas(nombre)
        var cambios = 0
        for (remota in filas) {
            val nueva = remota.filterKeys { it in columnas && it != Columnas.ESTADO_SYNC }
                .mapValues { (_, valor) -> aSqlite(valor) } + (Columnas.ESTADO_SYNC to EstadoSync.SINCRONIZADO.name)
            val actual = sql.query("SELECT * FROM `$nombre` WHERE id = ?", arrayOf(remota.id)).use { c ->
                if (c.moveToFirst()) leer(c) else null
            }
            try {
                when (ReglasSync.accionAlBajar(actual, nueva)) {
                    AccionAlBajar.INSERTAR -> insertar(nombre, nueva)
                    AccionAlBajar.ACTUALIZAR -> actualizar(nombre, nueva)
                    AccionAlBajar.NADA -> continue
                }
                cambios++
            } catch (e: SQLiteConstraintException) {
                // Por ejemplo, un número de caja repetido: no se pisa nada y queda anotado para revisar.
                guardarConflicto(nombre, remota)
            }
        }
        cambios
    }

    override suspend fun cursor(tabla: String): Long = db.withTransaction {
        sql.query("SELECT ultimoServerUpdatedAt FROM sync_cursores WHERE coleccion = ?", arrayOf(tabla)).use { c ->
            if (c.moveToFirst()) c.getLong(0) else 0L
        }
    }

    override suspend fun guardarCursor(tabla: String, hora: Long) {
        db.withTransaction {
            sql.execSQL(
                "INSERT OR REPLACE INTO sync_cursores (coleccion, ultimoServerUpdatedAt, ultimaSincronizacion) VALUES (?, ?, ?)",
                arrayOf(tabla, hora, reloj.ahora()),
            )
        }
    }

    override suspend fun contarPendientes(): Int = db.withTransaction {
        TablasSync.TODAS.sumOf { tabla ->
            sql.query("SELECT COUNT(*) FROM `${tabla.nombre}` WHERE syncState = ?", arrayOf(EstadoSync.PENDIENTE.name)).use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }
        }
    }

    // ---------------------------------------------------------------------------------------------

    private fun guardarConflicto(tabla: String, servidor: Fila) {
        sql.execSQL(
            "INSERT OR REPLACE INTO conflictos_sync (id, tabla, filaId, datosServidor, detectado) VALUES (?, ?, ?, ?, ?)",
            arrayOf("$tabla/${servidor.id}", tabla, servidor.id, JsonFila.aTexto(servidor), reloj.ahora()),
        )
    }

    private fun insertar(tabla: String, fila: Fila) {
        val columnas = fila.keys.toList()
        sql.execSQL(
            "INSERT INTO `$tabla` (${columnas.joinToString { "`$it`" }}) VALUES (${columnas.joinToString { "?" }})",
            columnas.map { fila[it] }.toTypedArray(),
        )
    }

    private fun actualizar(tabla: String, fila: Fila) {
        val columnas = fila.keys.filter { it != Columnas.ID }
        sql.execSQL(
            "UPDATE `$tabla` SET ${columnas.joinToString { "`$it` = ?" }} WHERE id = ?",
            (columnas.map { fila[it] } + fila.id).toTypedArray(),
        )
    }

    /** Columnas reales de la tabla: lo que venga de una versión más nueva de la app y no exista acá, se ignora. */
    private fun columnas(tabla: String): Set<String> = columnasPorTabla.getOrPut(tabla) {
        sql.query("PRAGMA table_info(`$tabla`)").use { c ->
            val indice = c.getColumnIndexOrThrow("name")
            buildSet { while (c.moveToNext()) add(c.getString(indice)!!) }
        }
    }

    private fun validar(tabla: String): String {
        require(tabla in TablasSync.NOMBRES) { "Tabla que no se sincroniza: $tabla" }
        return tabla
    }

    private fun aSqlite(valor: Any?): Any? = when (valor) {
        is Boolean -> if (valor) 1L else 0L
        is Int -> valor.toLong()
        else -> valor
    }

    private fun leerTodas(c: Cursor): List<Fila> = buildList { while (c.moveToNext()) add(leer(c)) }

    private fun leer(c: Cursor): Fila = buildMap {
        for (i in 0 until c.columnCount) {
            put(
                c.getColumnName(i),
                when (c.getType(i)) {
                    Cursor.FIELD_TYPE_NULL -> null
                    Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                    Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                    Cursor.FIELD_TYPE_BLOB -> c.getBlob(i)
                    else -> c.getString(i)
                },
            )
        }
    }
}
