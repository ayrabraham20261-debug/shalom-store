package com.shalomstore.app.di

import com.shalomstore.app.data.copias.ExportadorCsv
import com.shalomstore.app.data.sync.AlmacenSync
import com.shalomstore.app.data.sync.AlmacenSyncRoom
import com.shalomstore.app.data.copias.GestorCopias
import com.shalomstore.app.data.repositorio.ClientesRepositorioImpl
import com.shalomstore.app.data.repositorio.UsuariosRepositorioImpl
import com.shalomstore.app.data.repositorio.FinanzasRepositorioImpl
import com.shalomstore.app.data.repositorio.InventarioRepositorioImpl
import com.shalomstore.app.data.repositorio.ResumenRepositorioImpl
import com.shalomstore.app.data.repositorio.TiendaRepositorioImpl
import com.shalomstore.app.data.repositorio.VentasRepositorioImpl
import com.shalomstore.app.data.servicios.FotosRepositorioImpl
import com.shalomstore.app.data.servicios.SesionLocal
import com.shalomstore.app.domain.repositorio.AccesoRepositorio
import com.shalomstore.app.domain.repositorio.ClientesRepositorio
import com.shalomstore.app.domain.repositorio.UsuariosRepositorio
import com.shalomstore.app.domain.repositorio.CopiasRepositorio
import com.shalomstore.app.domain.repositorio.ExportacionRepositorio
import com.shalomstore.app.domain.repositorio.FinanzasRepositorio
import com.shalomstore.app.domain.repositorio.FotosRepositorio
import com.shalomstore.app.domain.repositorio.InventarioRepositorio
import com.shalomstore.app.domain.repositorio.ResumenRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.domain.repositorio.TiendaRepositorio
import com.shalomstore.app.domain.repositorio.VentasRepositorio
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Une cada interfaz del dominio con su implementación en la capa de datos. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoriosModule {

    @Binds
    abstract fun vincularResumen(impl: ResumenRepositorioImpl): ResumenRepositorio

    @Binds
    abstract fun vincularSesion(impl: SesionLocal): SesionRepositorio

    @Binds
    abstract fun vincularAcceso(impl: SesionLocal): AccesoRepositorio

    @Binds
    abstract fun vincularUsuarios(impl: UsuariosRepositorioImpl): UsuariosRepositorio

    @Binds
    abstract fun vincularTienda(impl: TiendaRepositorioImpl): TiendaRepositorio

    @Binds
    abstract fun vincularClientes(impl: ClientesRepositorioImpl): ClientesRepositorio

    @Binds
    abstract fun vincularInventario(impl: InventarioRepositorioImpl): InventarioRepositorio

    @Binds
    abstract fun vincularVentas(impl: VentasRepositorioImpl): VentasRepositorio

    @Binds
    abstract fun vincularFinanzas(impl: FinanzasRepositorioImpl): FinanzasRepositorio

    @Binds
    abstract fun vincularAlmacenSync(impl: AlmacenSyncRoom): AlmacenSync

    @Binds
    abstract fun vincularCopias(impl: GestorCopias): CopiasRepositorio

    @Binds
    abstract fun vincularExportacion(impl: ExportadorCsv): ExportacionRepositorio

    @Binds
    abstract fun vincularFotos(impl: FotosRepositorioImpl): FotosRepositorio
}
