package com.shalomstore.app.data.sync

data class ResultadoSync(
    val subidas: Int,
    val bajadas: Int,
    val conflictos: Int,
    val pendientes: Int,
)

/**
 * Una vuelta de sincronización: primero sube lo pendiente de este celular (mezclando en el servidor)
 * y después baja lo que cambiaron los demás. Se puede cortar en cualquier momento: lo que no llegó
 * a subirse sigue pendiente y lo que no se bajó se baja en la próxima vuelta.
 */
class MotorSync(
    private val local: AlmacenSync,
    private val remoto: ServidorRemoto,
    private val tablas: List<TablaSync> = TablasSync.TODAS,
    private val lote: Int = LOTE,
) {

    suspend fun sincronizar(verPrivadas: Boolean): ResultadoSync {
        var subidas = 0
        var conflictos = 0
        for (tabla in tablas) {
            val (cantidad, enConflicto) = subir(tabla)
            subidas += cantidad
            conflictos += enConflicto
        }
        var bajadas = 0
        for (tabla in tablas) {
            if (tabla.privada && !verPrivadas) continue
            bajadas += bajar(tabla)
        }
        return ResultadoSync(subidas, bajadas, conflictos, local.contarPendientes())
    }

    private suspend fun subir(tabla: TablaSync): Pair<Int, Int> {
        var subidas = 0
        var conflictos = 0
        val vistas = mutableSetOf<Pair<String, Long>>()
        while (true) {
            // Una fila que cambió mientras se subía vuelve con otra versión y se sube de nuevo.
            val filas = local.pendientes(tabla.nombre, lote).filter { (it.id to it.version) !in vistas }
            if (filas.isEmpty()) break
            val delServidor = mutableMapOf<String, Fila>()
            remoto.subir(tabla.nombre, filas) { servidor, fila ->
                val mezcla = ReglasSync.mezclar(tabla, servidor, fila)
                if (mezcla.conflicto && servidor != null) delServidor[fila.id] = servidor else delServidor.remove(fila.id)
                mezcla.guardar
            }
            val (enConflicto, subidasOk) = filas.partition { it.id in delServidor }
            local.marcarSubidas(tabla.nombre, subidasOk)
            if (enConflicto.isNotEmpty()) {
                local.marcarConflictos(tabla.nombre, enConflicto.map { it to delServidor.getValue(it.id) })
            }
            filas.forEach { vistas += it.id to it.version }
            subidas += subidasOk.size
            conflictos += enConflicto.size
        }
        return subidas to conflictos
    }

    private suspend fun bajar(tabla: TablaSync): Int {
        val guardado = local.cursor(tabla.nombre)
        // Se vuelve a mirar un margen hacia atrás por si algún cambio llegó tarde al servidor.
        var desde = Posicion((guardado - MARGEN_MS).coerceAtLeast(0L), "")
        var maximo = guardado
        var cambios = 0
        while (true) {
            val pagina = remoto.bajar(tabla.nombre, desde, lote)
            if (pagina.isEmpty()) break
            cambios += local.aplicar(tabla.nombre, pagina)
            val ultima = pagina.last()
            desde = Posicion(ultima.horaServidor ?: break, ultima.id)
            maximo = maxOf(maximo, desde.hora)
            if (pagina.size < lote) break
        }
        if (maximo != guardado) local.guardarCursor(tabla.nombre, maximo)
        return cambios
    }

    companion object {
        const val LOTE = 200
        const val MARGEN_MS = 5 * 60 * 1000L
    }
}
