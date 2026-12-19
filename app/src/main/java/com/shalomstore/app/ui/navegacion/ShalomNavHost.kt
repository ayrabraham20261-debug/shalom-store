package com.shalomstore.app.ui.navegacion

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.shalomstore.app.ui.live.LiveScreen
import com.shalomstore.app.ui.live.TransmisionScreen
import com.shalomstore.app.ui.finanzas.GastosScreen
import com.shalomstore.app.ui.finanzas.ReportesScreen
import com.shalomstore.app.ui.inicio.InicioScreen
import com.shalomstore.app.ui.inventario.InventarioScreen
import com.shalomstore.app.ui.inventario.ProductoDetalleScreen
import com.shalomstore.app.ui.inventario.ProductoFormScreen
import com.shalomstore.app.ui.usuarios.RegistroScreen
import com.shalomstore.app.ui.usuarios.UsuarioFormScreen
import com.shalomstore.app.ui.usuarios.UsuariosScreen

private data class Pestana(val titulo: String, val icono: ImageVector, val ruta: Any)

private fun nombreDeRuta(ruta: Any): String? = ruta::class.qualifiedName

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShalomNavHost(
    sesion: Sesion,
    perfilesActivos: Boolean,
    alCambiarUsuario: () -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val pestanas = listOf(
        Pestana("Inicio", Icons.Filled.Home, RutaInicio),
        Pestana("Live", Icons.Filled.PlayArrow, RutaLive),
        Pestana("Clientes", Icons.Filled.Person, RutaClientes),
        Pestana("Inventario", Icons.Filled.ShoppingCart, RutaInventario),
        Pestana("Más", Icons.Filled.Menu, RutaMas),
    )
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
                NavigationBar {
                    pestanas.forEach { pestana ->
                        NavigationBarItem(
                            selected = rutaActual == nombreDeRuta(pestana.ruta),
                            onClick = { irAPestana(pestana.ruta) },
                            icon = { Icon(imageVector = pestana.icono, contentDescription = null) },
                            label = { Text(pestana.titulo) },
                        )
                    }
                }
            }
        },
    ) { relleno ->
        NavHost(
            navController = navController,
            startDestination = RutaInicio,
            modifier = Modifier
                .padding(relleno)
                .consumeWindowInsets(relleno),
        ) {
            composable<RutaInicio> {
                InicioScreen(
                    alIrAlLive = { irAPestana(RutaLive) },
                    alNuevoCliente = { navController.navigate(RutaClienteForm()) },
                    alIrACobranzas = { navController.navigate(RutaCobranzas) },
                    alIrAReportes = { navController.navigate(RutaReportes) },
                    alIrAInventario = { irAPestana(RutaInventario) },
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
                        OpcionMenu("Cajas y cobranzas", "Cajas abiertas, vencidas y deudores", Icons.Filled.Warning) {
                            navController.navigate(RutaCobranzas)
                        }.takeIf { puede(Permiso.REGISTRAR_PAGOS, Permiso.VER_REPORTES) },
                        OpcionMenu("Reportes", "Ventas, ganancias, lives y lo más vendido", Icons.Filled.Star) {
                            navController.navigate(RutaReportes)
                        }.takeIf { puede(Permiso.VER_REPORTES) },
                        OpcionMenu("Gastos", "Envíos, publicidad, bolsas y demás gastos", Icons.Filled.DateRange) {
                            navController.navigate(RutaGastos)
                        }.takeIf { puede(Permiso.GESTIONAR_GASTOS) },
                        OpcionMenu("Copias de seguridad y planillas", "Copias, restaurar y exportar a Excel", Icons.Filled.Refresh) {
                            navController.navigate(RutaCopias)
                        }.takeIf { puede(Permiso.HACER_COPIAS, Permiso.VER_REPORTES) },
                        OpcionMenu(
                            "Usuarios y permisos",
                            if (perfilesActivos) "Empleados, PIN y qué puede hacer cada uno" else "Activá los perfiles con PIN para tu equipo",
                            Icons.Filled.Face,
                        ) {
                            navController.navigate(RutaUsuarios)
                        }.takeIf { perfilesActivos || puede(Permiso.GESTIONAR_USUARIOS) },
                        OpcionMenu("Registro de cambios", "Quién anuló, ajustó o cambió cada cosa", Icons.AutoMirrored.Filled.List) {
                            navController.navigate(RutaRegistro)
                        }.takeIf { puede(Permiso.VER_AUDITORIA) },
                        OpcionMenu("Ajustes", "Datos de la tienda y números de caja", Icons.Filled.Settings) {
                            navController.navigate(RutaAjustes)
                        }.takeIf { puede(Permiso.CONFIGURAR_TIENDA) },
                        OpcionMenu("Cambiar de usuario", "Salir y volver a la pantalla de perfiles", Icons.Filled.Lock, alCambiarUsuario)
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
