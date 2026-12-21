package com.shalomstore.app.ui.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.domain.modelo.Actividad
import com.shalomstore.app.domain.modelo.ResumenPeriodo
import com.shalomstore.app.domain.modelo.TipoActividad
import com.shalomstore.app.ui.componentes.AtajoRedondo
import com.shalomstore.app.ui.componentes.BotonContorno
import com.shalomstore.app.ui.componentes.BotonDorado
import com.shalomstore.app.ui.componentes.CargandoCentro
import com.shalomstore.app.ui.componentes.CifraAnimada
import com.shalomstore.app.ui.componentes.IconoEnCirculo
import com.shalomstore.app.ui.componentes.InsigniaCaja
import com.shalomstore.app.ui.componentes.LineaTendencia
import com.shalomstore.app.ui.componentes.PantallaPrincipal
import com.shalomstore.app.ui.componentes.Pildora
import com.shalomstore.app.ui.componentes.PulsoEnVivo
import com.shalomstore.app.ui.componentes.Rotulo
import com.shalomstore.app.ui.componentes.Separador
import com.shalomstore.app.ui.componentes.TarjetaIndicador
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.aparecer
import com.shalomstore.app.ui.tema.Estilos
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val argentina: Locale = Locale.forLanguageTag("es-AR")
private val formatoDiaLargo = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", argentina)
private val formatoMes = DateTimeFormatter.ofPattern("MMMM", argentina)

private fun saludo(hora: Int): String = when (hora) {
    in 5..11 -> "Buen día"
    in 12..19 -> "Buenas tardes"
    else -> "Buenas noches"
}

/**
 * Tablero de inicio: lo vendido hoy con la tendencia de la semana, los accesos rápidos, el aviso de cajas
 * vencidas, el live, la ganancia del mes, los números de la tienda y lo último que pasó.
 */
@Composable
fun InicioScreen(
    alIrAlLive: () -> Unit,
    alNuevoCliente: () -> Unit,
    alIrACobranzas: () -> Unit,
    alVerCajasVencidas: () -> Unit,
    alIrAReportes: () -> Unit,
    alIrAInventario: () -> Unit,
    alIrAClientes: () -> Unit,
    alAbrirCliente: (String) -> Unit,
    viewModel: InicioViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val ahora = LocalDateTime.now()
    val titulo = if (viewModel.nombreUsuario.isNotEmpty()) "Hola, ${viewModel.nombreUsuario}" else saludo(ahora.hour)

    PantallaPrincipal(titulo = titulo, sobretitulo = ahora.format(formatoDiaLargo)) { relleno ->
        if (estado.cargando) {
            CargandoCentro(Modifier.padding(relleno))
            return@PantallaPrincipal
        }
        val resumen = estado.resumen
        val irACobranzas = alIrACobranzas.takeIf { viewModel.verCobranzas }
        LazyColumn(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (viewModel.verNumeros) {
                item { TarjetaVentasHoy(estado, alIrAReportes, Modifier.aparecer(0)) }
            }
            item {
                // Arriba de todo, para llegar rápido en pleno live.
                Row(modifier = Modifier.fillMaxWidth().aparecer(1)) {
                    AtajoRedondo("Modo Live", IconosShalom.Live, alIrAlLive, Modifier.weight(1f))
                    if (viewModel.puedeCrearClientes) {
                        AtajoRedondo("Nuevo cliente", IconosShalom.Persona, alNuevoCliente, Modifier.weight(1f))
                    }
                    if (irACobranzas != null) {
                        AtajoRedondo("Cobranzas", IconosShalom.Billetera, irACobranzas, Modifier.weight(1f))
                    }
                    if (viewModel.verNumeros) {
                        AtajoRedondo("Reportes", IconosShalom.Grafico, alIrAReportes, Modifier.weight(1f))
                    } else {
                        AtajoRedondo("Inventario", IconosShalom.Percha, alIrAInventario, Modifier.weight(1f))
                    }
                }
            }
            if (estado.cajasVencidas > 0) {
                item { AvisoCajasVencidas(estado.cajasVencidas, estado.diasLimiteApartado, alVerCajasVencidas, Modifier.aparecer(2)) }
            }
            item { TarjetaLive(estado, viewModel.verNumeros, alIrAlLive, Modifier.aparecer(2)) }
            estado.mes?.let { mes ->
                item { TarjetaGananciaMes(mes, alIrAReportes, Modifier.aparecer(3)) }
            }
            item { TituloSeccion("La tienda", Modifier.aparecer(3)) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.aparecer(4)) {
                    TarjetaIndicador(
                        titulo = "Pedidos de hoy",
                        valor = estado.pedidosHoy.toString(),
                        icono = IconosShalom.Etiqueta,
                        detalle = "Clientes que compraron",
                        alTocar = irACobranzas,
                        modifier = Modifier.weight(1f),
                    )
                    TarjetaIndicador(
                        titulo = "Clientes activos",
                        valor = estado.clientesActivos.toString(),
                        icono = IconosShalom.Clientes,
                        detalle = "De ${resumen.clientes} · últimos ${InicioViewModel.DIAS_CLIENTE_ACTIVO} días",
                        alTocar = alIrAClientes,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.aparecer(5)) {
                    TarjetaIndicador(
                        titulo = "Cajas abiertas",
                        valor = resumen.cajasAbiertas.toString(),
                        icono = IconosShalom.Caja,
                        detalle = "${resumen.apartados} prendas apartadas",
                        alTocar = irACobranzas,
                        modifier = Modifier.weight(1f),
                    )
                    if (viewModel.verNumeros) {
                        TarjetaIndicador(
                            titulo = "A cobrar",
                            valor = Dinero.entero(resumen.deudaTotalCentavos),
                            icono = IconosShalom.Billetera,
                            detalle = "Saldo de todas las cajas",
                            colorValor = if (resumen.deudaTotalCentavos > 0) Paleta.Coral else null,
                            alTocar = irACobranzas,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        TarjetaIndicador(
                            titulo = "Apartadas",
                            valor = resumen.apartados.toString(),
                            icono = IconosShalom.Percha,
                            detalle = "Prendas en las cajas",
                            alTocar = irACobranzas,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.aparecer(6)) {
                    TarjetaIndicador(
                        titulo = "Prendas",
                        valor = resumen.productos.toString(),
                        icono = IconosShalom.Percha,
                        detalle = "En el inventario",
                        alTocar = alIrAInventario,
                        modifier = Modifier.weight(1f),
                    )
                    TarjetaIndicador(
                        titulo = "Por agotarse",
                        valor = estado.stockBajo.toString(),
                        icono = IconosShalom.Alerta,
                        detalle = if (estado.stockBajo > 0) "Talles con 1 o menos" else "Todo con stock",
                        colorValor = if (estado.stockBajo > 0) Paleta.Ambar else null,
                        alTocar = alIrAInventario,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item { TituloSeccion("Actividad reciente", Modifier.aparecer(7)) }
            item { TarjetaActividad(estado.actividad, viewModel.verNumeros, alAbrirCliente, Modifier.aparecer(8)) }
        }
    }
}

/** Lo vendido hoy en grande, con la tendencia de los últimos 7 días. */
@Composable
private fun TarjetaVentasHoy(estado: InicioUiState, alIrAReportes: () -> Unit, modifier: Modifier = Modifier) {
    val semana = estado.ventasSemana
    TarjetaShalom(modifier = modifier.fillMaxWidth(), alTocar = alIrAReportes, destacada = true, relleno = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Rotulo("Vendido hoy", color = Paleta.OroClaro, modifier = Modifier.weight(1f))
            Icon(imageVector = IconosShalom.Tendencia, contentDescription = null, tint = Paleta.Oro, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(6.dp))
        CifraAnimada(valor = estado.hoy.ventas, formato = Dinero::entero, estilo = Estilos.cifraGrande.copy(fontSize = 42.sp, lineHeight = 48.sp))
        Text(
            text = "${estado.hoy.prendas} prendas · cobrado ${Dinero.entero(estado.hoy.cobrado)}",
            style = MaterialTheme.typography.bodyMedium,
            color = Paleta.TextoSecundario,
        )
        if (semana.size >= 2) {
            Spacer(Modifier.height(16.dp))
            LineaTendencia(
                valores = semana.map { it.total },
                descripcion = "Ventas de los últimos 7 días",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp),
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Rotulo("Últimos 7 días", modifier = Modifier.weight(1f))
                Text(
                    text = Dinero.entero(semana.sumOf { it.total }),
                    style = Estilos.cifraChica.copy(fontSize = 16.sp),
                    color = Paleta.Marfil,
                )
            }
        }
    }
}

/** El live en curso (con su pulso rojo) o la invitación a empezar uno. */
@Composable
private fun TarjetaLive(estado: InicioUiState, verNumeros: Boolean, alIrAlLive: () -> Unit, modifier: Modifier = Modifier) {
    val live = estado.live
    TarjetaShalom(modifier = modifier.fillMaxWidth(), alTocar = alIrAlLive, relleno = PaddingValues(20.dp)) {
        if (live != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PulsoEnVivo(tamano = 10.dp)
                Spacer(Modifier.width(6.dp))
                Rotulo("En vivo", color = Paleta.RojoLive)
                Spacer(Modifier.weight(1f))
                Rotulo("Desde las ${Fechas.hora(live.inicio)}")
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = live.titulo,
                style = MaterialTheme.typography.titleLarge,
                color = Paleta.Marfil,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DatoLive("Prendas", live.prendas.toString(), Modifier.weight(1f))
                DatoLive("Clientes", live.clientes.toString(), Modifier.weight(1f))
                if (verNumeros) DatoLive("Total", Dinero.compacto(live.total), Modifier.weight(1.3f))
            }
            Spacer(Modifier.height(16.dp))
            BotonDorado(texto = "Ir al live", alTocar = alIrAlLive, icono = IconosShalom.Live, modifier = Modifier.fillMaxWidth())
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoEnCirculo(IconosShalom.Live, tamano = 46.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sin live en curso", style = MaterialTheme.typography.titleLarge, color = Paleta.Marfil)
                    Text(
                        "Cuando empieces la transmisión, el Modo Live aparta en segundos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Paleta.TextoSecundario,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            BotonContorno(texto = "Abrir el Modo Live", alTocar = alIrAlLive, icono = IconosShalom.Live, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun DatoLive(titulo: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(valor, style = Estilos.cifra, color = Paleta.Marfil, maxLines = 1)
        Rotulo(titulo)
    }
}

/** Ganancia del mes (ventas − costo de la ropa vendida − gastos), con el margen. Solo para quien ve ganancias. */
/** Para que no se olviden: cuántas cajas pasaron el plazo para pagar. Tocándolo se ven solo esas. */
@Composable
private fun AvisoCajasVencidas(cantidad: Int, diasLimite: Int, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    TarjetaShalom(modifier = modifier.fillMaxWidth(), alTocar = alTocar, relleno = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoEnCirculo(IconosShalom.Reloj, tamano = 42.dp, color = Paleta.Coral)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (cantidad == 1) "1 caja vencida" else "$cantidad cajas vencidas",
                    style = MaterialTheme.typography.titleMedium,
                    color = Paleta.Marfil,
                )
                Text(
                    text = "Tienen prendas apartadas hace $diasLimite días o más. Tocá para verlas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Paleta.TextoSecundario,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(imageVector = IconosShalom.Adelante, contentDescription = null, tint = Paleta.OroClaro, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun TarjetaGananciaMes(mes: ResumenPeriodo, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    val ganancia = mes.ganancia()
    val margen = if (mes.ventas > 0) (ganancia * 100 / mes.ventas).toInt() else null
    val color = if (ganancia >= 0) Paleta.Jade else Paleta.Coral
    TarjetaShalom(modifier = modifier.fillMaxWidth(), alTocar = alTocar, relleno = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Rotulo("Ganancia de ${LocalDateTime.now().format(formatoMes)}", color = Paleta.OroClaro, modifier = Modifier.weight(1f))
            if (margen != null) Pildora(texto = "Margen $margen %", color = color)
        }
        Spacer(Modifier.height(6.dp))
        CifraAnimada(valor = ganancia, formato = Dinero::entero, estilo = Estilos.cifraGrande, dorada = false, color = color)
        Text(
            text = "Vendido ${Dinero.entero(mes.ventas)} · ropa ${Dinero.entero(mes.costoVendido)} · gastos ${Dinero.entero(mes.gastos)}",
            style = MaterialTheme.typography.bodySmall,
            color = Paleta.TextoSecundario,
        )
        if (mes.prendasSinCosto > 0) {
            Text(
                text = if (mes.prendasSinCosto == 1) {
                    "1 prenda vendida no tiene costo cargado: la ganancia real es un poco menor."
                } else {
                    "${mes.prendasSinCosto} prendas vendidas no tienen costo cargado: la ganancia real es un poco menor."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Paleta.Ambar,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** Lo último que pasó en la tienda. Tocando un renglón se abre la ficha del cliente. */
@Composable
private fun TarjetaActividad(
    actividad: List<Actividad>,
    verMontos: Boolean,
    alAbrirCliente: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // El reloj avanza solo para que "hace 5 min" no quede viejo.
    val ahora by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }
    TarjetaShalom(modifier = modifier.fillMaxWidth(), relleno = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
        if (actividad.isEmpty()) {
            Row(modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconoEnCirculo(IconosShalom.Reloj, tamano = 38.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Todavía no hay movimientos. Acá vas a ver lo último que se apartó, cobró y entregó.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Paleta.TextoSecundario,
                )
            }
        } else {
            actividad.forEachIndexed { indice, item ->
                if (indice > 0) Separador()
                FilaActividad(item, verMontos, ahora, alTocar = { alAbrirCliente(item.clienteId) })
            }
        }
    }
}

@Composable
private fun FilaActividad(item: Actividad, verMontos: Boolean, ahora: Long, alTocar: () -> Unit) {
    val icono = when (item.tipo) {
        TipoActividad.APARTADO -> IconosShalom.Etiqueta
        TipoActividad.PAGO -> IconosShalom.Billetera
        TipoActividad.REINTEGRO -> IconosShalom.Monedas
        TipoActividad.ENTREGA -> IconosShalom.Paquete
    }
    val accion = when (item.tipo) {
        TipoActividad.APARTADO -> "Apartó ${item.detalle}"
        TipoActividad.PAGO -> if (item.detalle.isNotEmpty()) "Pagó con ${item.detalle}" else "Pagó"
        TipoActividad.REINTEGRO -> if (item.detalle.isNotEmpty()) "Reintegro en ${item.detalle}" else "Reintegro"
        TipoActividad.ENTREGA -> if (item.detalle.isNotEmpty()) "Entrega · ${item.detalle}" else "Entrega"
    }
    val colorMonto = when (item.tipo) {
        TipoActividad.PAGO -> Paleta.Jade
        TipoActividad.REINTEGRO -> Paleta.Coral
        else -> Paleta.Champagne
    }
    val monto = item.monto.takeIf { it > 0 && (verMontos || item.tipo != TipoActividad.APARTADO) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClickLabel = "Abrir la ficha de ${item.cliente}", onClick = alTocar)
            .padding(vertical = 11.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconoEnCirculo(icono, tamano = 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.cliente,
                    style = MaterialTheme.typography.titleSmall,
                    color = Paleta.Marfil,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                InsigniaCaja(numero = item.numeroCaja)
            }
            Text(
                text = accion,
                style = MaterialTheme.typography.bodySmall,
                color = Paleta.TextoSecundario,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            if (monto != null) {
                Text(Dinero.entero(monto), style = Estilos.cifraChica.copy(fontSize = 15.sp, lineHeight = 20.sp), color = colorMonto, maxLines = 1)
            }
            Text(
                text = Fechas.haceCuanto(item.fecha, ahora),
                style = Estilos.rotulo.copy(fontSize = 10.sp, letterSpacing = 0.6.sp),
                color = Paleta.TextoTenue,
                maxLines = 1,
            )
        }
    }
}
