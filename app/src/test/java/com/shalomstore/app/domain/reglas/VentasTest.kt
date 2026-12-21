package com.shalomstore.app.domain.reglas

import com.shalomstore.app.core.modelo.EstadoEntrega
import com.shalomstore.app.core.modelo.EstadoItem
import com.shalomstore.app.core.modelo.TipoEntrega
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.modelo.CajaAbierta
import com.shalomstore.app.domain.modelo.DatosEntrega
import com.shalomstore.app.domain.modelo.ItemCajaVista
import com.shalomstore.app.domain.modelo.SaldoCliente
import com.shalomstore.app.domain.modelo.SolicitudApartado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VentasTest {

    private val solicitud = SolicitudApartado(
        clienteId = "c1", productoId = "p1", varianteId = "v1", descripcion = "Remera · M · Negro",
        cantidad = 1, precioUnitario = 1_250_000, transmisionId = "t1",
    )

    private fun item(descripcion: String, cantidad: Int, precio: Long) = ItemCajaVista(
        id = descripcion, clienteId = "c1", numeroCaja = 57, clienteNombre = "Ana", descripcion = descripcion,
        cantidad = cantidad, precioUnitario = precio, descuento = 0, estado = EstadoItem.APARTADO, transmisionId = null,
        transmisionTitulo = null, entregaId = null, fechaApartado = 0, fechaCierre = null, varianteId = null,
        productoId = null, motivo = null,
    )

    @Test
    fun validaElApartado() {
        assertNull(ReglasVentas.validarApartado(solicitud, clienteBloqueado = false))
        assertNotNull(ReglasVentas.validarApartado(solicitud, clienteBloqueado = true))
        assertNotNull(ReglasVentas.validarApartado(solicitud.copy(cantidad = 0), clienteBloqueado = false))
        assertNotNull(ReglasVentas.validarApartado(solicitud.copy(descuento = 2_000_000), clienteBloqueado = false))
    }

    @Test
    fun controlaElStock() {
        assertFalse(ReglasVentas.faltaStock(stockDisponible = 3, cantidad = 1, forzar = false))
        assertTrue(ReglasVentas.faltaStock(stockDisponible = 0, cantidad = 1, forzar = false))
        assertFalse(ReglasVentas.faltaStock(stockDisponible = 0, cantidad = 1, forzar = true))
        assertFalse(ReglasVentas.faltaStock(stockDisponible = null, cantidad = 5, forzar = false))
    }

    @Test
    fun detectaCajasVencidas() {
        val inicio = 1_000_000L
        assertFalse(ReglasVentas.cajaVencida(inicio, inicio + 6 * Fechas.MS_POR_DIA, diasLimite = 7))
        assertTrue(ReglasVentas.cajaVencida(inicio, inicio + 7 * Fechas.MS_POR_DIA, diasLimite = 7))
    }

    @Test
    fun separaLasCajasVencidasParaElAviso() {
        val ahora = 100 * Fechas.MS_POR_DIA
        fun caja(numero: Int, diasAbierta: Int, saldo: Long) = CajaAbierta(
            clienteId = "c$numero", numeroCaja = numero, nombre = "Clienta $numero", usuarioTiktok = null, telefono = null,
            fotoRuta = null, prendas = 1, totalApartado = 1_000_000, saldo = saldo,
            primerApartado = ahora - diasAbierta * Fechas.MS_POR_DIA,
        )
        val cajas = listOf(caja(1, diasAbierta = 9, saldo = 500_000), caja(2, diasAbierta = 2, saldo = 1_000_000), caja(3, diasAbierta = 7, saldo = 0))
        // Vence por los días desde la primera prenda, igual que la píldora "Vencida" de Cobranzas.
        assertEquals(listOf(1, 3), ReglasVentas.cajasVencidas(cajas, ahora, diasLimite = 7).map { it.numeroCaja })
        assertEquals(emptyList<CajaAbierta>(), ReglasVentas.cajasVencidas(cajas, ahora, diasLimite = 30))
    }

    @Test
    fun validaEntregasYEnvios() {
        assertNotNull(ReglasVentas.validarEntrega(0, DatosEntrega(TipoEntrega.RETIRO)))
        assertNotNull(ReglasVentas.validarEntrega(2, DatosEntrega(TipoEntrega.ENVIO)))
        assertNull(ReglasVentas.validarEntrega(2, DatosEntrega(TipoEntrega.ENVIO, direccion = "Mitre 123")))
        assertEquals(EstadoEntrega.DESPACHADA, ReglasVentas.estadoInicial(TipoEntrega.ENVIO))
        assertEquals(EstadoEntrega.ENTREGADA, ReglasVentas.estadoInicial(TipoEntrega.RETIRO))
    }

    @Test
    fun armaElResumenParaWhatsApp() {
        val texto = ReglasVentas.resumenParaWhatsApp(
            tienda = "SHALOM STORE",
            nombre = "Ana López",
            numeroCaja = 57,
            apartadas = listOf(item("Remera · M · Negro", 1, 1_250_000), item("Jean · 38", 2, 2_000_000)),
            saldo = SaldoCliente(totalCargos = 5_250_000, totalPagado = 1_000_000, saldo = 4_250_000),
        )
        assertTrue(texto.startsWith("¡Hola Ana!"))
        assertTrue(texto.contains("caja N° 57"))
        assertTrue(texto.contains("2 × Jean · 38"))
        assertTrue(texto.contains("Prendas: 3"))
        assertTrue(texto.contains("Saldo a pagar"))
        assertTrue(texto.contains("42.500"))
    }
}
