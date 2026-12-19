package com.shalomstore.app.di

import com.shalomstore.app.data.repositorio.ResumenRepositorioImpl
import com.shalomstore.app.domain.repositorio.ResumenRepositorio
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Une cada interfaz del dominio con su implementación en la capa de datos. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoriosModule {

    @Binds
    abstract fun vincularResumenRepositorio(impl: ResumenRepositorioImpl): ResumenRepositorio
}
