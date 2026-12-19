package com.shalomstore.app.domain.repositorio

import com.shalomstore.app.core.modelo.EstadoCliente
import com.shalomstore.app.core.modelo.TipoFoto
import com.shalomstore.app.domain.modelo.ClienteCreado
import com.shalomstore.app.domain.modelo.ClienteDetalle
import com.shalomstore.app.domain.modelo.ClienteResumen
import com.shalomstore.app.domain.modelo.ConfigTienda
import com.shalomstore.app.domain.modelo.DatosCliente
import com.shalomstore.app.domain.modelo.SaldoCliente
import com.shalomstore.app.domain.modelo.Sesion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface SesionRepositorio {
    val sesion: StateFlow<Sesion>
    fun actual(): Sesion = sesion.value
}

interface TiendaRepositorio {
    fun observarConfig(): Flow<ConfigTienda>
    suspend fun config(): ConfigTienda
    suspend fun guardarConfig(config: ConfigTienda)
}

interface ClientesRepositorio {
    /** Busca por nombre, apodo, @ de TikTok o número de caja. Texto vacío = todos. */
    fun observarClientes(texto: String): Flow<List<ClienteResumen>>
    fun observarCliente(id: String): Flow<ClienteDetalle?>
    fun observarSaldo(id: String): Flow<SaldoCliente>
    suspend fun buscarPorNumero(numero: Int): ClienteResumen?

    /** Crea el cliente. Si [numeroManual] es null, el número de caja se asigna solo. */
    suspend fun crear(datos: DatosCliente, numeroManual: Int? = null): ClienteCreado
    suspend fun actualizar(id: String, datos: DatosCliente)
    suspend fun cambiarEstado(id: String, estado: EstadoCliente)

    /** Baja lógica. Solo si no tiene prendas en la caja ni saldo pendiente. El número no se reutiliza. */
    suspend fun darDeBaja(id: String)
}

data class FotoGuardada(val id: String, val ruta: String)

interface FotosRepositorio {
    /** Comprime y guarda la foto en la app. */
    suspend fun guardarDesdeUri(uri: String, tipo: TipoFoto): FotoGuardada

    /** Lugar temporal donde la cámara guarda la foto (uri de contenido). */
    fun nuevoDestinoCamara(): String
}
