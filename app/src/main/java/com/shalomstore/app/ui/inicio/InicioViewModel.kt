package com.shalomstore.app.ui.inicio

import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.domain.modelo.Actividad
import com.shalomstore.app.domain.modelo.EscalaGrafico
import com.shalomstore.app.domain.modelo.Periodo
import com.shalomstore.app.domain.modelo.PuntoVentas
import com.shalomstore.app.domain.modelo.ResumenPeriodo
import com.shalomstore.app.domain.modelo.ResumenTienda
import com.shalomstore.app.domain.modelo.TipoActividad
import com.shalomstore.app.domain.modelo.TransmisionResumen
import com.shalomstore.app.domain.reglas.ReglasFinanzas
import com.shalomstore.app.domain.reglas.ReglasVentas
import com.shalomstore.app.domain.repositorio.FinanzasRepositorio
import com.shalomstore.app.domain.repositorio.ResumenRepositorio
import com.shalomstore.app.domain.repositorio.SesionRepositorio
import com.shalomstore.app.domain.repositorio.TiendaRepositorio
import com.shalomstore.app.domain.repositorio.VentasRepositorio
import com.shalomstore.app.ui.componentes.ViewModelBase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class InicioUiState(
    val cargando: Boolean = true,
    val nombreTienda: String = "SHALOM STORE",
    val resumen: ResumenTienda = ResumenTienda(),
    val hoy: ResumenPeriodo = ResumenPeriodo(),
    val live: TransmisionResumen? = null,
    /** Lo vendido en cada uno de los últimos 7 días (vacío si no puede ver montos). */
    val ventasSemana: List<PuntoVentas> = emptyList(),
    /** Talles/colores con 1 unidad o menos. */
    val stockBajo: Int = 0,
    /** Ventas, costo de lo vendido y gastos del mes (null si no puede ver ganancias). */
    val mes: ResumenPeriodo? = null,
    /** Clientes distintos que compraron hoy. */
    val pedidosHoy: Int = 0,
    /** Clientes que compraron en los últimos 30 días. */
    val clientesActivos: Int = 0,
    /** Lo último que pasó: apartados, pagos y entregas (solo lo que esta persona puede ver). */
    val actividad: List<Actividad> = emptyList(),
    /** Cajas abiertas que pasaron el plazo para pagar (0 si esta persona no ve cobranzas). */
    val cajasVencidas: Int = 0,
    /** Días para pagar lo apartado (Ajustes). */
    val diasLimiteApartado: Int = 7,
)

/** Lo que se suma al tablero en el rediseño: ganancia del mes, pedidos, clientes activos y actividad. */
private data class Extras(
    val mes: ResumenPeriodo?,
    val pedidosHoy: Int,
    val clientesActivos: Int,
    val actividad: List<Actividad>,
    val cajasVencidas: Int,
)

@HiltViewModel
class InicioViewModel @Inject constructor(
    resumen: ResumenRepositorio,
    finanzas: FinanzasRepositorio,
    ventas: VentasRepositorio,
    tienda: TiendaRepositorio,
    sesion: SesionRepositorio,
) : ViewModelBase() {

    private val actual = sesion.actual()

    /** Montos de ventas y deudas: solo para quien puede ver reportes. */
    val verNumeros: Boolean = actual.puede(Permiso.VER_REPORTES)
    val verCobranzas: Boolean = actual.puede(Permiso.REGISTRAR_PAGOS) || actual.puede(Permiso.VER_REPORTES)
    val puedeCrearClientes: Boolean = actual.puede(Permiso.GESTIONAR_CLIENTES) || actual.puede(Permiso.VENDER)

    /** La ganancia usa los costos: solo para quien puede verlos (igual que en Reportes). */
    val verGanancias: Boolean = actual.puede(Permiso.VER_COSTOS_Y_GANANCIAS)

    /** Nombre de quien entró con su PIN (vacío si el celular se usa sin perfiles). */
    val nombreUsuario: String = if (actual.usuarioId != null) actual.nombre else ""

    private val ahora = System.currentTimeMillis()
    private val rangoHoy = Periodo.HOY.rango(ahora)
    private val rangoMes = Periodo.MES.rango(ahora)
    private val desdeSemana = ReglasFinanzas.inicioUltimosDias(ahora, 7)
    private val desdeActivos = ReglasFinanzas.inicioUltimosDias(ahora, DIAS_CLIENTE_ACTIVO)

    private val ventasSemana: Flow<List<PuntoVentas>> = if (verNumeros) {
        finanzas.observarVentasFechadas(desdeSemana, rangoHoy.second).map { lista ->
            ReglasFinanzas.serieVentas(lista, desdeSemana, rangoHoy.second, EscalaGrafico.DIA)
        }
    } else {
        flowOf(emptyList())
    }

    private val mes: Flow<ResumenPeriodo?> = if (verGanancias) {
        finanzas.observarResumen(rangoMes.first, rangoMes.second)
    } else {
        flowOf(null)
    }

    /** El aviso de cajas vencidas es para quien cobra (lleva a Cobranzas). */
    private val cajasVencidas: Flow<Int> = if (verCobranzas) {
        combine(ventas.observarCajasAbiertas(), tienda.observarConfig()) { cajas, config ->
            ReglasVentas.cajasVencidas(cajas, ahora, config.diasLimiteApartado).size
        }
    } else {
        flowOf(0)
    }

    private val extras: Flow<Extras> = combine(
        mes,
        resumen.observarClientesQueCompraron(rangoHoy.first, rangoHoy.second),
        resumen.observarClientesQueCompraron(desdeActivos, rangoHoy.second),
        resumen.observarActividadReciente(LIMITE_ACTIVIDAD),
        cajasVencidas,
    ) { mes, pedidos, activos, actividad, vencidas ->
        // Los pagos y reintegros solo los ve quien cobra o mira reportes.
        val visibles = actividad.filter { verCobranzas || it.tipo == TipoActividad.APARTADO || it.tipo == TipoActividad.ENTREGA }
        Extras(mes, pedidos, activos, visibles, vencidas)
    }

    /** Números reales leídos de la base de datos del celular; se actualizan solos. */
    val estado: StateFlow<InicioUiState> = combine(
        combine(
            resumen.observarResumen(),
            finanzas.observarResumen(rangoHoy.first, rangoHoy.second),
            ventas.observarLiveActivo(),
            tienda.observarConfig(),
        ) { general, hoy, live, config ->
            InicioUiState(
                cargando = false,
                nombreTienda = config.nombre,
                resumen = general,
                hoy = hoy,
                live = live,
                diasLimiteApartado = config.diasLimiteApartado,
            )
        },
        ventasSemana,
        finanzas.observarStockBajo(umbral = 1).map { it.size },
        extras,
    ) { base, semana, stockBajo, extra ->
        base.copy(
            ventasSemana = semana,
            stockBajo = stockBajo,
            mes = extra.mes,
            pedidosHoy = extra.pedidosHoy,
            clientesActivos = extra.clientesActivos,
            actividad = extra.actividad,
            cajasVencidas = extra.cajasVencidas,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUiState())

    companion object {
        /** Un cliente está "activo" si compró en estos últimos días. */
        const val DIAS_CLIENTE_ACTIVO = 30

        /** Cuántos movimientos muestra la actividad reciente. */
        const val LIMITE_ACTIVIDAD = 6
    }
}
