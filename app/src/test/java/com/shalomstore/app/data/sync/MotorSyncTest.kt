package com.shalomstore.app.data.sync

import com.shalomstore.app.data.local.entidades.EstadoSync
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Dos celulares (A y B) que trabajan sin conexión y se sincronizan a través de una nube de mentira. */
class MotorSyncTest {

    private val nube = ServidorFalso()
    private val tiempo = RelojCompartido()
    private val a = CelularFalso("A", tiempo)
    private val b = CelularFalso("B", tiempo)

    private fun sync(celular: CelularFalso, verPrivadas: Boolean = true, lote: Int = MotorSync.LOTE) =
        runBlocking { MotorSync(celular, nube, lote = lote).sincronizar(verPrivadas) }

    private fun cliente(nombre: String, caja: Long) = mapOf("nombre" to nombre, "numeroCaja" to caja, "telefono" to null)

    @Test
    fun loQueSeCargaEnUnCelularAparaceEnElOtro() {
        a.crear("clientes", "c1", cliente("Ana", 121))
        val subida = sync(a)
        assertEquals(1, subida.subidas)
        assertEquals(0, subida.pendientes)
        assertEquals(EstadoSync.SINCRONIZADO.name, a.estado("clientes", "c1"))

        val bajada = sync(b)
        assertEquals(1, bajada.bajadas)
        assertEquals(a.datos("clientes", "c1"), b.datos("clientes", "c1"))
        assertEquals(EstadoSync.SINCRONIZADO.name, b.estado("clientes", "c1"))
    }

    @Test
    fun sinCambiosNuevosNoSeSubeNiSeCambiaNada() {
        a.crear("clientes", "c1", cliente("Ana", 121))
        sync(a)
        sync(b)
        val otraVez = sync(b)
        assertEquals(0, otraVez.subidas)
        assertEquals(0, otraVez.bajadas)
    }

    @Test
    fun cambiosEnFilasDistintasSinConexionSeJuntan() {
        a.crear("clientes", "c1", cliente("Ana", 121))
        b.crear("clientes", "c2", cliente("Beto", 131))
        sync(a); sync(b); sync(a)
        listOf("c1", "c2").forEach { id ->
            assertNotNull(a.fila("clientes", id))
            assertEquals(a.datos("clientes", id), b.datos("clientes", id))
        }
    }

    @Test
    fun laMismaFilaCambiadaEnLosDosCelularesTerminaIgualEnAmbos() {
        a.crear("clientes", "c1", cliente("Ana", 121))
        sync(a); sync(b)
        // Sin conexión, cada celular cambia algo distinto del mismo cliente.
        a.modificar("clientes", "c1", mapOf("telefono" to "1111"))
        b.modificar("clientes", "c1", mapOf("nombre" to "Ana María"))
        sync(a); sync(b); sync(a)
        assertEquals(a.datos("clientes", "c1"), b.datos("clientes", "c1"))
        assertEquals(EstadoSync.SINCRONIZADO.name, a.estado("clientes", "c1"))
        assertEquals(EstadoSync.SINCRONIZADO.name, b.estado("clientes", "c1"))
        // Gana el cambio más reciente (el de B).
        assertEquals("Ana María", b.fila("clientes", "c1")!!["nombre"])
    }

    @Test
    fun unCambioQueNoSeSubioNoSePisaAlBajar() {
        a.crear("clientes", "c1", cliente("Ana", 121))
        sync(a); sync(b)
        a.modificar("clientes", "c1", mapOf("telefono" to "1111"))
        sync(a)
        // B tiene un cambio propio sin subir: al bajar no se pierde.
        b.modificar("clientes", "c1", mapOf("telefono" to "2222"))
        runBlocking { b.aplicar("clientes", nube.bajar("clientes", Posicion(0, ""), 100)) }
        assertEquals("2222", b.fila("clientes", "c1")!!["telefono"])
        assertEquals(EstadoSync.PENDIENTE.name, b.estado("clientes", "c1"))
    }

    @Test
    fun unaBajaDeClienteNoSeDeshace() {
        a.crear("clientes", "c1", cliente("Ana", 121))
        sync(a); sync(b)
        a.modificar("clientes", "c1", mapOf(Columnas.BORRADO to 1L))
        b.modificar("clientes", "c1", mapOf("telefono" to "2222"))
        b.modificar("clientes", "c1", mapOf("nombre" to "Ana M."))
        sync(a); sync(b); sync(a)
        assertEquals(1L, a.fila("clientes", "c1")!![Columnas.BORRADO])
        assertEquals(a.datos("clientes", "c1"), b.datos("clientes", "c1"))
    }

    @Test
    fun unPagoAnuladoEnOtroCelularQuedaAnuladoEnTodos() {
        b.crear("pagos", "p1", mapOf("monto" to 500000L, "anulado" to 0L, "motivoAnulacion" to null))
        sync(b); sync(a)
        a.modificar("pagos", "p1", mapOf("anulado" to 1L, "motivoAnulacion" to "Transferencia rechazada"))
        // B toca el mismo pago sin saber de la anulación (por ejemplo, una nota).
        b.modificar("pagos", "p1", mapOf("monto" to 500000L))
        sync(a); sync(b); sync(a)
        assertEquals(1L, a.fila("pagos", "p1")!!["anulado"])
        assertEquals(1L, b.fila("pagos", "p1")!!["anulado"])
        assertEquals("Transferencia rechazada", b.fila("pagos", "p1")!!["motivoAnulacion"])
    }

    @Test
    fun prendaCanceladaEnUnoYApartadaEnOtroQuedaCancelada() {
        a.crear("items_caja", "i1", mapOf("estado" to "APARTADO", "motivo" to null))
        sync(a); sync(b)
        a.modificar("items_caja", "i1", mapOf("estado" to "CANCELADO", "motivo" to "No la quiso"))
        b.modificar("items_caja", "i1", mapOf("descripcion" to "Remera M negra"))
        sync(a); sync(b); sync(a)
        assertEquals("CANCELADO", a.fila("items_caja", "i1")!!["estado"])
        assertEquals(a.datos("items_caja", "i1"), b.datos("items_caja", "i1"))
        assertEquals("No la quiso", b.fila("items_caja", "i1")!!["motivo"])
    }

    @Test
    fun entregadaEnUnoYCanceladaEnOtroLaDecideUnaPersona() {
        a.crear("items_caja", "i1", mapOf("estado" to "APARTADO", "motivo" to null))
        sync(a); sync(b)
        a.modificar("items_caja", "i1", mapOf("estado" to "ENTREGADO"))
        b.modificar("items_caja", "i1", mapOf("estado" to "CANCELADO", "motivo" to "Cancelada en el live"))
        sync(a)
        val resultadoB = sync(b)
        assertEquals(1, resultadoB.conflictos)
        assertEquals(EstadoSync.CONFLICTO.name, b.estado("items_caja", "i1"))
        assertEquals("ENTREGADO", b.conflictos["items_caja/i1"]!!["estado"])
        // En el servidor no se tocó nada.
        assertEquals("ENTREGADO", nube.fila("items_caja", "i1")!!["estado"])

        // La persona revisa y decide que estaba entregada: el cambio avanza sin volver a chocar.
        b.modificar("items_caja", "i1", mapOf("estado" to "ENTREGADO", "motivo" to null))
        val resuelto = sync(b)
        assertEquals(0, resuelto.conflictos)
        sync(a)
        assertEquals(a.datos("items_caja", "i1"), b.datos("items_caja", "i1"))
        assertEquals(EstadoSync.SINCRONIZADO.name, b.estado("items_caja", "i1"))
    }

    @Test
    fun movimientosDeStockSoloSeAgreganYSeSumanTodos() {
        a.crear("movimientos_stock", "m1", mapOf("varianteId" to "v1", "cantidad" to -1L))
        b.crear("movimientos_stock", "m2", mapOf("varianteId" to "v1", "cantidad" to -1L))
        sync(a); sync(b); sync(a)
        val stockA = a.filas("movimientos_stock").sumOf { it["cantidad"] as Long }
        val stockB = b.filas("movimientos_stock").sumOf { it["cantidad"] as Long }
        assertEquals(-2L, stockA)
        assertEquals(stockA, stockB)
    }

    @Test
    fun noSePierdenFilasAunqueMuchasTenganLaMismaHoraDelServidor() {
        repeat(25) { n -> a.crear("clientes", "c%02d".format(n), cliente("Cliente $n", 200L + n)) }
        sync(a, lote = 10)
        assertEquals(25, nube.cantidad("clientes"))
        sync(b, lote = 7)
        assertEquals(25, b.filas("clientes").size)
    }

    @Test
    fun losCostosSoloBajanAQuienPuedeVerlos() {
        a.crear("costos_productos", "k1", mapOf("productoId" to "p1", "costo" to 300000L))
        sync(a)
        sync(b, verPrivadas = false)
        assertNull(b.fila("costos_productos", "k1"))
        sync(b, verPrivadas = true)
        assertNotNull(b.fila("costos_productos", "k1"))
    }

    @Test
    fun sinConexionNoSePierdeNadaYSeSubeDespues() {
        a.crear("clientes", "c1", cliente("Ana", 121))
        nube.desconectado = true
        val error = runCatching { sync(a) }
        assertTrue(error.isFailure)
        assertEquals(EstadoSync.PENDIENTE.name, a.estado("clientes", "c1"))
        nube.desconectado = false
        assertEquals(1, sync(a).subidas)
        assertEquals(EstadoSync.SINCRONIZADO.name, a.estado("clientes", "c1"))
    }

    @Test
    fun losBloquesDeNumerosDeCajaNuncaSeRepiten() {
        val bloques = runBlocking {
            listOf(nube.reservarBloque(10, 101), nube.reservarBloque(10, 101), nube.reservarBloque(50, 500), nube.reservarBloque(10, 101))
        }
        val numeros = bloques.flatMap { it.toList() }
        assertEquals(numeros.size, numeros.toSet().size)
        assertEquals(101..110, bloques[0])
        assertEquals(500..549, bloques[2])
        assertEquals(550..559, bloques[3])
    }
}
