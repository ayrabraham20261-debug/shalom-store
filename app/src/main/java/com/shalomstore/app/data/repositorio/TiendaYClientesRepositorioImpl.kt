package com.shalomstore.app.data.repositorio

import androidx.room.withTransaction
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.EstadoCliente
import com.shalomstore.app.core.util.Ids
import com.shalomstore.app.core.util.Textos
import com.shalomstore.app.data.local.ShalomDatabase
import com.shalomstore.app.data.local.dao.ClienteDao
import com.shalomstore.app.data.local.dao.SistemaDao
import com.shalomstore.app.data.local.entidades.BloqueNumeracionEntity
import com.shalomstore.app.data.local.entidades.ClienteEntity
import com.shalomstore.app.data.local.entidades.TiendaEntity
import com.shalomstore.app.data.servicios.Auditor
import com.shalomstore.app.data.servicios.Guardia
import com.shalomstore.app.data.servicios.Sellos
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.ClienteCreado
import com.shalomstore.app.domain.modelo.ClienteDetalle
import com.shalomstore.app.domain.modelo.ClienteResumen
import com.shalomstore.app.domain.modelo.ConfigTienda
import com.shalomstore.app.domain.modelo.DatosCliente
import com.shalomstore.app.domain.modelo.SaldoCliente
import com.shalomstore.app.domain.reglas.AsignadorNumeros
import com.shalomstore.app.domain.reglas.BloqueNumeros
import com.shalomstore.app.domain.reglas.FuenteNumeracion
import com.shalomstore.app.domain.reglas.NumeracionCajas
import com.shalomstore.app.domain.reglas.ReglasClientes
import com.shalomstore.app.domain.repositorio.ClientesRepositorio
import com.shalomstore.app.domain.repositorio.TiendaRepositorio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private const val ID_TIENDA_LOCAL = "local"

private fun TiendaEntity.aConfig() = ConfigTienda(
    nombre = nombre,
    diasLimiteApartado = diasLimiteApartado,
    inicioNumeracionAutomatica = inicioNumeracionAutomatica,
    tamanoBloqueNumeracion = tamanoBloqueNumeracion,
)

@Singleton
class TiendaRepositorioImpl @Inject constructor(
    private val guardia: Guardia,
    private val sistemaDao: SistemaDao,
    private val sellos: Sellos,
    private val auditor: Auditor,
) : TiendaRepositorio {

    override fun observarConfig(): Flow<ConfigTienda> =
        sistemaDao.observarTienda().map { it?.aConfig() ?: ConfigTienda() }

    override suspend fun config(): ConfigTienda = sistemaDao.tienda()?.aConfig() ?: ConfigTienda()

    override suspend fun guardarConfig(config: ConfigTienda) {
        guardia.exigir(Permiso.CONFIGURAR_TIENDA)
        when {
            config.nombre.isBlank() -> throw ErrorDeNegocio("Escribí el nombre de la tienda.")
            config.diasLimiteApartado !in 1..90 -> throw ErrorDeNegocio("Los días para pagar van de 1 a 90.")
            config.inicioNumeracionAutomatica !in 1..1_000_000 -> throw ErrorDeNegocio("Revisá el número de inicio.")
            config.tamanoBloqueNumeracion !in 1..100 -> throw ErrorDeNegocio("El bloque va de 1 a 100 números.")
        }
        val actual = sistemaDao.tienda()
        val entidad = actual?.copy(
            nombre = config.nombre.trim(),
            diasLimiteApartado = config.diasLimiteApartado,
            inicioNumeracionAutomatica = config.inicioNumeracionAutomatica,
            tamanoBloqueNumeracion = config.tamanoBloqueNumeracion,
            sync = sellos.modificado(actual.sync),
        ) ?: TiendaEntity(
            id = ID_TIENDA_LOCAL,
            nombre = config.nombre.trim(),
            diasLimiteApartado = config.diasLimiteApartado,
            inicioNumeracionAutomatica = config.inicioNumeracionAutomatica,
            tamanoBloqueNumeracion = config.tamanoBloqueNumeracion,
            sync = sellos.nuevo(),
        )
        sistemaDao.guardarTienda(entidad)
        val inicioAnterior = actual?.inicioNumeracionAutomatica ?: ConfigTienda().inicioNumeracionAutomatica
        if (inicioAnterior != config.inicioNumeracionAutomatica) {
            // Los bloques viejos quedan cerrados: la numeración sigue desde el nuevo inicio.
            sistemaDao.agotarBloques()
            auditor.registrar(
                "NUMERACION_CAMBIADA", "tienda", entidad.id,
                "Inicio automático: $inicioAnterior → ${config.inicioNumeracionAutomatica}",
            )
        }
    }
}

@Singleton
class ClientesRepositorioImpl @Inject constructor(
    private val guardia: Guardia,
    private val db: ShalomDatabase,
    private val clienteDao: ClienteDao,
    private val sistemaDao: SistemaDao,
    private val tienda: TiendaRepositorio,
    private val sellos: Sellos,
    private val auditor: Auditor,
) : ClientesRepositorio {

    override fun observarClientes(texto: String): Flow<List<ClienteResumen>> =
        clienteDao.observarResumenes(Textos.normalizar(texto).removePrefix("@"))

    override fun observarCliente(id: String): Flow<ClienteDetalle?> = clienteDao.observarDetalle(id)

    override fun observarSaldo(id: String): Flow<SaldoCliente> =
        clienteDao.observarSaldo(id).map { it ?: SaldoCliente() }

    override suspend fun buscarPorNumero(numero: Int): ClienteResumen? = clienteDao.resumenPorNumero(numero)

    override suspend fun crear(datos: DatosCliente, numeroManual: Int?): ClienteCreado {
        guardia.exigirAlguno(Permiso.GESTIONAR_CLIENTES, Permiso.VENDER)
        ReglasClientes.validar(datos)?.let { throw ErrorDeNegocio(it) }
        val config = tienda.config()
        return db.withTransaction {
            val usuario = Textos.usuarioTiktok(datos.usuarioTiktok).ifBlank { null }
            if (usuario != null && clienteDao.idPorTiktok(usuario) != null) {
                throw ErrorDeNegocio("El usuario @$usuario ya es de otro cliente.")
            }
            val numero = if (numeroManual != null) {
                NumeracionCajas.validarNumeroManual(
                    numeroManual, config.inicioNumeracionAutomatica, clienteDao.existeNumero(numeroManual),
                )?.let { throw ErrorDeNegocio(it) }
                numeroManual
            } else {
                AsignadorNumeros(fuenteLocal(config)).siguiente()
            }
            val cliente = ClienteEntity(
                id = Ids.nuevo(),
                numeroCaja = numero,
                nombre = datos.nombre.trim(),
                apodo = datos.apodo.trim().ifBlank { null },
                usuarioTiktok = usuario,
                telefono = datos.telefono.trim().ifBlank { null },
                direccion = datos.direccion.trim().ifBlank { null },
                localidad = datos.localidad.trim().ifBlank { null },
                fotoId = datos.fotoId,
                notas = datos.notas.trim().ifBlank { null },
                textoBusqueda = ReglasClientes.textoBusqueda(datos),
                sync = sellos.nuevo(),
            )
            clienteDao.guardar(cliente)
            ClienteCreado(cliente.id, numero)
        }
    }

    override suspend fun actualizar(id: String, datos: DatosCliente) {
        guardia.exigir(Permiso.GESTIONAR_CLIENTES)
        ReglasClientes.validar(datos)?.let { throw ErrorDeNegocio(it) }
        db.withTransaction {
            val actual = clienteDao.obtener(id) ?: throw ErrorDeNegocio("El cliente ya no existe.")
            val usuario = Textos.usuarioTiktok(datos.usuarioTiktok).ifBlank { null }
            if (usuario != null) {
                val otro = clienteDao.idPorTiktok(usuario)
                if (otro != null && otro != id) throw ErrorDeNegocio("El usuario @$usuario ya es de otro cliente.")
            }
            clienteDao.guardar(
                actual.copy(
                    nombre = datos.nombre.trim(),
                    apodo = datos.apodo.trim().ifBlank { null },
                    usuarioTiktok = usuario,
                    telefono = datos.telefono.trim().ifBlank { null },
                    direccion = datos.direccion.trim().ifBlank { null },
                    localidad = datos.localidad.trim().ifBlank { null },
                    fotoId = datos.fotoId,
                    notas = datos.notas.trim().ifBlank { null },
                    textoBusqueda = ReglasClientes.textoBusqueda(datos),
                    sync = sellos.modificado(actual.sync),
                ),
            )
        }
    }

    override suspend fun cambiarEstado(id: String, estado: EstadoCliente) {
        guardia.exigir(Permiso.GESTIONAR_CLIENTES)
        val actual = clienteDao.obtener(id) ?: throw ErrorDeNegocio("El cliente ya no existe.")
        if (actual.estado == estado) return
        clienteDao.guardar(actual.copy(estado = estado, sync = sellos.modificado(actual.sync)))
        auditor.registrar(
            if (estado == EstadoCliente.BLOQUEADO) "CLIENTE_BLOQUEADO" else "CLIENTE_DESBLOQUEADO",
            "clientes", id, "Caja ${actual.numeroCaja} · ${actual.nombre}",
        )
    }

    override suspend fun darDeBaja(id: String) {
        guardia.exigir(Permiso.GESTIONAR_CLIENTES)
        db.withTransaction {
            val actual = clienteDao.obtener(id) ?: throw ErrorDeNegocio("El cliente ya no existe.")
            if (clienteDao.prendasApartadas(id) > 0) {
                throw ErrorDeNegocio("Tiene prendas en la caja. Entregalas o cancelalas antes de darlo de baja.")
            }
            val saldo = clienteDao.saldo(id)?.saldo ?: 0
            if (saldo != 0L) throw ErrorDeNegocio("Tiene saldo pendiente. Dejalo en cero antes de darlo de baja.")
            clienteDao.guardar(actual.copy(sync = sellos.borrado(actual.sync)))
            auditor.registrar("CLIENTE_BAJA", "clientes", id, "Caja ${actual.numeroCaja} · ${actual.nombre}")
        }
    }

    /** Numeración local: los bloques se reservan en este celular. */
    private fun fuenteLocal(config: ConfigTienda) = object : FuenteNumeracion {
        override suspend fun bloqueActivo(): BloqueNumeros? = sistemaDao.bloqueActivo()?.aDominio()

        override suspend fun reservarBloque(): BloqueNumeros {
            val rango = NumeracionCajas.proximoBloqueLocal(
                inicioAutomatico = config.inicioNumeracionAutomatica,
                maxNumeroUsado = clienteDao.maxNumero(),
                maxHastaBloques = sistemaDao.maxHastaBloques(),
                tamano = config.tamanoBloqueNumeracion,
            )
            val bloque = BloqueNumeracionEntity(
                id = Ids.nuevo(),
                desde = rango.first,
                hasta = rango.last,
                siguiente = rango.first,
                reservadoEn = sellos.ahora(),
            )
            sistemaDao.insertarBloque(bloque)
            return bloque.aDominio()
        }

        override suspend fun actualizarSiguiente(bloqueId: String, siguiente: Int) =
            sistemaDao.actualizarSiguiente(bloqueId, siguiente)

        override suspend fun numeroUsado(numero: Int): Boolean = clienteDao.existeNumero(numero)
    }

    private fun BloqueNumeracionEntity.aDominio() = BloqueNumeros(id, desde, hasta, siguiente)
}
