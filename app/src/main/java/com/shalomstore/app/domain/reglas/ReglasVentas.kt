package com.shalomstore.app.domain.reglas

import com.shalomstore.app.core.modelo.EstadoEntrega
import com.shalomstore.app.core.modelo.TipoEntrega
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.modelo.CajaAbierta
import com.shalomstore.app.domain.modelo.DatosEntrega
import com.shalomstore.app.domain.modelo.ItemCajaVista
import com.shalomstore.app.domain.modelo.SaldoCliente
import com.shalomstore.app.domain.modelo.SolicitudApartado

object ReglasVentas {

    fun validarApartado(solicitud: SolicitudApartado, clienteBloqueado: Boolean): String? = when {
        clienteBloqueado -> "Este cliente está bloqueado. Desbloquealo desde su ficha para apartarle prendas."
        solicitud.descripcion.isBlank() -> "Falta la descripción de la prenda."
        solicitud.cantidad < 1 -> "La cantidad tiene que ser 1 o más."
        solicitud.cantidad > 999 -> "La cantidad es demasiado grande."
        solicitud.precioUnitario < 0 -> "El precio no puede ser negativo."
        solicitud.descuento < 0 || solicitud.descuento > solicitud.cantidad * solicitud.precioUnitario -> "Revisá el descuento."
        else -> null
    }

    /** true si no alcanza el stock y no se pidió apartar igual. */
    fun faltaStock(stockDisponible: Int?, cantidad: Int, forzar: Boolean): Boolean =
        stockDisponible != null && stockDisponible < cantidad && !forzar

    /** Una caja vence cuando pasan los días configurados desde la primera prenda apartada. */
    fun cajaVencida(primerApartado: Long, ahora: Long, diasLimite: Int): Boolean =
        Fechas.diasEntre(primerApartado, ahora) >= diasLimite

    /** Las cajas abiertas que ya pasaron el plazo (para el aviso del Inicio y el filtro de Cobranzas). */
    fun cajasVencidas(cajas: List<CajaAbierta>, ahora: Long, diasLimite: Int): List<CajaAbierta> =
        cajas.filter { cajaVencida(it.primerApartado, ahora, diasLimite) }

    fun tituloLive(ahora: Long): String = "Live ${Fechas.fecha(ahora)}"

    fun validarPago(monto: Long): String? = when {
        monto <= 0 -> "Escribí el monto."
        monto > 100_000_000_00L -> "El monto es demasiado grande."
        else -> null
    }

    fun validarEntrega(cantidadItems: Int, datos: DatosEntrega): String? = when {
        cantidadItems == 0 -> "Elegí al menos una prenda para entregar."
        datos.costoEnvio < 0 -> "El costo de envío no puede ser negativo."
        datos.tipo == TipoEntrega.ENVIO && datos.direccion.isBlank() -> "Para un envío, escribí la dirección."
        else -> null
    }

    /** Un retiro o punto de encuentro queda entregado en el momento; un envío queda despachado. */
    fun estadoInicial(tipo: TipoEntrega): EstadoEntrega =
        if (tipo == TipoEntrega.ENVIO) EstadoEntrega.DESPACHADA else EstadoEntrega.ENTREGADA

    /** Texto para mandarle al cliente por WhatsApp con su caja y lo que debe. */
    fun resumenParaWhatsApp(
        tienda: String,
        nombre: String,
        numeroCaja: Int,
        apartadas: List<ItemCajaVista>,
        saldo: SaldoCliente,
    ): String = buildString {
        append("¡Hola ${nombre.trim().substringBefore(' ')}! 👋\n")
        append("Te paso el resumen de tu caja N° $numeroCaja en $tienda:\n\n")
        if (apartadas.isEmpty()) {
            append("No tenés prendas apartadas en este momento.\n")
        } else {
            apartadas.forEach { item ->
                val cantidad = if (item.cantidad > 1) "${item.cantidad} × " else ""
                append("• $cantidad${item.descripcion} — ${Dinero.formatear(item.total())}\n")
            }
            append("\nPrendas: ${apartadas.sumOf { it.cantidad }} — Total: ${Dinero.formatear(apartadas.sumOf { it.total() })}\n")
        }
        if (saldo.totalPagado != 0L) append("Pagado: ${Dinero.formatear(saldo.totalPagado)}\n")
        when {
            saldo.saldo > 0 -> append("*Saldo a pagar: ${Dinero.formatear(saldo.saldo)}*\n")
            saldo.saldo < 0 -> append("Tenés saldo a favor: ${Dinero.formatear(-saldo.saldo)}\n")
            else -> append("¡Estás al día! 🙌\n")
        }
        append("\n¡Gracias por tu compra! 💜")
    }
}
