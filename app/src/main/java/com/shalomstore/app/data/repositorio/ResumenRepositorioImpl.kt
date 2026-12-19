package com.shalomstore.app.data.repositorio

import com.shalomstore.app.data.local.dao.ResumenDao
import com.shalomstore.app.domain.modelo.ResumenTienda
import com.shalomstore.app.domain.repositorio.ResumenRepositorio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ResumenRepositorioImpl @Inject constructor(
    private val dao: ResumenDao,
) : ResumenRepositorio {

    override fun observarResumen(): Flow<ResumenTienda> = combine(
        dao.observarCantidadClientes(),
        dao.observarCantidadProductos(),
        dao.observarCantidadApartados(),
        dao.observarDeudaTotal(),
        dao.observarCajasAbiertas(),
    ) { clientes, productos, apartados, deuda, cajas ->
        ResumenTienda(
            clientes = clientes,
            productos = productos,
            apartados = apartados,
            deudaTotalCentavos = deuda,
            cajasAbiertas = cajas,
        )
    }
}
