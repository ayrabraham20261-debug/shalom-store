package com.shalomstore.app.depuracion

import com.shalomstore.app.data.local.ShalomDatabase
import com.shalomstore.app.domain.repositorio.AccesoRepositorio
import com.shalomstore.app.domain.repositorio.ClientesRepositorio
import com.shalomstore.app.domain.repositorio.FinanzasRepositorio
import com.shalomstore.app.domain.repositorio.FotosRepositorio
import com.shalomstore.app.domain.repositorio.InventarioRepositorio
import com.shalomstore.app.domain.repositorio.UsuariosRepositorio
import com.shalomstore.app.domain.repositorio.VentasRepositorio
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Solo en la versión de prueba: deja que la prueba de capturas de pantalla cargue datos de muestra
 * usando los mismos repositorios que la app (con sus reglas y permisos). La app nunca lo usa.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AccesoDepuracion {
    fun acceso(): AccesoRepositorio
    fun usuarios(): UsuariosRepositorio
    fun clientes(): ClientesRepositorio
    fun inventario(): InventarioRepositorio
    fun ventas(): VentasRepositorio
    fun finanzas(): FinanzasRepositorio
    fun fotos(): FotosRepositorio
    fun baseDeDatos(): ShalomDatabase
}
