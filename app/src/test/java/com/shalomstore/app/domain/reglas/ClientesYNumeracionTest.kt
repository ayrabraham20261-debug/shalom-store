package com.shalomstore.app.domain.reglas

import com.shalomstore.app.domain.modelo.DatosCliente
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fuente en memoria que imita a la base del celular. */
private class FuenteDePrueba(
    private val usados: MutableSet<Int> = mutableSetOf(),
    private val inicioAutomatico: Int = 1,
    private val tamano: Int = 3,
) : FuenteNumeracion {
    val bloques = mutableListOf<BloqueNumeros>()

    override suspend fun bloqueActivo(): BloqueNumeros? = bloques.firstOrNull { it.siguiente <= it.hasta }

    override suspend fun reservarBloque(): BloqueNumeros {
        val rango = NumeracionCajas.proximoBloqueLocal(inicioAutomatico, usados.maxOrNull(), bloques.maxOfOrNull { it.hasta }, tamano)
        return BloqueNumeros("b${bloques.size}", rango.first, rango.last, rango.first).also { bloques += it }
    }

    override suspend fun actualizarSiguiente(bloqueId: String, siguiente: Int) {
        val i = bloques.indexOfFirst { it.id == bloqueId }
        bloques[i] = bloques[i].copy(siguiente = siguiente)
    }

    override suspend fun numeroUsado(numero: Int): Boolean = numero in usados

    fun usar(numero: Int) {
        usados += numero
    }
}

class ClientesYNumeracionTest {

    @Test
    fun losNumerosSonCorrelativosYNoSeRepiten() = runBlocking {
        val fuente = FuenteDePrueba(tamano = 3)
        val asignador = AsignadorNumeros(fuente)
        val numeros = (1..7).map { asignador.siguiente().also(fuente::usar) }
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), numeros)
        assertEquals(3, fuente.bloques.size)
    }

    @Test
    fun laNumeracionAutomaticaRespetaElInicioConfigurado() = runBlocking {
        val fuente = FuenteDePrueba(usados = mutableSetOf(5, 120), inicioAutomatico = 351)
        assertEquals(351, AsignadorNumeros(fuente).siguiente())
    }

    @Test
    fun saltaNumerosQueYaEstanUsados() = runBlocking {
        val fuente = FuenteDePrueba(tamano = 10)
        val asignador = AsignadorNumeros(fuente)
        assertEquals(1, asignador.siguiente().also(fuente::usar))
        fuente.usar(2)
        fuente.usar(3)
        assertEquals(4, asignador.siguiente())
    }

    @Test
    fun validaLosNumerosCargadosAMano() {
        assertNull(NumeracionCajas.validarNumeroManual(120, inicioAutomatico = 351, yaExiste = false))
        assertNotNull(NumeracionCajas.validarNumeroManual(351, inicioAutomatico = 351, yaExiste = false))
        assertNotNull(NumeracionCajas.validarNumeroManual(120, inicioAutomatico = 351, yaExiste = true))
        assertNotNull(NumeracionCajas.validarNumeroManual(0, inicioAutomatico = 351, yaExiste = false))
        assertNotNull(NumeracionCajas.validarNumeroManual(5, inicioAutomatico = 1, yaExiste = false))
    }

    @Test
    fun validaLosDatosDelCliente() {
        assertNull(ReglasClientes.validar(DatosCliente(nombre = "Ana", usuarioTiktok = "@ana.ropa_23", telefono = "11 2345 6789")))
        assertNotNull(ReglasClientes.validar(DatosCliente(nombre = "  ")))
        assertNotNull(ReglasClientes.validar(DatosCliente(nombre = "Ana", usuarioTiktok = "ana con espacios")))
        assertNotNull(ReglasClientes.validar(DatosCliente(nombre = "Ana", telefono = "123")))
    }

    @Test
    fun elTextoDeBusquedaJuntaNombreApodoYTiktokSinTildes() {
        val texto = ReglasClientes.textoBusqueda(DatosCliente(nombre = "María José", apodo = "Majo", usuarioTiktok = "@MajoRopa"))
        assertEquals("maria jose majo majoropa", texto)
        assertTrue(texto.contains("majo"))
    }
}
