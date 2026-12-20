package com.shalomstore.app.data.sync

/** Cómo se resuelve cuando dos celulares cambiaron la misma fila sin conexión. */
enum class TipoMezcla {
    /** Gana la fila con más cambios (y si empatan, la más reciente). Un borrado no se deshace. */
    ULTIMO_GANA,

    /** Filas que solo se agregan (movimientos, auditoría): nunca chocan. */
    SOLO_AGREGAR,

    /** Prendas de una caja: el estado solo avanza; "entregada" contra "cancelada" lo decide una persona. */
    PRENDA,

    /** Pagos: no se modifican; una anulación no se deshace. */
    PAGO,
}

data class TablaSync(
    val nombre: String,
    val tipo: TipoMezcla,
    /** Costos: solo se bajan a los celulares con permiso para verlos. */
    val privada: Boolean = false,
)

object TablasSync {

    /** Ordenadas de "padres" a "hijos": otro celular recibe primero lo que necesita para mostrar el resto. */
    val TODAS: List<TablaSync> = listOf(
        TablaSync("tienda", TipoMezcla.ULTIMO_GANA),
        TablaSync("usuarios", TipoMezcla.ULTIMO_GANA),
        TablaSync("fotos", TipoMezcla.ULTIMO_GANA),
        TablaSync("clientes", TipoMezcla.ULTIMO_GANA),
        TablaSync("categorias", TipoMezcla.ULTIMO_GANA),
        TablaSync("productos", TipoMezcla.ULTIMO_GANA),
        TablaSync("variantes", TipoMezcla.ULTIMO_GANA),
        TablaSync("transmisiones", TipoMezcla.ULTIMO_GANA),
        TablaSync("entregas", TipoMezcla.ULTIMO_GANA),
        TablaSync("items_caja", TipoMezcla.PRENDA),
        TablaSync("pagos", TipoMezcla.PAGO),
        TablaSync("movimientos_stock", TipoMezcla.SOLO_AGREGAR),
        TablaSync("gastos", TipoMezcla.ULTIMO_GANA),
        TablaSync("ingresos_stock", TipoMezcla.SOLO_AGREGAR, privada = true),
        TablaSync("costos_productos", TipoMezcla.ULTIMO_GANA, privada = true),
        TablaSync("auditoria", TipoMezcla.SOLO_AGREGAR),
    )

    val NOMBRES: Set<String> = TODAS.map { it.nombre }.toSet()
}
