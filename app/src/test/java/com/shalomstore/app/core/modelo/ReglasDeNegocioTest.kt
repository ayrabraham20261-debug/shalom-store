package com.shalomstore.app.core.modelo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasDeNegocioTest {

    @Test
    fun enUnConflictoGanaElEstadoMasAvanzado() {
        assertEquals(EstadoItem.ENTREGADO, EstadoItem.resolverConflicto(EstadoItem.APARTADO, EstadoItem.ENTREGADO))
        assertEquals(EstadoItem.CANCELADO, EstadoItem.resolverConflicto(EstadoItem.CANCELADO, EstadoItem.APARTADO))
        assertEquals(EstadoItem.DEVUELTO, EstadoItem.resolverConflicto(EstadoItem.ENTREGADO, EstadoItem.DEVUELTO))
        assertEquals(EstadoItem.APARTADO, EstadoItem.resolverConflicto(EstadoItem.APARTADO, EstadoItem.APARTADO))
    }

    @Test
    fun entregadoContraCanceladoLoDecideUnaPersona() {
        assertNull(EstadoItem.resolverConflicto(EstadoItem.ENTREGADO, EstadoItem.CANCELADO))
    }

    @Test
    fun elDuenoPuedeTodoSiempre() {
        Permiso.entries.forEach { permiso ->
            assertTrue(tienePermiso(Rol.DUENO, emptySet(), permiso))
        }
    }

    @Test
    fun elVendedorVendePeroNoVeCostos() {
        val permisos = Rol.VENDEDOR.permisosPorDefecto()
        assertTrue(tienePermiso(Rol.VENDEDOR, permisos, Permiso.VENDER))
        assertFalse(tienePermiso(Rol.VENDEDOR, permisos, Permiso.VER_COSTOS_Y_GANANCIAS))
        assertFalse(tienePermiso(Rol.VENDEDOR, permisos, Permiso.ANULAR_PAGOS))
    }

    @Test
    fun elEncargadoNoAdministraUsuariosNiVeCostos() {
        val permisos = Rol.ENCARGADO.permisosPorDefecto()
        assertFalse(Permiso.GESTIONAR_USUARIOS in permisos)
        assertFalse(Permiso.VER_COSTOS_Y_GANANCIAS in permisos)
        assertTrue(Permiso.GESTIONAR_INVENTARIO in permisos)
    }
}
