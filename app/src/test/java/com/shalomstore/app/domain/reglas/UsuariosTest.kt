package com.shalomstore.app.domain.reglas

import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.Rol
import com.shalomstore.app.core.util.Pin
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.DatosUsuario
import com.shalomstore.app.domain.modelo.Sesion
import com.shalomstore.app.domain.modelo.Usuario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsuariosTest {

    private val dueno = Sesion("d1", "Ana", Rol.DUENO, Permiso.entries.toSet())
    private val admin = Sesion("a1", "Beto", Rol.ADMINISTRADOR, Rol.ADMINISTRADOR.permisosPorDefecto())
    private val encargada = Sesion("e1", "Caro", Rol.ENCARGADO, Rol.ENCARGADO.permisosPorDefecto())
    private val usuarioDueno = Usuario("d1", "Ana", Rol.DUENO, Permiso.entries.toSet(), activo = true, tienePin = true)
    private val vendedora = Usuario("v1", "Dani", Rol.VENDEDOR, Rol.VENDEDOR.permisosPorDefecto(), activo = true, tienePin = true)

    private inline fun falla(bloque: () -> Unit): String {
        try {
            bloque()
        } catch (e: ErrorDeNegocio) {
            return e.message.orEmpty()
        }
        throw AssertionError("Se esperaba un ErrorDeNegocio")
    }

    @Test
    fun pinSeGuardaCifradoYSeVerifica() {
        val guardado = Pin.calcular("4821")
        assertFalse(guardado.contains("4821"))
        assertTrue(Pin.verificar("4821", guardado))
        assertFalse(Pin.verificar("4822", guardado))
        // Con otra sal, el mismo PIN da otro resultado.
        assertNotEquals(guardado, Pin.calcular("4821"))
        assertFalse(Pin.verificar("4821", "texto-cualquiera"))
        assertFalse(Pin.verificar("4821", "pbkdf2\$0\$AA==\$AA=="))
    }

    @Test
    fun soloSeAceptanPinDe4a6Numeros() {
        assertTrue(Pin.esValido("1234"))
        assertTrue(Pin.esValido("123456"))
        assertFalse(Pin.esValido("123"))
        assertFalse(Pin.esValido("1234567"))
        assertFalse(Pin.esValido("12a4"))
        falla { ReglasUsuarios.validarPin("1234", "1235") }
        ReglasUsuarios.validarPin("2580", "2580")
    }

    @Test
    fun codigoDeRecuperacionSeLeeFacilYSeComparaSinGuionNiMayusculas() {
        val codigo = Pin.codigoRecuperacion()
        assertTrue(Regex("[A-Z2-9]{4}-[A-Z2-9]{4}").matches(codigo))
        assertFalse(codigo.any { it in "01OIL" })
        val guardado = Pin.calcular(Pin.normalizarCodigo(codigo))
        assertTrue(Pin.verificar(Pin.normalizarCodigo(" ${codigo.lowercase().replace("-", " ")} "), guardado))
    }

    @Test
    fun siSeTocanLosPermisosElRolPasaAPersonalizado() {
        val vendedor = Rol.VENDEDOR.permisosPorDefecto()
        assertEquals(Rol.VENDEDOR, ReglasUsuarios.rolFinal(Rol.VENDEDOR, vendedor))
        assertEquals(Rol.PERSONALIZADO, ReglasUsuarios.rolFinal(Rol.VENDEDOR, vendedor + Permiso.VER_REPORTES))
        assertEquals(Rol.PERSONALIZADO, ReglasUsuarios.rolFinal(Rol.PERSONALIZADO, vendedor))
        assertEquals(Rol.DUENO, ReglasUsuarios.rolFinal(Rol.DUENO, emptySet()))
    }

    @Test
    fun nombresRepetidosOVaciosNoSeAceptan() {
        falla { ReglasUsuarios.validarNombre("  ", emptyList()) }
        falla { ReglasUsuarios.validarNombre("maría", listOf("Maria")) }
        falla { ReglasUsuarios.validarNombre("x".repeat(41), emptyList()) }
        ReglasUsuarios.validarNombre("María José", listOf("María"))
    }

    @Test
    fun reglasDeQuienPuedeGestionarAQuien() {
        val datosVendedora = DatosUsuario("Dani", Rol.VENDEDOR, Rol.VENDEDOR.permisosPorDefecto())
        // El dueño/a y un administrador pueden crear empleados.
        ReglasUsuarios.validarGestion(dueno, null, datosVendedora)
        ReglasUsuarios.validarGestion(admin, null, datosVendedora)
        // Una encargada no gestiona usuarios.
        falla { ReglasUsuarios.validarGestion(encargada, null, datosVendedora) }
        // Solo hay un dueño/a, y nadie más que él/ella cambia su perfil.
        falla { ReglasUsuarios.validarGestion(dueno, null, datosVendedora.copy(rol = Rol.DUENO)) }
        falla { ReglasUsuarios.validarGestion(admin, usuarioDueno, DatosUsuario("Ana", Rol.DUENO, Permiso.entries.toSet())) }
        falla { ReglasUsuarios.validarGestion(dueno, usuarioDueno, DatosUsuario("Ana", Rol.DUENO, Permiso.entries.toSet(), activo = false)) }
        ReglasUsuarios.validarGestion(dueno, usuarioDueno, DatosUsuario("Ana María", Rol.DUENO, Permiso.entries.toSet()))
        // Nadie se desactiva a sí mismo.
        val yo = Usuario("a1", "Beto", Rol.ADMINISTRADOR, admin.permisos, activo = true, tienePin = true)
        falla { ReglasUsuarios.validarGestion(admin, yo, DatosUsuario("Beto", Rol.ADMINISTRADOR, admin.permisos, activo = false)) }
        // No se pueden dar permisos que uno no tiene.
        val adminLimitado = admin.copy(permisos = admin.permisos - Permiso.VER_COSTOS_Y_GANANCIAS)
        val mensaje = falla { ReglasUsuarios.validarGestion(adminLimitado, vendedora, datosVendedora.copy(permisos = datosVendedora.permisos + Permiso.VER_COSTOS_Y_GANANCIAS)) }
        assertTrue(mensaje.contains("costos"))
        // Pero puede editar a alguien que ya tenía ese permiso, sin sacárselo.
        val conCostos = vendedora.copy(permisos = vendedora.permisos + Permiso.VER_COSTOS_Y_GANANCIAS)
        ReglasUsuarios.validarGestion(adminLimitado, conCostos, datosVendedora.copy(nombre = "Dani P.", permisos = conCostos.permisos))
    }

    @Test
    fun cadaUnoCambiaSuPinYElDelDuenoSoloElDueno() {
        ReglasUsuarios.validarCambioDePin(encargada.copy(usuarioId = "v1"), vendedora)
        ReglasUsuarios.validarCambioDePin(admin, vendedora)
        falla { ReglasUsuarios.validarCambioDePin(encargada, vendedora) }
        falla { ReglasUsuarios.validarCambioDePin(admin, usuarioDueno) }
        ReglasUsuarios.validarCambioDePin(dueno, usuarioDueno)
    }

    @Test
    fun despuesDeCincoErroresHayQueEsperarCadaVezMas() {
        var ahora = 1_000_000L
        val control = ControlIntentos { ahora }
        repeat(4) { control.fallo("u1") }
        assertEquals(0L, control.espera("u1"))
        control.fallo("u1")
        assertEquals(30_000L, control.espera("u1"))
        ahora += 30_000
        assertEquals(0L, control.espera("u1"))
        control.fallo("u1")
        assertEquals(60_000L, control.espera("u1"))
        repeat(10) { control.fallo("u1") }
        assertEquals(480_000L, control.espera("u1"))
        // Otro usuario no se ve afectado, y acertar borra los errores.
        assertEquals(0L, control.espera("u2"))
        control.exito("u1")
        assertEquals(0L, control.espera("u1"))
    }

    @Test
    fun accionesDelRegistroSeMuestranLegibles() {
        assertEquals("Pago anulado", ReglasUsuarios.textoAccion("PAGO_ANULADO"))
        assertEquals("Copia restaurada", ReglasUsuarios.textoAccion("COPIA_RESTAURADA"))
    }
}
