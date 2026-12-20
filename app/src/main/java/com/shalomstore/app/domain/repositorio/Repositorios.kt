package com.shalomstore.app.domain.repositorio

import com.shalomstore.app.core.modelo.EstadoCliente
import com.shalomstore.app.core.modelo.MetodoPago
import com.shalomstore.app.core.modelo.TipoFoto
import com.shalomstore.app.core.modelo.TipoPago
import com.shalomstore.app.domain.modelo.CajaAbierta
import com.shalomstore.app.domain.modelo.Categoria
import com.shalomstore.app.domain.modelo.ClienteCreado
import com.shalomstore.app.domain.modelo.ClienteDetalle
import com.shalomstore.app.domain.modelo.ClienteResumen
import com.shalomstore.app.domain.modelo.ConfigTienda
import com.shalomstore.app.domain.modelo.CopiaInfo
import com.shalomstore.app.domain.modelo.CostoProducto
import com.shalomstore.app.domain.modelo.DatosCliente
import com.shalomstore.app.domain.modelo.DatosEntrega
import com.shalomstore.app.domain.modelo.DatosGasto
import com.shalomstore.app.domain.modelo.DatosProducto
import com.shalomstore.app.domain.modelo.DatosUsuario
import com.shalomstore.app.domain.modelo.Deudor
import com.shalomstore.app.domain.modelo.EntregaVista
import com.shalomstore.app.domain.modelo.EstadoAcceso
import com.shalomstore.app.domain.modelo.GastoPorCategoria
import com.shalomstore.app.domain.modelo.GastoVista
import com.shalomstore.app.domain.modelo.ItemCajaVista
import com.shalomstore.app.domain.modelo.LineaIngreso
import com.shalomstore.app.domain.modelo.MovimientoVista
import com.shalomstore.app.domain.modelo.PagoVista
import com.shalomstore.app.domain.modelo.Planilla
import com.shalomstore.app.domain.modelo.ProductoDetalle
import com.shalomstore.app.domain.modelo.ProductoResumen
import com.shalomstore.app.domain.modelo.ProductoVendido
import com.shalomstore.app.domain.modelo.RegistroCambio
import com.shalomstore.app.domain.modelo.ResumenCopia
import com.shalomstore.app.domain.modelo.ResumenPeriodo
import com.shalomstore.app.domain.modelo.SaldoCliente
import com.shalomstore.app.domain.modelo.Sesion
import com.shalomstore.app.domain.modelo.SolicitudApartado
import com.shalomstore.app.domain.modelo.TransmisionResumen
import com.shalomstore.app.domain.modelo.Usuario
import com.shalomstore.app.domain.modelo.VarianteConStock
import com.shalomstore.app.domain.modelo.VarianteStockBajo
import com.shalomstore.app.domain.modelo.VentaFechada
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface SesionRepositorio {
    val sesion: StateFlow<Sesion>
    fun actual(): Sesion = sesion.value
}

/** Entrar y salir con PIN en este celular. */
interface AccesoRepositorio {
    val estado: StateFlow<EstadoAcceso>

    /** Perfiles activos que tienen PIN en este celular. */
    fun observarPerfiles(): Flow<List<Usuario>>

    /** Entra con el PIN. Si está mal, avisa (y después de varios errores hay que esperar). */
    suspend fun ingresar(usuarioId: String, pin: String)

    /** Con el código de recuperación, el dueño/a pone un PIN nuevo. Devuelve el código nuevo (todavía no entra). */
    suspend fun recuperarDueno(codigo: String, pinNuevo: String): String

    /** "Cambiar de usuario": vuelve a la pantalla de perfiles. */
    fun bloquear()
}

interface UsuariosRepositorio {
    fun observarUsuarios(): Flow<List<Usuario>>
    suspend fun usuario(id: String): Usuario?

    /** El dueño/a pone su PIN y desde ahí cada persona entra con el suyo. Devuelve el código de recuperación. */
    suspend fun activarPerfiles(nombreDueno: String, pin: String): String

    /** Crea o edita un empleado. Al crear, el PIN es obligatorio. */
    suspend fun guardar(id: String?, datos: DatosUsuario, pinNuevo: String?): String
    suspend fun cambiarPin(usuarioId: String, pinNuevo: String)
    fun observarRegistro(limite: Int = 300): Flow<List<RegistroCambio>>
}

interface TiendaRepositorio {
    fun observarConfig(): Flow<ConfigTienda>
    suspend fun config(): ConfigTienda
    suspend fun guardarConfig(config: ConfigTienda)
}

interface ClientesRepositorio {
    /** Busca por nombre, apodo, @ de TikTok o número de caja. Texto vacío = todos. */
    fun observarClientes(texto: String): Flow<List<ClienteResumen>>
    fun observarCliente(id: String): Flow<ClienteDetalle?>
    fun observarSaldo(id: String): Flow<SaldoCliente>
    suspend fun buscarPorNumero(numero: Int): ClienteResumen?

    /** Crea el cliente. Si [numeroManual] es null, el número de caja se asigna solo. */
    suspend fun crear(datos: DatosCliente, numeroManual: Int? = null): ClienteCreado
    suspend fun actualizar(id: String, datos: DatosCliente)
    suspend fun cambiarEstado(id: String, estado: EstadoCliente)

    /** Baja lógica. Solo si no tiene prendas en la caja ni saldo pendiente. El número no se reutiliza. */
    suspend fun darDeBaja(id: String)
}

interface InventarioRepositorio {
    fun observarCategorias(): Flow<List<Categoria>>
    suspend fun crearCategoria(nombre: String): Categoria

    /** Busca por código o nombre. [categoriaId] null = todas. */
    fun observarProductos(texto: String, categoriaId: String?): Flow<List<ProductoResumen>>
    fun observarProducto(id: String): Flow<ProductoDetalle?>
    fun observarVariantes(productoId: String): Flow<List<VarianteConStock>>
    fun observarMovimientos(productoId: String): Flow<List<MovimientoVista>>
    fun observarCosto(productoId: String): Flow<CostoProducto>
    suspend fun variantes(productoId: String): List<VarianteConStock>

    /** Para el Modo Live: busca prendas activas por código o nombre. */
    suspend fun buscarParaVenta(texto: String): List<ProductoResumen>
    suspend fun sugerirCodigo(): String

    /** Crea o edita la prenda y sus variantes. Devuelve el id. */
    suspend fun guardarProducto(id: String?, datos: DatosProducto): String

    /** Entrada de mercadería. Si se informa el costo, se usa para calcular ganancias. */
    suspend fun registrarIngreso(productoId: String, lineas: List<LineaIngreso>, costoUnitario: Long?, proveedor: String)

    /** Suma (positivo) o resta (negativo) stock con un motivo. Queda en la auditoría. */
    suspend fun ajustarStock(varianteId: String, cantidad: Int, motivo: String)
    suspend fun cambiarActivo(productoId: String, activo: Boolean)

    /**
     * Elimina la prenda (borrado lógico): sale del inventario, del Modo Live y de las búsquedas.
     * Las ventas y reportes anteriores no cambian. Si tenía stock, queda en cero con un ajuste.
     * No se puede mientras tenga prendas apartadas en alguna caja.
     */
    suspend fun eliminarProducto(productoId: String)
}

interface VentasRepositorio {
    // ---- Lives ----
    fun observarLiveActivo(): Flow<TransmisionResumen?>
    fun observarTransmisiones(): Flow<List<TransmisionResumen>>
    fun observarTransmision(id: String): Flow<TransmisionResumen?>
    suspend fun iniciarLive(titulo: String): String
    suspend fun finalizarLive(id: String)

    // ---- Cajas (prendas apartadas) ----
    fun observarItemsDeTransmision(transmisionId: String): Flow<List<ItemCajaVista>>
    fun observarItemsDeCliente(clienteId: String): Flow<List<ItemCajaVista>>
    fun observarCajasAbiertas(): Flow<List<CajaAbierta>>

    /** Aparta la prenda en la caja del cliente y descuenta el stock. Lanza ErrorSinStock si no alcanza. */
    suspend fun apartar(solicitud: SolicitudApartado): String

    /** Cancela una prenda apartada y la devuelve al stock. */
    suspend fun cancelarApartado(itemId: String, motivo: String)

    // ---- Pagos y deudas ----
    fun observarPagos(clienteId: String): Flow<List<PagoVista>>
    suspend fun registrarPago(clienteId: String, tipo: TipoPago, monto: Long, metodo: MetodoPago, referencia: String, nota: String): String

    /** Los pagos no se borran: se anulan con motivo y queda registrado. */
    suspend fun anularPago(pagoId: String, motivo: String)
    fun observarDeudores(): Flow<List<Deudor>>

    // ---- Entregas ----
    fun observarEntregas(clienteId: String): Flow<List<EntregaVista>>
    suspend fun crearEntrega(clienteId: String, itemIds: List<String>, datos: DatosEntrega): String
    suspend fun marcarEntregada(entregaId: String)
    suspend fun registrarDevolucion(itemId: String, volverAlStock: Boolean, motivo: String)
}

interface FinanzasRepositorio {
    fun observarGastos(desde: Long, hasta: Long): Flow<List<GastoVista>>
    suspend fun guardarGasto(id: String?, datos: DatosGasto)
    suspend fun borrarGasto(id: String)
    fun observarResumen(desde: Long, hasta: Long): Flow<ResumenPeriodo>
    fun observarVentasFechadas(desde: Long, hasta: Long): Flow<List<VentaFechada>>
    fun observarTopProductos(desde: Long, hasta: Long): Flow<List<ProductoVendido>>
    fun observarGastosPorCategoria(desde: Long, hasta: Long): Flow<List<GastoPorCategoria>>
    fun observarLives(desde: Long, hasta: Long): Flow<List<TransmisionResumen>>
    fun observarStockBajo(umbral: Int): Flow<List<VarianteStockBajo>>
}

interface CopiasRepositorio {
    /** Copias guardadas en el celular, de la más nueva a la más vieja. */
    fun observarCopias(): Flow<List<CopiaInfo>>

    /** Crea un .zip con toda la base de datos y las fotos. Las automáticas conservan las últimas 7. */
    suspend fun crearCopia(automatica: Boolean): CopiaInfo

    /** Guarda una copia en el lugar que eligió la persona (Drive, Descargas…). */
    suspend fun exportarA(copia: CopiaInfo, uriDestino: String)

    /** Uri para compartir la copia con otra app (WhatsApp, mail…). */
    fun uriParaCompartir(copia: CopiaInfo): String

    /** Revisa un archivo de copia y dice qué contiene, sin tocar nada. */
    suspend fun leerResumen(uriOrigen: String): ResumenCopia

    /** Reemplaza todos los datos por los de la copia. Después hay que reiniciar la app. */
    suspend fun restaurar(uriOrigen: String)

    /** Al abrir la app después de restaurar, deja anotada la restauración en el registro de cambios. */
    suspend fun completarRestauracionPendiente()
}

interface ExportacionRepositorio {
    suspend fun exportar(planilla: Planilla, uriDestino: String)
}

data class FotoGuardada(val id: String, val ruta: String)

interface FotosRepositorio {
    /** Comprime y guarda la foto en la app. */
    suspend fun guardarDesdeUri(uri: String, tipo: TipoFoto): FotoGuardada

    /** Lugar temporal donde la cámara guarda la foto (uri de contenido). */
    fun nuevoDestinoCamara(): String
}
