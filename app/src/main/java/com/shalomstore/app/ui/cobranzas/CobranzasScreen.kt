package com.shalomstore.app.ui.cobranzas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.modelo.CajaAbierta
import com.shalomstore.app.domain.modelo.ConfigTienda
import com.shalomstore.app.domain.modelo.Deudor
import com.shalomstore.app.domain.reglas.ReglasVentas
import com.shalomstore.app.domain.repositorio.TiendaRepositorio
import com.shalomstore.app.domain.repositorio.VentasRepositorio
import com.shalomstore.app.ui.componentes.BotonContorno
import com.shalomstore.app.ui.componentes.ChipFiltro
import com.shalomstore.app.ui.componentes.EstadoVacio
import com.shalomstore.app.ui.componentes.FotoRedonda
import com.shalomstore.app.ui.componentes.InsigniaCaja
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.Pildora
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.SelectorSegmentos
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TextoDorado
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.componentes.abrirWhatsApp
import com.shalomstore.app.ui.componentes.aparecer
import com.shalomstore.app.ui.navegacion.RutaCobranzas
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class CobranzasViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    ventas: VentasRepositorio,
    private val tienda: TiendaRepositorio,
) : ViewModelBase() {
    /** Si se llegó desde el aviso del Inicio: la lista de cajas abre mostrando solo las vencidas. */
    val abrirEnVencidas: Boolean = estadoGuardado.toRoute<RutaCobranzas>().soloVencidas

    val cajas: StateFlow<List<CajaAbierta>> = ventas.observarCajasAbiertas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val deudores: StateFlow<List<Deudor>> = ventas.observarDeudores()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val config: StateFlow<ConfigTienda> = tienda.observarConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConfigTienda())

    fun recordatorio(deudor: Deudor): String =
        "¡Hola ${deudor.nombre.trim().substringBefore(' ')}! 👋 Te recordamos que en ${config.value.nombre} " +
            "tu caja N° ${deudor.numeroCaja} tiene un saldo pendiente de ${Dinero.formatear(deudor.saldo)}. " +
            "Cuando puedas, avisanos por acá. ¡Gracias! ✨"
}

@Composable
fun CobranzasScreen(
    alVolver: () -> Unit,
    alAbrirCliente: (String) -> Unit,
    viewModel: CobranzasViewModel = hiltViewModel(),
) {
    val cajas by viewModel.cajas.collectAsStateWithLifecycle()
    val deudores by viewModel.deudores.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var pestana by rememberSaveable { mutableStateOf(0) }
    var soloVencidas by rememberSaveable { mutableStateOf(viewModel.abrirEnVencidas) }
    val ahora = remember { System.currentTimeMillis() }
    val vencidas = ReglasVentas.cajasVencidas(cajas, ahora, config.diasLimiteApartado)

    PantallaInterna(titulo = "Cajas y cobranzas", alVolver = alVolver) { relleno ->
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { ResumenCobranzas(cajas, deudores, Modifier.aparecer(0)) }
            item {
                SelectorSegmentos(
                    opciones = listOf("Cajas (${cajas.size})", "Deudores (${deudores.size})"),
                    elegido = pestana,
                    alElegir = { pestana = it },
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
            if (pestana == 0) {
                if (cajas.isNotEmpty()) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChipFiltro(texto = "Todas", elegido = !soloVencidas, alTocar = { soloVencidas = false }, cantidad = cajas.size)
                            ChipFiltro(
                                texto = "Vencidas",
                                elegido = soloVencidas,
                                alTocar = { soloVencidas = true },
                                icono = IconosShalom.Reloj,
                                colorIcono = Paleta.Coral,
                                cantidad = vencidas.size,
                            )
                        }
                    }
                }
                val visibles = if (soloVencidas) vencidas else cajas
                if (visibles.isEmpty()) {
                    item {
                        if (soloVencidas && cajas.isNotEmpty()) {
                            EstadoVacio(
                                titulo = "Ninguna caja vencida",
                                texto = "Todas las cajas abiertas están dentro de los ${config.diasLimiteApartado} días para pagar.",
                                icono = IconosShalom.Check,
                            )
                        } else {
                            EstadoVacio(
                                titulo = "No hay cajas abiertas",
                                texto = "Cuando se aparten prendas, cada caja aparece acá hasta que se entrega.",
                                icono = IconosShalom.Caja,
                            )
                        }
                    }
                }
                itemsIndexed(visibles, key = { _, caja -> caja.clienteId }) { indice, caja ->
                    val vencida = ReglasVentas.cajaVencida(caja.primerApartado, ahora, config.diasLimiteApartado)
                    TarjetaCaja(
                        caja = caja,
                        vencida = vencida,
                        diasAbierta = Fechas.diasEntre(caja.primerApartado, ahora),
                        alTocar = { alAbrirCliente(caja.clienteId) },
                        modifier = Modifier.aparecer(indice + 1),
                    )
                }
            } else {
                if (deudores.isEmpty()) {
                    item {
                        EstadoVacio(
                            titulo = "Nadie debe",
                            texto = "Cuando un cliente tenga saldo pendiente, aparece acá.",
                            icono = IconosShalom.Check,
                        )
                    }
                }
                itemsIndexed(deudores, key = { _, deudor -> deudor.clienteId }) { indice, deudor ->
                    TarjetaDeudor(
                        deudor = deudor,
                        alTocar = { alAbrirCliente(deudor.clienteId) },
                        alRecordar = { abrirWhatsApp(contexto, deudor.telefono, viewModel.recordatorio(deudor)) },
                        modifier = Modifier.aparecer(indice + 1),
                    )
                }
            }
        }
    }
}

/** Lo que hay para cobrar y lo que está apartado, en dos cifras grandes. */
@Composable
private fun ResumenCobranzas(cajas: List<CajaAbierta>, deudores: List<Deudor>, modifier: Modifier = Modifier) {
    TarjetaShalom(modifier = modifier.fillMaxWidth(), destacada = true, relleno = PaddingValues(20.dp)) {
        Row {
            Column(modifier = Modifier.weight(1f)) {
                Rotulo("A cobrar", color = Paleta.OroClaro)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = Dinero.entero(deudores.sumOf { it.saldo }),
                    style = Estilos.cifra.copy(fontSize = 26.sp),
                    color = if (deudores.isEmpty()) Paleta.Marfil else Paleta.Coral,
                    maxLines = 1,
                )
                Text(
                    text = if (deudores.size == 1) "1 cliente" else "${deudores.size} clientes",
                    style = MaterialTheme.typography.bodySmall,
                    color = Paleta.TextoSecundario,
                )
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Rotulo("Apartado", color = Paleta.OroClaro)
                Spacer(Modifier.height(4.dp))
                TextoDorado(texto = Dinero.entero(cajas.sumOf { it.totalApartado }), estilo = Estilos.cifra.copy(fontSize = 26.sp))
                Text(
                    text = "${cajas.sumOf { it.prendas }} prendas en ${cajas.size} cajas",
                    style = MaterialTheme.typography.bodySmall,
                    color = Paleta.TextoSecundario,
                )
            }
        }
    }
}

@Composable
private fun TarjetaCaja(caja: CajaAbierta, vencida: Boolean, diasAbierta: Long, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    TarjetaShalom(
        modifier = modifier.fillMaxWidth(),
        alTocar = alTocar,
        forma = RoundedCornerShape(22.dp),
        relleno = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InsigniaCaja(numero = caja.numeroCaja)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(caja.nombre, style = MaterialTheme.typography.titleMedium, color = Paleta.Marfil, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = (if (caja.prendas == 1) "1 prenda" else "${caja.prendas} prendas") + " · desde ${Fechas.fecha(caja.primerApartado)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Paleta.TextoTenue,
                )
                if (vencida) {
                    Spacer(Modifier.height(6.dp))
                    Pildora(
                        texto = if (diasAbierta == 1L) "Vencida · 1 día" else "Vencida · $diasAbierta días",
                        color = Paleta.Coral,
                        icono = IconosShalom.Reloj,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(Dinero.formatear(caja.totalApartado), style = Estilos.cifraChica.copy(fontSize = 15.sp), color = Paleta.Champagne)
                if (caja.saldo > 0) {
                    Text("debe ${Dinero.formatear(caja.saldo)}", style = MaterialTheme.typography.labelSmall, color = Paleta.Coral)
                } else {
                    Rotulo("Pagada", color = Paleta.Jade)
                }
            }
        }
    }
}

@Composable
private fun TarjetaDeudor(deudor: Deudor, alTocar: () -> Unit, alRecordar: () -> Unit, modifier: Modifier = Modifier) {
    TarjetaShalom(
        modifier = modifier.fillMaxWidth(),
        alTocar = alTocar,
        forma = RoundedCornerShape(22.dp),
        relleno = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FotoRedonda(ruta = deudor.fotoRuta, nombre = deudor.nombre, tamano = 50.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(deudor.nombre, style = MaterialTheme.typography.titleMedium, color = Paleta.Marfil, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "Caja ${deudor.numeroCaja}" + (deudor.usuarioTiktok?.let { " · @$it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = Paleta.TextoTenue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = Dinero.formatear(deudor.saldo),
                    style = Estilos.cifraChica,
                    color = Paleta.Coral,
                )
            }
            BotonContorno(texto = "Recordar", alTocar = alRecordar, icono = IconosShalom.Mensaje)
        }
    }
}
