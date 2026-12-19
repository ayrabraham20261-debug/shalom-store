package com.shalomstore.app.di

import android.content.Context
import androidx.room.Room
import com.shalomstore.app.data.local.ShalomDatabase
import com.shalomstore.app.data.local.dao.ResumenDao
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
    fun proveerResumenDao(baseDeDatos: ShalomDatabase): ResumenDao = baseDeDatos.resumenDao()
}
