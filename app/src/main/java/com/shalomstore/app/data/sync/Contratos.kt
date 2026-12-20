package com.shalomstore.app.data.sync

/** Posición en la lista de cambios de una colección: hora del servidor y, para desempatar, el id. */
data class Posicion(val hora: Long, val id: String) : Comparable<Posicion> {
    override fun compareTo(other: Posicion): Int = compareValuesBy(this, other, { it.hora }, { it.id })
}

/**
 * La nube, sin atarse a un servicio. En la etapa 8 la implementa Cloud Firestore;
 * en las pruebas, un servidor de mentira en memoria.
 */
interface ServidorRemoto {

    /**
     * Para cada fila: lee la versión del servidor (o null si no existe), aplica [mezclar] y, si
     * devuelve una fila, la guarda poniendo la hora del servidor en "serverUpdatedAt".
     */
    suspend fun subir(tabla: String, filas: List<Fila>, mezclar: (servidor: Fila?, local: Fila) -> Fila?)

    /** Filas cambiadas después de [desde], ordenadas por hora del servidor y por id. */
    suspend fun bajar(tabla: String, desde: Posicion, limite: Int): List<Fila>

    /** Reserva [tamano] números de caja seguidos, desde [minimo] o más. Dos celulares nunca reciben el mismo. */
    suspend fun reservarBloque(tamano: Int, minimo: Int): IntRange
}

/** La base del celular, vista por el motor de sincronización. */
interface AlmacenSync {
    suspend fun pendientes(tabla: String, limite: Int): List<Fila>

    /** Quedan sincronizadas solo si no cambiaron mientras se subían (misma versión). */
    suspend fun marcarSubidas(tabla: String, filas: List<Fila>)

    /** Pares (fila del celular, fila del servidor) que no se pudieron mezclar solos. */
    suspend fun marcarConflictos(tabla: String, conflictos: List<Pair<Fila, Fila>>)

    /** Aplica filas que vinieron de la nube. Devuelve cuántas cambiaron algo en el celular. */
    suspend fun aplicar(tabla: String, filas: List<Fila>): Int

    suspend fun cursor(tabla: String): Long
    suspend fun guardarCursor(tabla: String, hora: Long)
    suspend fun contarPendientes(): Int
}
