package com.shalomstore.app.domain.modelo

import com.shalomstore.app.core.modelo.CategoriaGasto
import com.shalomstore.app.core.modelo.MetodoPago

data class GastoVista(
    val id: String,
    val fecha: Long,
    val categoria: CategoriaGasto,
    val descripcion: String,
    val monto: Long,
    val metodo: MetodoPago,
)

data class DatosGasto(
    val fecha: Long,
    val categoria: CategoriaGasto,
    val descripcion: String,
    /** Centavos. */
    val monto: Long,
    val metodo: MetodoPago,
)

/** Números de un período, en centavos. */
data class ResumenPeriodo(
    /** Prendas apartadas o entregadas en el período (sin canceladas ni devueltas). */
    val ventas: Long = 0,
    val prendas: Int = 0,
    /** Pagos recibidos menos reintegros. */
    val cobrado: Long = 0,
    val gastos: Long = 0,
    /** Costo de lo vendido (costo promedio de compra de cada prenda). */
    val costoVendido: Long = 0,
    /** Prendas vendidas que no tienen costo cargado: la ganancia sale más alta de lo real. */
    val prendasSinCosto: Int = 0,
) {
    fun ganancia(): Long = ventas - costoVendido - gastos
}

data class ProductoVendido(
    val clave: String,
    val descripcion: String,
    val prendas: Int,
    val total: Long,
)

data class GastoPorCategoria(val categoria: CategoriaGasto, val total: Long)

data class VarianteStockBajo(
    val productoId: String,
    val codigo: String,
    val nombre: String,
    val talle: String,
    val color: String,
    val stock: Int,
)

/** Una venta con su fecha, para armar gráficos. Monto en centavos. */
data class VentaFechada(val fecha: Long, val monto: Long, val prendas: Int)

/** Cada cuánto se agrupan las ventas en un gráfico. */
enum class EscalaGrafico { HORA, DIA, MES }

/** Un punto del gráfico de ventas: desde [inicio] (inclusive), en centavos. */
data class PuntoVentas(val inicio: Long, val total: Long, val prendas: Int)
