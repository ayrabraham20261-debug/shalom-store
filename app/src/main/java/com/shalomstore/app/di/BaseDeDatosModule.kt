package com.shalomstore.app.di

import android.content.Context
import androidx.room.Room
import com.shalomstore.app.core.util.Reloj
import com.shalomstore.app.data.local.ShalomDatabase
import com.shalomstore.app.data.local.dao.ClienteDao
import com.shalomstore.app.data.local.dao.ExportacionDao
import com.shalomstore.app.data.local.dao.UsuarioDao
import com.shalomstore.app.data.local.dao.FinanzasDao
import com.shalomstore.app.data.local.dao.InventarioDao
import com.shalomstore.app.data.local.dao.ResumenDao
import com.shalomstore.app.data.local.dao.SistemaDao
import com.shalomstore.app.data.local.dao.VentasDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BaseDeDatosModule {

    @Provides
    @Singleton
    fun proveerBaseDeDatos(@ApplicationContext contexto: Context): ShalomDatabase =
        Room.databaseBuilder(contexto, ShalomDatabase::class.java, ShalomDatabase.NOMBRE_ARCHIVO)
            // Sin "fallbackToDestructiveMigration": los datos nunca se borran solos al actualizar.
            .build()

    @Provides
    fun proveerReloj(): Reloj = Reloj { System.currentTimeMillis() }

    @Provides
    fun proveerResumenDao(baseDeDatos: ShalomDatabase): ResumenDao = baseDeDatos.resumenDao()

    @Provides
    fun proveerClienteDao(baseDeDatos: ShalomDatabase): ClienteDao = baseDeDatos.clienteDao()

    @Provides
    fun proveerInventarioDao(baseDeDatos: ShalomDatabase): InventarioDao = baseDeDatos.inventarioDao()

    @Provides
    fun proveerVentasDao(baseDeDatos: ShalomDatabase): VentasDao = baseDeDatos.ventasDao()

    @Provides
    fun proveerFinanzasDao(baseDeDatos: ShalomDatabase): FinanzasDao = baseDeDatos.finanzasDao()

    @Provides
    fun proveerUsuarioDao(baseDeDatos: ShalomDatabase): UsuarioDao = baseDeDatos.usuarioDao()

    @Provides
    fun proveerExportacionDao(baseDeDatos: ShalomDatabase): ExportacionDao = baseDeDatos.exportacionDao()

    @Provides
    fun proveerSistemaDao(baseDeDatos: ShalomDatabase): SistemaDao = baseDeDatos.sistemaDao()
}
