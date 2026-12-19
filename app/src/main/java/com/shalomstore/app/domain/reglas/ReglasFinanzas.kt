package com.shalomstore.app.domain.reglas

import com.shalomstore.app.domain.modelo.DatosGasto
import com.shalomstore.app.domain.modelo.ResumenPeriodo

object ReglasFinanzas {

    fun validarGasto(datos: DatosGasto): String? = when {
        datos.descripcion.isBlank() -> "Escribí en qué se gastó."
        datos.monto <= 0 -> "Escribí el monto del gasto."
        datos.fecha <= 0 -> "Revisá la fecha."
        else -> null
    }

    /** Porcentaje de ganancia sobre lo vendido (null si no hubo ventas). */
    fun margenSobreVentas(resumen: ResumenPeriodo): Int? =
        if (resumen.ventas <= 0) null else ((resumen.ganancia() * 100) / resumen.ventas).toInt()

    /** Lo vendido que todavía no se cobró en el período (puede ser negativo si se cobraron deudas viejas). */
    fun pendienteDeCobro(resumen: ResumenPeriodo): Long = resumen.ventas - resumen.cobrado
}
