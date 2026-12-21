package com.shalomstore.app

import android.app.Application
import android.content.Context
import android.net.Uri
import com.shalomstore.app.core.modelo.CategoriaGasto
import com.shalomstore.app.core.modelo.EstadoItem
import com.shalomstore.app.core.modelo.MetodoPago
import com.shalomstore.app.core.modelo.Rol
import com.shalomstore.app.core.modelo.TipoEntrega
import com.shalomstore.app.core.modelo.TipoFoto
import com.shalomstore.app.core.modelo.TipoPago
import com.shalomstore.app.depuracion.AccesoDepuracion
import com.shalomstore.app.domain.modelo.DatosCliente
import com.shalomstore.app.domain.modelo.DatosEntrega
import com.shalomstore.app.domain.modelo.DatosGasto
import com.shalomstore.app.domain.modelo.DatosProducto
import com.shalomstore.app.domain.modelo.DatosUsuario
import com.shalomstore.app.domain.modelo.EstadoAcceso
import com.shalomstore.app.domain.modelo.LineaIngreso
import com.shalomstore.app.domain.modelo.SolicitudApartado
import com.shalomstore.app.domain.reglas.ReglasInventario
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import java.io.File

/**
 * Carga una tienda de muestra usando los repositorios reales de la app (con sus reglas),
 * para que las capturas de pantalla muestren cada sección con datos.
 * Las fotos son ilustraciones de muestra que viajan solo en el APK de prueba.
 */
object DatosDeMuestra {
    const val DUENA = "Abigail"
    const val PIN_DUENA = "2468"
    const val PRENDA_PARA_ELIMINAR = "Remera oversize Capri"
    const val PRENDA_APARTADA = "Pollera plisada París"
    const val PRENDA_DOS_COLORES = "Remera algodón Básica"

    private const val DIA = 24L * 60 * 60 * 1000

    private class Prenda(
        val foto: String,
        val codigo: String,
        val nombre: String,
        val categoria: String,
        val descripcion: String,
        val precio: Long,
        val costo: Long,
        val talles: List<String>,
        val colores: List<String>,
        val stockPorVariante: Int,
    )

    private val prendas = listOf(
        Prenda("vestido_milan", "VES-001", "Vestido satinado Milán", "Vestidos", "Satén con breteles finos, largo midi.", 58_000_00, 27_500_00, listOf("S", "M", "L"), listOf("Champagne"), 3),
        Prenda("blazer_roma", "BLA-002", "Blazer oversize Roma", "Abrigos", "Sastrero, forrado, con hombreras suaves.", 72_000_00, 34_000_00, listOf("S", "M", "L"), listOf("Negro"), 2),
        Prenda("jean_tokio", "JEA-003", "Jean wide leg Tokio", "Pantalones", "Tiro alto, rígido, botamanga ancha.", 46_000_00, 21_000_00, listOf("36", "38", "40", "42"), listOf("Azul"), 3),
        Prenda("remera_basica", "REM-004", PRENDA_DOS_COLORES, "Remeras", "Algodón peinado, cuello redondo.", 18_500_00, 7_200_00, listOf("S", "M", "L", "XL"), listOf("Blanco", "Negro"), 4),
        Prenda("puffer_oslo", "CAM-005", "Campera puffer Oslo", "Abrigos", "Inflable liviana, cierre metálico.", 89_000_00, 43_000_00, listOf("M", "L"), listOf("Oliva"), 1),
        Prenda("sweater_nordico", "SWE-006", "Sweater tejido Nórdico", "Tejidos", "Tejido grueso con puños acanalados.", 39_000_00, 17_500_00, listOf("Único"), listOf("Crudo"), 5),
        Prenda("pollera_paris", "POL-007", "Pollera plisada París", "Polleras", "Plisada, cintura elastizada.", 34_000_00, 15_000_00, listOf("S", "M"), listOf("Bordó"), 2),
        Prenda("buzo_lima", "BUZ-008", "Buzo con capucha Lima", "Buzos", "Frisa invierno, bolsillo canguro.", 42_000_00, 19_000_00, listOf("M", "L", "XL"), listOf("Gris melange"), 2),
        // Sin ventas: la prueba la elimina para comprobar "Eliminar prenda".
        Prenda("remera_capri", "REM-009", PRENDA_PARA_ELIMINAR, "Remeras", "Algodón liviano, corte amplio.", 21_000_00, 8_500_00, listOf("M", "L"), listOf("Celeste"), 2),
    )

    private val clientes = listOf(
        DatosCliente("Valentina Gómez", usuarioTiktok = "@vale.gomez", telefono = "11 5555-0101", localidad = "Lomas de Zamora"),
        DatosCliente("Martina López", usuarioTiktok = "@martu.lopez", telefono = "11 5555-0102", localidad = "Quilmes"),
        DatosCliente("Sofía Fernández", usuarioTiktok = "@sofi.fer", telefono = "11 5555-0103", localidad = "Avellaneda"),
        DatosCliente("Camila Rodríguez", usuarioTiktok = "@cami.rodri", telefono = "11 5555-0104", localidad = "Lanús"),
        DatosCliente("Lucía Martínez", usuarioTiktok = "@lu.martinez", telefono = "11 5555-0105", localidad = "Banfield"),
        DatosCliente("Julieta Sosa", usuarioTiktok = "@juli.sosa", telefono = "11 5555-0106", localidad = "Temperley"),
    )

    suspend fun cargar(contextoPrueba: Context, app: Application) {
        val d = EntryPointAccessors.fromApplication(app, AccesoDepuracion::class.java)
        d.acceso().estado.first { it != EstadoAcceso.CARGANDO }
        val ahora = System.currentTimeMillis()

        // Inventario con fotos e ingreso de stock
        val categorias = mutableMapOf<String, String>()
        val productos = mutableListOf<Pair<Prenda, String>>()
        for (prenda in prendas) {
            val categoriaId = categorias.getOrPut(prenda.categoria) { d.inventario().crearCategoria(prenda.categoria).id }
            val archivo = File(app.cacheDir, "${prenda.foto}.jpg")
            contextoPrueba.assets.open("muestras/${prenda.foto}.jpg").use { entrada ->
                archivo.outputStream().use { salida -> entrada.copyTo(salida) }
            }
            val foto = d.fotos().guardarDesdeUri(Uri.fromFile(archivo).toString(), TipoFoto.PRODUCTO)
            val id = d.inventario().guardarProducto(
                null,
                DatosProducto(
                    codigo = prenda.codigo,
                    nombre = prenda.nombre,
                    categoriaId = categoriaId,
                    descripcion = prenda.descripcion,
                    precioVenta = prenda.precio,
                    costo = prenda.costo,
                    fotoId = foto.id,
                    talles = prenda.talles,
                    colores = prenda.colores,
                ),
            )
            val variantes = d.inventario().variantes(id)
            d.inventario().registrarIngreso(id, variantes.map { LineaIngreso(it.id, prenda.stockPorVariante) }, prenda.costo, "Proveedor de Flores")
            productos += prenda to id
        }

        // Clientes con su número de caja
        val clientesCreados = clientes.map { d.clientes().crear(it) }

        // Un live de hace 9 días: Valentina retiró lo suyo y canceló un buzo; a Sofía le quedó
        // una remera apartada, así su caja queda vencida (el plazo para pagar es de 7 días).
        val livePasado = d.ventas().iniciarLive("Live del domingo")
        val valentina = clientesCreados[0].id
        val sweater = apartar(d, valentina, productos[5], livePasado)
        val jean = apartar(d, valentina, productos[2], livePasado)
        val buzo = apartar(d, valentina, productos[7], livePasado)
        apartar(d, clientesCreados[2].id, productos[3], livePasado)
        d.ventas().finalizarLive(livePasado)
        d.ventas().cancelarApartado(buzo, "Le quedaba grande")
        val retiro = d.ventas().crearEntrega(valentina, listOf(sweater, jean), DatosEntrega(TipoEntrega.RETIRO))
        val pagoDelDomingo = d.ventas().registrarPago(valentina, TipoPago.PAGO, 85_000_00, MetodoPago.EFECTIVO, "", "Lo del domingo")
        // Las fechas se corren para atrás directo en la base (solo en estos datos de muestra).
        val base = d.baseDeDatos().openHelper.writableDatabase
        base.execSQL("UPDATE transmisiones SET inicio = inicio - ?, fin = fin - ? WHERE id = ?", arrayOf<Any>(9 * DIA, 9 * DIA, livePasado))
        base.execSQL("UPDATE items_caja SET fechaApartado = fechaApartado - ? WHERE transmisionId = ?", arrayOf<Any>(9 * DIA, livePasado))
        base.execSQL("UPDATE items_caja SET fechaCierre = fechaCierre - ? WHERE id = ?", arrayOf<Any>(8 * DIA, buzo))
        base.execSQL("UPDATE items_caja SET fechaCierre = fechaCierre - ? WHERE entregaId = ?", arrayOf<Any>(7 * DIA, retiro))
        base.execSQL("UPDATE entregas SET fecha = fecha - ? WHERE id = ?", arrayOf<Any>(7 * DIA, retiro))
        base.execSQL("UPDATE pagos SET fecha = fecha - ? WHERE id = ?", arrayOf<Any>(7 * DIA, pagoDelDomingo))

        // Live en curso con prendas apartadas
        val live = d.ventas().iniciarLive("Live de los jueves")
        val ventas = listOf(0 to 0, 0 to 3, 1 to 1, 2 to 2, 3 to 5, 4 to 7, 5 to 6, 1 to 3, 0 to 6, 2 to 4)
        for ((indiceCliente, indicePrenda) in ventas) {
            apartar(d, clientesCreados[indiceCliente].id, productos[indicePrenda], live)
        }

        // Pagos: una clienta pagó todo, otras dejaron una seña
        d.ventas().registrarPago(clientesCreados[0].id, TipoPago.PAGO, 60_000_00, MetodoPago.TRANSFERENCIA, "", "Seña del live")
        d.ventas().registrarPago(clientesCreados[1].id, TipoPago.PAGO, 118_000_00, MetodoPago.MERCADO_PAGO, "", "")
        d.ventas().registrarPago(clientesCreados[3].id, TipoPago.PAGO, 20_000_00, MetodoPago.EFECTIVO, "", "")

        // Martina ya pagó todo: sus prendas salen por envío.
        val prendasMartina = d.ventas().observarItemsDeCliente(clientesCreados[1].id).first()
            .filter { it.estado == EstadoItem.APARTADO }
            .map { it.id }
        d.ventas().crearEntrega(
            clientesCreados[1].id,
            prendasMartina,
            DatosEntrega(TipoEntrega.ENVIO, costoEnvio = 4_500_00, empresa = "Moto", direccion = "Av. Mitre 1234, Quilmes"),
        )

        // Gastos de la semana
        val gastos = listOf(
            DatosGasto(ahora - 5 * DIA, CategoriaGasto.PUBLICIDAD, "Promoción del live en TikTok", 50_000_00, MetodoPago.TARJETA),
            DatosGasto(ahora - 3 * DIA, CategoriaGasto.ENVIOS, "Envíos por moto", 36_000_00, MetodoPago.EFECTIVO),
            DatosGasto(ahora - 2 * DIA, CategoriaGasto.PACKAGING, "Bolsas negras con logo", 14_500_00, MetodoPago.TRANSFERENCIA),
            DatosGasto(ahora - DIA, CategoriaGasto.COMISIONES, "Comisiones de Mercado Pago", 9_800_00, MetodoPago.MERCADO_PAGO),
        )
        gastos.forEach { d.finanzas().guardarGasto(null, it) }

        // Perfiles con PIN: la dueña y dos personas del equipo
        d.usuarios().activarPerfiles(DUENA, PIN_DUENA)
        d.usuarios().guardar(null, DatosUsuario("Rocío", Rol.VENDEDOR, Rol.VENDEDOR.permisosPorDefecto()), "1357")
        d.usuarios().guardar(null, DatosUsuario("Tomás", Rol.ENCARGADO, Rol.ENCARGADO.permisosPorDefecto()), "8642")
        d.acceso().bloquear()
    }

    /** Aparta una unidad del primer talle y color con stock. Devuelve el id de la prenda en la caja. */
    private suspend fun apartar(d: AccesoDepuracion, clienteId: String, prenda: Pair<Prenda, String>, live: String): String {
        val (datos, productoId) = prenda
        val variante = d.inventario().variantes(productoId).first { it.stock > 0 }
        return d.ventas().apartar(
            SolicitudApartado(
                clienteId = clienteId,
                productoId = productoId,
                varianteId = variante.id,
                descripcion = ReglasInventario.descripcion(datos.nombre, variante.talle, variante.color),
                cantidad = 1,
                precioUnitario = datos.precio,
                transmisionId = live,
            ),
        )
    }
}
