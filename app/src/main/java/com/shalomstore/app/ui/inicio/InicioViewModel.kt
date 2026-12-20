package com.shalomstore.app.ui.inicio

import androidx.lifecycle.viewModelScope
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.domain.modelo.EscalaGrafico
import com.shalomstore.app.domain.modelo.Periodo
import com.shalomstore.app.domain.modelo.PuntoVentas
import com.shalomstore.app.domain.modelo.ResumenPeriodo
import com.shalomstore.app.domain.modelo.ResumenTienda
import com.shalomstore.app.domain.modelo.TransmisionResumen
import com.shalomstore.app.domain.reglas.ReglasFinanzas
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

    /** Nombre de quien entró con su PIN (vacío si el celular se usa sin perfiles). */
    val nombreUsuario: String = if (actual.usuarioId != null) actual.nombre else ""

    private val ahora = System.currentTimeMillis()
    private val rangoHoy = Periodo.HOY.rango(ahora)
    private val desdeSemana = ReglasFinanzas.inicioUltimosDias(ahora, 7)

    private val ventasSemana: Flow<List<PuntoVentas>> = if (verNumeros) {
        finanzas.observarVentasFechadas(desdeSemana, rangoHoy.second).map { lista ->
            ReglasFinanzas.serieVentas(lista, desdeSemana, rangoHoy.second, EscalaGrafico.DIA)
        }
    } else {
        flowOf(emptyList())
    }

    /** Números reales leídos de la base de datos del celular; se actualizan solos. */
    val estado: StateFlow<InicioUiState> = combine(
        combine(
            resumen.observarResumen(),
            finanzas.observarResumen(rangoHoy.first, rangoHoy.second),
            ventas.observarLiveActivo(),
            tienda.observarConfig(),
        ) { general, hoy, live, config ->
            InicioUiState(cargando = false, nombreTienda = config.nombre, resumen = general, hoy = hoy, live = live)
        },
        ventasSemana,
        finanzas.observarStockBajo(umbral = 1).map { it.size },
    ) { base, semana, stockBajo ->
        base.copy(ventasSemana = semana, stockBajo = stockBajo)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUiState())
}
