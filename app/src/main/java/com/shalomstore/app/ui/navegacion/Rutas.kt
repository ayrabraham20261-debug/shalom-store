package com.shalomstore.app.ui.navegacion

import kotlinx.serialization.Serializable

// Rutas de la app (navegación tipada). Las de la barra de abajo no llevan datos.

@Serializable
data object RutaInicio

@Serializable
data object RutaClientes

@Serializable
data object RutaLive

@Serializable
data object RutaInventario

@Serializable
data object RutaMas

@Serializable
data class RutaClienteForm(val clienteId: String? = null)

@Serializable
data class RutaClienteDetalle(val clienteId: String)

@Serializable
data class RutaProductoForm(val productoId: String? = null)

@Serializable
data class RutaProductoDetalle(val productoId: String)

@Serializable
data class RutaTransmision(val transmisionId: String)

@Serializable
data object RutaCobranzas

@Serializable
data object RutaGastos

@Serializable
data object RutaReportes

@Serializable
data object RutaAjustes

@Serializable
data object RutaCopias

@Serializable
data object RutaUsuarios

@Serializable
data class RutaUsuarioForm(val usuarioId: String? = null)

@Serializable
data object RutaRegistro
