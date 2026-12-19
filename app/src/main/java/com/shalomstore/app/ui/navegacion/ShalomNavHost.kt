package com.shalomstore.app.ui.navegacion

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shalomstore.app.ui.inicio.InicioScreen
import kotlinx.serialization.Serializable

// Rutas de la app. Cada pantalla nueva suma su ruta acá (etapa 1 en adelante).

@Serializable
data object RutaInicio

@Composable
fun ShalomNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = RutaInicio) {
        composable<RutaInicio> {
            InicioScreen()
        }
    }
}
