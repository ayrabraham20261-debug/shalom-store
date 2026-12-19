package com.shalomstore.app.domain.modelo

/** Un archivo de copia de seguridad guardado en el celular. */
data class CopiaInfo(
    val nombre: String,
    val fecha: Long,
    val bytes: Long,
    val ruta: String,
    val tipo: TipoCopia,
)

enum class TipoCopia(val etiqueta: String) {
    MANUAL("Manual"),
    AUTOMATICA("Automática"),
    PREVIA_A_RESTAURAR("Antes de restaurar"),
}

/** Lo que contiene una copia, para mostrarlo antes de restaurar. */
data class ResumenCopia(
    val fecha: Long,
    val versionApp: String,
    val clientes: Int,
    val productos: Int,
    val prendas: Int,
    val pagos: Int,
    val fotos: Int,
)

/** Planillas que se pueden exportar para abrir en Excel o Google Sheets. */
enum class Planilla(val titulo: String, val archivo: String) {
    CLIENTES("Clientes y saldos", "clientes"),
    VENTAS("Ventas (todas las prendas)", "ventas"),
    STOCK("Stock por talle y color", "stock"),
    PAGOS("Pagos", "pagos"),
    GASTOS("Gastos", "gastos"),
}
