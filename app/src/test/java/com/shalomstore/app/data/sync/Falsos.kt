package com.shalomstore.app.data.sync

import com.shalomstore.app.data.local.entidades.EstadoSync

/**
 * Nube de mentira en memoria. Como Firestore en un lote, todas las filas de una misma subida
 * reciben la misma hora del servidor (eso prueba que no se pierden filas al paginar).
 */
class ServidorFalso : ServidorRemoto {
    private val colecciones = mutableMapOf<String, MutableMap<String, Fila>>()
    private var reloj = 1_000L
    private var siguienteNumero = 1
    var desconectado = false

    fun fila(tabla: String, id: String): Fila? = colecciones[tabla]?.get(id)
    fun cantidad(tabla: String): Int = colecciones[tabla]?.size ?: 0

    override suspend fun subir(tabla: String, filas: List<Fila>, mezclar: (servidor: Fila?, local: Fila) -> Fila?) {
        if (desconectado) error("Sin conexión")
        val hora = ++reloj
        val coleccion = colecciones.getOrPut(tabla) { mutableMapOf() }
        filas.forEach { local ->
            val guardar = mezclar(coleccion[local.id], local) ?: return@forEach
            coleccion[local.id] = guardar + (Columnas.HORA_SERVIDOR to hora)
        }
    }

    override suspend fun bajar(tabla: String, desde: Posicion, limite: Int): List<Fila> {
        if (desconectado) error("Sin conexión")
        return colecciones[tabla].orEmpty().values
            .filter { Posicion(it.horaServidor!!, it.id) > desde }
            .sortedWith(compareBy({ it.horaServidor }, { it.id }))
            .take(limite)
    }

    override suspend fun reservarBloque(tamano: Int, minimo: Int): IntRange {
        val desde = maxOf(siguienteNumero, minimo)
        siguienteNumero = desde + tamano
        return desde until siguienteNumero
    }
}

/** La hora de verdad, la misma para todos los celulares de una prueba. */
class RelojCompartido {
    private var ahora = 0L
    fun avanzar(): Long = ++ahora
}

/** Celular de mentira: las tablas son mapas en memoria y los cambios se hacen como en SyncMeta. */
class CelularFalso(private val nombre: String, private val reloj: RelojCompartido) : AlmacenSync {
    private val tablas = mutableMapOf<String, MutableMap<String, Fila>>()
    private val cursores = mutableMapOf<String, Long>()
    val conflictos = mutableMapOf<String, Fila>()

    fun fila(tabla: String, id: String): Fila? = tablas[tabla]?.get(id)
    fun filas(tabla: String): List<Fila> = tablas[tabla].orEmpty().values.toList()
    fun estado(tabla: String, id: String): String? = fila(tabla, id)?.get(Columnas.ESTADO_SYNC) as String?

    /** Lo que ve la persona: la fila sin los datos de sincronización. */
    fun datos(tabla: String, id: String): Fila? = fila(tabla, id)?.paraNube()?.minus(Columnas.VERSION)

    fun crear(tabla: String, id: String, datos: Map<String, Any?>) {
        tablas.getOrPut(tabla) { mutableMapOf() }[id] = datos + mapOf(
            Columnas.ID to id,
            Columnas.VERSION to 1L,
            Columnas.ACTUALIZADO to reloj.avanzar(),
            Columnas.DISPOSITIVO to nombre,
            Columnas.BORRADO to 0L,
            Columnas.ESTADO_SYNC to EstadoSync.PENDIENTE.name,
            Columnas.HORA_SERVIDOR to null,
        )
    }

    /** Como SyncMeta.modificado: sube la versión y queda pendiente (sin tocar la hora del servidor vista). */
    fun modificar(tabla: String, id: String, cambios: Map<String, Any?>) {
        val actual = fila(tabla, id)!!
        tablas.getValue(tabla)[id] = actual + cambios + mapOf(
            Columnas.VERSION to actual.version + 1,
            Columnas.ACTUALIZADO to reloj.avanzar(),
            Columnas.DISPOSITIVO to nombre,
            Columnas.ESTADO_SYNC to EstadoSync.PENDIENTE.name,
        )
    }

    override suspend fun pendientes(tabla: String, limite: Int): List<Fila> =
        filas(tabla).filter { it[Columnas.ESTADO_SYNC] == EstadoSync.PENDIENTE.name }.sortedBy { it.actualizado }.take(limite)

    override suspend fun marcarSubidas(tabla: String, filas: List<Fila>) {
        filas.forEach { subida ->
            val actual = fila(tabla, subida.id) ?: return@forEach
            if (actual.version == subida.version && actual[Columnas.ESTADO_SYNC] == EstadoSync.PENDIENTE.name) {
                tablas.getValue(tabla)[subida.id] = actual + (Columnas.ESTADO_SYNC to EstadoSync.SINCRONIZADO.name)
            }
        }
    }

    override suspend fun marcarConflictos(tabla: String, conflictos: List<Pair<Fila, Fila>>) {
        conflictos.forEach { (local, servidor) ->
            val actual = fila(tabla, local.id) ?: return@forEach
            if (actual.version == local.version) {
                tablas.getValue(tabla)[local.id] = actual + mapOf(
                    Columnas.ESTADO_SYNC to EstadoSync.CONFLICTO.name,
                    Columnas.HORA_SERVIDOR to servidor.horaServidor,
                )
            }
            this.conflictos["$tabla/${local.id}"] = servidor
        }
    }

    override suspend fun aplicar(tabla: String, filas: List<Fila>): Int {
        var cambios = 0
        filas.forEach { remota ->
            val nueva = remota + (Columnas.ESTADO_SYNC to EstadoSync.SINCRONIZADO.name)
            when (ReglasSync.accionAlBajar(fila(tabla, remota.id), nueva)) {
                AccionAlBajar.INSERTAR, AccionAlBajar.ACTUALIZAR -> {
                    tablas.getOrPut(tabla) { mutableMapOf() }[remota.id] = nueva
                    cambios++
                }
                AccionAlBajar.NADA -> Unit
            }
        }
        return cambios
    }

    override suspend fun cursor(tabla: String): Long = cursores[tabla] ?: 0L
    override suspend fun guardarCursor(tabla: String, hora: Long) {
        cursores[tabla] = hora
    }

    override suspend fun contarPendientes(): Int =
        tablas.values.sumOf { t -> t.values.count { it[Columnas.ESTADO_SYNC] == EstadoSync.PENDIENTE.name } }
}
