package com.shalomstore.app.domain.reglas

import com.shalomstore.app.core.modelo.EstadoCliente
import com.shalomstore.app.core.util.Textos
import com.shalomstore.app.domain.modelo.ClienteResumen
import com.shalomstore.app.domain.modelo.DatosCliente
import com.shalomstore.app.domain.modelo.EntradaHistorial
import com.shalomstore.app.domain.modelo.EntregaVista
import com.shalomstore.app.domain.modelo.FiltroClientes
import com.shalomstore.app.domain.modelo.ItemCajaVista
import com.shalomstore.app.domain.modelo.ResumenCompras
import java.time.Instant
import java.time.ZoneId

object ReglasClientes {

    private val formatoTiktok = Regex("^@?[A-Za-z0-9._]{2,24}$")

    /** Devuelve el problema a corregir, o null si los datos están bien. */
    fun validar(datos: DatosCliente): String? = when {
        datos.nombre.isBlank() -> "Escribí el nombre del cliente."
        datos.nombre.trim().length > 60 -> "El nombre es muy largo (máximo 60 letras)."
        else -> problemaTiktok(datos.usuarioTiktok) ?: when {
            datos.telefono.isNotBlank() && datos.telefono.count { it.isDigit() } < 6 -> "Revisá el teléfono."
            else -> null
        }
    }

    /** El problema del usuario de TikTok (para avisarlo mientras se escribe), o null si está bien o vacío. */
    fun problemaTiktok(usuario: String): String? =
        if (usuario.isNotBlank() && !formatoTiktok.matches(usuario.trim())) {
            "El usuario de TikTok solo puede tener letras, números, puntos y guiones bajos."
        } else {
            null
        }

    /** Texto sin tildes ni mayúsculas con nombre, apodo y usuario, para el buscador. */
    fun textoBusqueda(datos: DatosCliente): String =
        Textos.normalizar(listOf(datos.nombre, datos.apodo, Textos.usuarioTiktok(datos.usuarioTiktok)).joinToString(" "))

    /** Si el cliente entra en el filtro elegido de la lista. */
    fun cumple(cliente: ClienteResumen, filtro: FiltroClientes): Boolean = when (filtro) {
        FiltroClientes.TODOS -> true
        FiltroClientes.DEBEN -> cliente.saldo > 0
        FiltroClientes.CAJA_ABIERTA -> cliente.prendasEnCaja > 0
        FiltroClientes.BLOQUEADOS -> cliente.estado == EstadoCliente.BLOQUEADO
    }

    fun filtrar(clientes: List<ClienteResumen>, filtro: FiltroClientes): List<ClienteResumen> =
        clientes.filter { cumple(it, filtro) }

    /** Cuántos clientes hay en cada filtro, para mostrarlo en cada botón. */
    fun contar(clientes: List<ClienteResumen>): Map<FiltroClientes, Int> =
        FiltroClientes.entries.associateWith { filtro -> clientes.count { cumple(it, filtro) } }

    /** Prendas, plata, lives y última compra del cliente, sin contar lo cancelado ni lo devuelto. */
    fun resumenCompras(items: List<ItemCajaVista>): ResumenCompras {
        val vigentes = items.filter { it.vigente() }
        return ResumenCompras(
            prendas = vigentes.sumOf { it.cantidad },
            total = vigentes.sumOf { it.total() },
            lives = vigentes.mapNotNull { it.transmisionId }.distinct().size,
            ultimaCompra = vigentes.maxOfOrNull { it.fechaApartado },
        )
    }

    /**
     * Historial del cliente, del más nuevo al más viejo: lo que compró agrupado por live
     * (o por día, si fue fuera del live) y sus entregas. Cada compra trae todas sus prendas
     * con el estado de hoy (en la caja, entregada, cancelada o devuelta).
     */
    fun historial(
        items: List<ItemCajaVista>,
        entregas: List<EntregaVista>,
        zona: ZoneId = ZoneId.systemDefault(),
    ): List<EntradaHistorial> {
        val compras = items
            .groupBy { item -> item.transmisionId ?: ("dia " + Instant.ofEpochMilli(item.fechaApartado).atZone(zona).toLocalDate()) }
            .values
            .map { grupo ->
                EntradaHistorial.Compra(
                    fecha = grupo.minOf { it.fechaApartado },
                    transmisionId = grupo.first().transmisionId,
                    transmisionTitulo = grupo.firstNotNullOfOrNull { it.transmisionTitulo },
                    items = grupo.sortedByDescending { it.fechaApartado },
                )
            }
        return (compras + entregas.map { EntradaHistorial.Entrega(it) }).sortedByDescending { it.fecha }
    }
}
