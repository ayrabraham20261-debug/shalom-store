package com.shalomstore.app.domain.repositorio

import com.shalomstore.app.domain.modelo.ResumenTienda
import kotlinx.coroutines.flow.Flow

interface ResumenRepositorio {

    /** Se actualiza solo cada vez que cambia la base de datos del celular. */
    fun observarResumen(): Flow<ResumenTienda>
}
