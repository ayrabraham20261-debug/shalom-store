package com.shalomstore.app.data.repositorio

import com.shalomstore.app.data.local.dao.FilaActividad
import com.shalomstore.app.data.local.dao.ResumenDao
import com.shalomstore.app.domain.modelo.TipoActividad
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResumenRepositorioTest {

    /** Base falsa: solo devuelve los renglones de actividad que le damos. */
    private class DaoFalso(private val filas: List<FilaActividad>) : ResumenDao {
        override fun observarCantidadClientes(): Flow<Int> = flowOf(0)
        override fun observarCantidadProductos(): Flow<Int> = flowOf(0)
        override fun observarCantidadApartados(): Flow<Int> = flowOf(0)
        override fun observarDeudaTotal(): Flow<Long> = flowOf(0)
        override fun observarCajasAbiertas(): Flow<Int> = flowOf(0)
        override fun observarClientesQueCompraron(desde: Long, hasta: Long): Flow<Int> = flowOf(3)
        override fun observarActividad(limite: Int): Flow<List<FilaActividad>> = flowOf(filas.take(limite))
    }

    @Test
    fun laActividadMuestraEtiquetasEnVezDeNombresInternos() = runBlocking {
        val filas = listOf(
            FilaActividad("ENTREGA", 160, "c2", 2, "Martina López", "PUNTO_DE_ENCUENTRO", 0),
            FilaActividad("REINTEGRO", 150, "c2", 2, "Martina López", "EFECTIVO", 200_00),
            FilaActividad("PAGO", 140, "c1", 1, "Valentina Gómez", "MERCADO_PAGO", 500_00),
            FilaActividad("APARTADO", 130, "c1", 1, "Valentina Gómez", "Pollera plisada París · S · Bordó", 340_00),
        )
        val actividad = ResumenRepositorioImpl(DaoFalso(filas)).observarActividadReciente(10).first()

        assertEquals(listOf(TipoActividad.ENTREGA, TipoActividad.REINTEGRO, TipoActividad.PAGO, TipoActividad.APARTADO), actividad.map { it.tipo })
        assertEquals("Punto de encuentro", actividad[0].detalle)
        assertEquals("Efectivo", actividad[1].detalle)
        assertEquals("Mercado Pago", actividad[2].detalle)
        assertEquals("Pollera plisada París · S · Bordó", actividad[3].detalle)
        assertEquals(500_00L, actividad[2].monto)
    }

    @Test
    fun unClienteSinNombreSeMuestraPorSuCajaYLoDesconocidoSeDescarta() {
        val sinNombre = ResumenRepositorioImpl.aActividad(FilaActividad("APARTADO", 1, "c9", 9, null, "Remera", 100))
        assertEquals("Caja 9", sinNombre?.cliente)
        assertNull(ResumenRepositorioImpl.aActividad(FilaActividad("OTRA_COSA", 1, "c9", 9, "Ana", null, 0)))
        // Un medio de pago que esta versión no conoce no rompe nada: queda sin detalle.
        assertEquals("", ResumenRepositorioImpl.aActividad(FilaActividad("PAGO", 1, "c9", 9, "Ana", "CRIPTO", 10))?.detalle)
    }
}
