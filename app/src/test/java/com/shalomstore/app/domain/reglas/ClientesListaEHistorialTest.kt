package com.shalomstore.app.domain.reglas

import com.shalomstore.app.core.modelo.EstadoCliente
import com.shalomstore.app.core.modelo.EstadoEntrega
import com.shalomstore.app.core.modelo.EstadoItem
import com.shalomstore.app.core.modelo.TipoEntrega
import com.shalomstore.app.domain.modelo.ClienteResumen
import com.shalomstore.app.domain.modelo.DatosCliente
import com.shalomstore.app.domain.modelo.EntradaHistorial
import com.shalomstore.app.domain.modelo.EntregaVista
import com.shalomstore.app.domain.modelo.FiltroClientes
import com.shalomstore.app.domain.modelo.ItemCajaVista
import com.shalomstore.app.domain.modelo.ResumenCompras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/** Filtros de la lista de clientes, resumen de compras e historial de la ficha. */
class ClientesListaEHistorialTest {

    private val zona: ZoneId = ZoneId.of("America/Argentina/Buenos_Aires")

    private fun ms(dia: Int, hora: Int, minuto: Int = 0): Long =
        LocalDateTime.of(2026, 12, dia, hora, minuto).atZone(zona).toInstant().toEpochMilli()

    private fun cliente(numero: Int, saldo: Long = 0, enCaja: Int = 0, bloqueado: Boolean = false) = ClienteResumen(
        id = "c$numero", numeroCaja = numero, nombre = "Clienta $numero", apodo = null, usuarioTiktok = null, telefono = null,
        fotoRuta = null, estado = if (bloqueado) EstadoCliente.BLOQUEADO else EstadoCliente.ACTIVO, saldo = saldo, prendasEnCaja = enCaja,
    )

    private fun item(
        id: String,
        fecha: Long,
        estado: EstadoItem = EstadoItem.APARTADO,
        live: String? = null,
        cantidad: Int = 1,
        precio: Long = 1_000_000,
    ) = ItemCajaVista(
        id = id, clienteId = "c1", numeroCaja = 1, clienteNombre = "Ana", descripcion = "Prenda $id", cantidad = cantidad,
        precioUnitario = precio, descuento = 0, estado = estado, transmisionId = live, transmisionTitulo = live?.let { "Live $it" },
        entregaId = null, fechaApartado = fecha, fechaCierre = null, varianteId = null, productoId = null, motivo = null,
    )

    private fun entrega(id: String, fecha: Long) = EntregaVista(
        id = id, clienteId = "c1", fecha = fecha, tipo = TipoEntrega.RETIRO, costoEnvio = 0, empresa = null,
        codigoSeguimiento = null, direccion = null, estado = EstadoEntrega.ENTREGADA, nota = null, prendas = 1, totalPrendas = 1_000_000,
    )

    @Test
    fun filtraLaListaDeClientesYCuentaCadaFiltro() {
        val clientes = listOf(
            cliente(1, saldo = 50_000_00, enCaja = 3),
            cliente(2, saldo = -1_000_00),
            cliente(3, saldo = 0, enCaja = 2),
            cliente(4, saldo = 19_000_00, enCaja = 1, bloqueado = true),
            cliente(5),
        )
        assertEquals(listOf(1, 4), ReglasClientes.filtrar(clientes, FiltroClientes.DEBEN).map { it.numeroCaja })
        assertEquals(listOf(1, 3, 4), ReglasClientes.filtrar(clientes, FiltroClientes.CAJA_ABIERTA).map { it.numeroCaja })
        assertEquals(listOf(4), ReglasClientes.filtrar(clientes, FiltroClientes.BLOQUEADOS).map { it.numeroCaja })
        assertEquals(clientes, ReglasClientes.filtrar(clientes, FiltroClientes.TODOS))
        assertEquals(
            mapOf(FiltroClientes.TODOS to 5, FiltroClientes.DEBEN to 2, FiltroClientes.CAJA_ABIERTA to 3, FiltroClientes.BLOQUEADOS to 1),
            ReglasClientes.contar(clientes),
        )
        assertEquals(0, ReglasClientes.contar(emptyList())[FiltroClientes.DEBEN])
    }

    @Test
    fun resumeLasComprasSinContarLoCanceladoNiLoDevuelto() {
        val items = listOf(
            item("a", ms(13, 21), EstadoItem.ENTREGADO, live = "domingo"),
            item("b", ms(13, 21, 5), EstadoItem.DEVUELTO, live = "domingo"),
            item("c", ms(17, 20), EstadoItem.APARTADO, live = "jueves", cantidad = 2, precio = 500_000),
            item("d", ms(18, 11), EstadoItem.CANCELADO),
            item("e", ms(19, 16), EstadoItem.APARTADO),
        )
        val resumen = ReglasClientes.resumenCompras(items)
        assertEquals(4, resumen.prendas)
        assertEquals(3_000_000L, resumen.total)
        assertEquals(2, resumen.lives)
        assertEquals(ms(19, 16), resumen.ultimaCompra)
        // Sin compras: todo en cero y sin fecha.
        assertEquals(ResumenCompras(), ReglasClientes.resumenCompras(listOf(item("x", ms(1, 10), EstadoItem.CANCELADO))))
    }

    @Test
    fun armaElHistorialPorLiveYPorDiaConLasEntregas() {
        val items = listOf(
            item("j2", ms(17, 21, 30), live = "jueves"),
            item("j1", ms(17, 20), EstadoItem.ENTREGADO, live = "jueves"),
            item("s2", ms(18, 18), EstadoItem.CANCELADO),
            item("s1", ms(18, 10)),
            item("d1", ms(13, 22), EstadoItem.DEVUELTO, live = "domingo"),
            item("d2", ms(14, 0, 30), EstadoItem.ENTREGADO, live = "domingo"),
        )
        val historial = ReglasClientes.historial(items, listOf(entrega("e1", ms(19, 12))), zona)

        // Del más nuevo al más viejo: la entrega, la compra fuera del live, el live del jueves y el del domingo.
        assertEquals(4, historial.size)
        assertTrue(historial[0] is EntradaHistorial.Entrega)
        val fueraDelLive = historial[1] as EntradaHistorial.Compra
        assertNull(fueraDelLive.transmisionId)
        assertEquals(listOf("s2", "s1"), fueraDelLive.items.map { it.id })
        assertEquals(1, fueraDelLive.prendas)
        val jueves = historial[2] as EntradaHistorial.Compra
        assertEquals("Live jueves", jueves.transmisionTitulo)
        assertEquals(ms(17, 20), jueves.fecha)
        assertEquals(2_000_000L, jueves.total)
        // Un live que pasó la medianoche sigue siendo una sola compra; la devuelta no suma.
        val domingo = historial[3] as EntradaHistorial.Compra
        assertEquals(listOf("d2", "d1"), domingo.items.map { it.id })
        assertEquals(1, domingo.prendas)
        assertEquals(1_000_000L, domingo.total)
    }

    @Test
    fun separaLasComprasFueraDelLiveDeDiasDistintos() {
        val items = listOf(item("b", ms(20, 9)), item("a", ms(19, 23, 50)))
        val historial = ReglasClientes.historial(items, emptyList(), zona)
        assertEquals(2, historial.size)
        assertEquals(listOf(ms(20, 9), ms(19, 23, 50)), historial.map { it.fecha })
    }

    @Test
    fun avisaElProblemaDelUsuarioDeTiktokMientrasSeEscribe() {
        assertNull(ReglasClientes.problemaTiktok(""))
        assertNull(ReglasClientes.problemaTiktok("vale.gomez"))
        assertNull(ReglasClientes.problemaTiktok("@vale_gomez"))
        assertNotNull(ReglasClientes.problemaTiktok("vale gomez"))
        assertNotNull(ReglasClientes.problemaTiktok("valé"))
        // Es la misma regla que se usa al guardar.
        assertEquals(ReglasClientes.problemaTiktok("vale gomez"), ReglasClientes.validar(DatosCliente("Vale", usuarioTiktok = "vale gomez")))
    }
}
