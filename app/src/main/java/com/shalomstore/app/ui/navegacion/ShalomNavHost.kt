package com.shalomstore.app.ui.navegacion

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.domain.modelo.Sesion
import com.shalomstore.app.ui.ajustes.AjustesScreen
import com.shalomstore.app.ui.ajustes.CopiasScreen
import com.shalomstore.app.ui.ajustes.MasScreen
import com.shalomstore.app.ui.ajustes.OpcionMenu
import com.shalomstore.app.ui.clientes.ClienteDetalleScreen
import com.shalomstore.app.ui.clientes.ClienteFormScreen
import com.shalomstore.app.ui.clientes.ClientesScreen
import com.shalomstore.app.ui.cobranzas.CobranzasScreen
import com.shalomstore.app.ui.finanzas.GastosScreen
import com.shalomstore.app.ui.finanzas.ReportesScreen
import com.shalomstore.app.ui.inicio.InicioScreen
import com.shalomstore.app.ui.inventario.InventarioScreen
import com.shalomstore.app.ui.inventario.ProductoDetalleScreen
import com.shalomstore.app.ui.inventario.ProductoFormScreen
import com.shalomstore.app.ui.live.LiveScreen
import com.shalomstore.app.ui.live.TransmisionScreen
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.usuarios.RegistroScreen
import com.shalomstore.app.ui.usuarios.UsuarioFormScreen
import com.shalomstore.app.ui.usuarios.UsuariosScreen

private fun nombreDeRuta(ruta: Any): String? = ruta::class.qualifiedName

private typealias Transicion = AnimatedContentTransitionScope<NavBackStackEntry>

/** Entre pestañas se funde suave; al entrar a una pantalla interna, desliza un poco desde el costado. */
private fun Transicion.entrePestanas(rutas: Set<String>): Boolean =
    initialState.destination.route in rutas && targetState.destination.route in rutas

private fun Transicion.animacionEntrada(rutas: Set<String>, volviendo: Boolean): EnterTransition =
    if (entrePestanas(rutas)) {
        fadeIn(tween(280, delayMillis = 60)) + scaleIn(tween(340, easing = FastOutSlowInEasing), initialScale = 0.985f)
    } else {
        fadeIn(tween(280)) + slideInHorizontally(tween(360, easing = FastOutSlowInEasing)) { ancho ->
            if (volviendo) -ancho / 14 else ancho / 8
        }
    }

private fun Transicion.animacionSalida(rutas: Set<String>, volviendo: Boolean): ExitTransition =
    if (entrePestanas(rutas)) {
        fadeOut(tween(160))
    } else {
        fadeOut(tween(240)) + slideOutHorizontally(tween(360, easing = FastOutSlowInEasing)) { ancho ->
            if (volviendo) ancho / 8 else -ancho / 14
        }
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShalomNavHost(
    sesion: Sesion,
    perfilesActivos: Boolean,
    alCambiarUsuario: () -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val pestanas = remember {
        listOf(
            Pestana("Inicio", IconosShalom.Inicio, RutaInicio),
            Pestana("Live", IconosShalom.Live, RutaLive),
            Pestana("Clientes", IconosShalom.Clientes, RutaClientes),
            Pestana("Inventario", IconosShalom.Percha, RutaInventario),
            Pestana("Más", IconosShalom.Mas, RutaMas),
        )
    }
    val rutasPestanas = remember(pestanas) { pestanas.mapNotNull { nombreDeRuta(it.ruta) }.toSet() }
    val entrada by navController.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route
    val mostrarBarra = pestanas.any { rutaActual == nombreDeRuta(it.ruta) }

    fun volver() {
        navController.popBackStack()
    }

    fun irAPestana(ruta: Any) {
        navController.navigate(ruta) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (mostrarBarra) {
                BarraInferiorShalom(
                    pestanas = pestanas,
                    esElegida = { rutaActual == nombreDeRuta(it.ruta) },
                    alElegir = { irAPestana(it.ruta) },
                )
            }
        },
    ) { relleno ->
        NavHost(
            navController = navController,
            startDestination = RutaInicio,
            modifier = Modifier
                .padding(relleno)
                .consumeWindowInsets(relleno),
            enterTransition = { animacionEntrada(rutasPestanas, volviendo = false) },
            exitTransition = { animacionSalida(rutasPestanas, volviendo = false) },
            popEnterTransition = { animacionEntrada(rutasPestanas, volviendo = true) },
            popExitTransition = { animacionSalida(rutasPestanas, volviendo = true) },
        ) {
            composable<RutaInicio> {
                InicioScreen(
                    alIrAlLive = { irAPestana(RutaLive) },
                    alNuevoCliente = { navController.navigate(RutaClienteForm()) },
                    alIrACobranzas = { navController.navigate(RutaCobranzas()) },
                    alVerCajasVencidas = { navController.navigate(RutaCobranzas(soloVencidas = true)) },
                    alIrAReportes = { navController.navigate(RutaReportes) },
                    alIrAInventario = { irAPestana(RutaInventario) },
                    alIrAClientes = { irAPestana(RutaClientes) },
                    alAbrirCliente = { id -> navController.navigate(RutaClienteDetalle(id)) },
                )
            }

            // ---- Clientes ----
            composable<RutaClientes> {
                ClientesScreen(
                    alAbrirCliente = { id -> navController.navigate(RutaClienteDetalle(id)) },
                    alNuevoCliente = { navController.navigate(RutaClienteForm()) },
                )
            }
            composable<RutaClienteForm> {
                ClienteFormScreen(
                    alVolver = ::volver,
                    alGuardar = { id, esNuevo ->
                        if (esNuevo) {
                            navController.navigate(RutaClienteDetalle(id)) {
                                popUpTo<RutaClienteForm> { inclusive = true }
                            }
                        } else {
                            volver()
                        }
                    },
                )
            }
            composable<RutaClienteDetalle> {
                ClienteDetalleScreen(
                    alVolver = ::volver,
                    alEditar = { id -> navController.navigate(RutaClienteForm(id)) },
                )
            }

            // ---- Live ----
            composable<RutaLive> {
                LiveScreen(
                    alAbrirTransmision = { id -> navController.navigate(RutaTransmision(id)) },
                    alAbrirCliente = { id -> navController.navigate(RutaClienteDetalle(id)) },
                )
            }
            composable<RutaTransmision> {
                TransmisionScreen(
                    alVolver = ::volver,
                    alAbrirCliente = { id -> navController.navigate(RutaClienteDetalle(id)) },
                )
            }
            composable<RutaCobranzas> {
                CobranzasScreen(
                    alVolver = ::volver,
                    alAbrirCliente = { id -> navController.navigate(RutaClienteDetalle(id)) },
                )
            }

            composable<RutaGastos> {
                GastosScreen(alVolver = ::volver)
            }
            composable<RutaReportes> {
                ReportesScreen(
                    alVolver = ::volver,
                    alAbrirTransmision = { id -> navController.navigate(RutaTransmision(id)) },
                    alAbrirProducto = { id -> navController.navigate(RutaProductoDetalle(id)) },
                )
            }

            // ---- Inventario ----
            composable<RutaInventario> {
                InventarioScreen(
                    alAbrirProducto = { id -> navController.navigate(RutaProductoDetalle(id)) },
                    alNuevoProducto = { navController.navigate(RutaProductoForm()) },
                )
            }
            composable<RutaProductoForm> {
                ProductoFormScreen(
                    alVolver = ::volver,
                    alGuardar = { id, esNuevo ->
                        if (esNuevo) {
                            navController.navigate(RutaProductoDetalle(id)) {
                                popUpTo<RutaProductoForm> { inclusive = true }
                            }
                        } else {
                            volver()
                        }
                    },
                )
            }
            composable<RutaProductoDetalle> {
                ProductoDetalleScreen(
                    alVolver = ::volver,
                    alEditar = { id -> navController.navigate(RutaProductoForm(id)) },
                )
            }

            // ---- Más (cada opción aparece solo si el usuario tiene el permiso) ----
            composable<RutaMas> {
                fun puede(vararg permisos: Permiso) = permisos.any { sesion.puede(it) }
                MasScreen(
                    usuario = if (perfilesActivos) "${sesion.nombre} · ${sesion.rol.etiqueta}" else null,
                    opciones = listOfNotNull(
                        OpcionMenu("Cajas y cobranzas", "Cajas abiertas, vencidas y deudores", IconosShalom.Caja) {
                            navController.navigate(RutaCobranzas())
                        }.takeIf { puede(Permiso.REGISTRAR_PAGOS, Permiso.VER_REPORTES) },
                        OpcionMenu("Reportes", "Ventas, ganancias, lives y lo más vendido", IconosShalom.Grafico) {
                            navController.navigate(RutaReportes)
                        }.takeIf { puede(Permiso.VER_REPORTES) },
                        OpcionMenu("Gastos", "Envíos, publicidad, bolsas y demás gastos", IconosShalom.Recibo) {
                            navController.navigate(RutaGastos)
                        }.takeIf { puede(Permiso.GESTIONAR_GASTOS) },
                        OpcionMenu("Copias de seguridad y planillas", "Copias, restaurar y exportar a Excel", IconosShalom.Nube) {
                            navController.navigate(RutaCopias)
                        }.takeIf { puede(Permiso.HACER_COPIAS, Permiso.VER_REPORTES) },
                        OpcionMenu(
                            "Usuarios y permisos",
                            if (perfilesActivos) "Empleados, PIN y qué puede hacer cada uno" else "Activá los perfiles con PIN para tu equipo",
                            IconosShalom.Escudo,
                        ) {
                            navController.navigate(RutaUsuarios)
                        }.takeIf { perfilesActivos || puede(Permiso.GESTIONAR_USUARIOS) },
                        OpcionMenu("Registro de cambios", "Quién anuló, ajustó o cambió cada cosa", IconosShalom.Registro) {
                            navController.navigate(RutaRegistro)
                        }.takeIf { puede(Permiso.VER_AUDITORIA) },
                        OpcionMenu("Ajustes", "Datos de la tienda y números de caja", IconosShalom.Ajustes) {
                            navController.navigate(RutaAjustes)
                        }.takeIf { puede(Permiso.CONFIGURAR_TIENDA) },
                        OpcionMenu("Cambiar de usuario", "Salir y volver a la pantalla de perfiles", IconosShalom.Candado, alCambiarUsuario)
                            .takeIf { perfilesActivos },
                    ),
                )
            }
            composable<RutaAjustes> {
                AjustesScreen(alVolver = ::volver)
            }
            composable<RutaCopias> {
                CopiasScreen(alVolver = ::volver)
            }
            composable<RutaUsuarios> {
                UsuariosScreen(
                    alVolver = ::volver,
                    alNuevo = { navController.navigate(RutaUsuarioForm()) },
                    alEditar = { id -> navController.navigate(RutaUsuarioForm(id)) },
                )
            }
            composable<RutaUsuarioForm> {
                UsuarioFormScreen(alVolver = ::volver)
            }
            composable<RutaRegistro> {
                RegistroScreen(alVolver = ::volver)
            }
        }
    }
}
