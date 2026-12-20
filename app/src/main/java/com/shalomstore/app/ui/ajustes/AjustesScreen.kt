package com.shalomstore.app.ui.ajustes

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shalomstore.app.domain.modelo.ConfigTienda
import com.shalomstore.app.domain.repositorio.TiendaRepositorio
import com.shalomstore.app.ui.componentes.BotonDorado
import com.shalomstore.app.ui.componentes.CampoTexto
import com.shalomstore.app.ui.componentes.EfectoMensajes
import com.shalomstore.app.ui.componentes.IconoEnCirculo
import com.shalomstore.app.ui.componentes.PantallaInterna
import com.shalomstore.app.ui.componentes.TarjetaShalom
import com.shalomstore.app.ui.componentes.TituloSeccion
import com.shalomstore.app.ui.componentes.ViewModelBase
import com.shalomstore.app.ui.tema.IconosShalom
import com.shalomstore.app.ui.tema.Paleta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AjustesEstado(
    val nombre: String = "",
    val diasLimite: String = "",
    val inicioNumeracion: String = "",
    val tamanoBloque: String = "",
)

@HiltViewModel
class AjustesViewModel @Inject constructor(
    private val tienda: TiendaRepositorio,
) : ViewModelBase() {

    private val _estado = MutableStateFlow(AjustesEstado())
    val estado: StateFlow<AjustesEstado> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val config = tienda.config()
            _estado.value = AjustesEstado(
                nombre = config.nombre,
                diasLimite = config.diasLimiteApartado.toString(),
                inicioNumeracion = config.inicioNumeracionAutomatica.toString(),
                tamanoBloque = config.tamanoBloqueNumeracion.toString(),
            )
        }
    }

    fun cambiar(transformar: (AjustesEstado) -> AjustesEstado) {
        _estado.update(transformar)
    }

    fun guardar() {
        val actual = _estado.value
        val dias = actual.diasLimite.toIntOrNull()
        val inicio = actual.inicioNumeracion.toIntOrNull()
        val bloque = actual.tamanoBloque.toIntOrNull()
        if (dias == null || inicio == null || bloque == null) {
            avisar("Revisá los números: no pueden quedar vacíos.")
            return
        }
        ejecutar {
            tienda.guardarConfig(
                ConfigTienda(
                    nombre = actual.nombre,
                    diasLimiteApartado = dias,
                    inicioNumeracionAutomatica = inicio,
                    tamanoBloqueNumeracion = bloque,
                ),
            )
            avisar("Ajustes guardados")
        }
    }
}

@Composable
fun AjustesScreen(
    alVolver: () -> Unit,
    viewModel: AjustesViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    EfectoMensajes(viewModel.mensajes, snackbar)

    PantallaInterna(titulo = "Ajustes", alVolver = alVolver, snackbar = snackbar) { relleno ->
        Column(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TituloSeccion("Tienda")
            CampoTexto(
                valor = estado.nombre,
                alCambiar = { texto -> viewModel.cambiar { it.copy(nombre = texto) } },
                etiqueta = "Nombre de la tienda",
            )
            CampoTexto(
                valor = estado.diasLimite,
                alCambiar = { texto -> viewModel.cambiar { it.copy(diasLimite = texto.filter(Char::isDigit).take(2)) } },
                etiqueta = "Días para pagar lo apartado",
                teclado = KeyboardType.Number,
                ayuda = "Pasado este plazo, la caja aparece como vencida en Cobranzas.",
            )

            TituloSeccion("Números de caja")
            TarjetaShalom(modifier = Modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    IconoEnCirculo(IconosShalom.Caja, tamano = 38.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Si ya tenías clientes con número de caja (cuaderno o Excel), poné acá desde qué número " +
                            "sigue la numeración automática. Por ejemplo, si los anteriores llegan hasta el 350, poné 351: " +
                            "así podés cargar a cada uno con su número de siempre y los nuevos siguen desde el 351.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Paleta.TextoSecundario,
                    )
                }
            }
            CampoTexto(
                valor = estado.inicioNumeracion,
                alCambiar = { texto -> viewModel.cambiar { it.copy(inicioNumeracion = texto.filter(Char::isDigit).take(7)) } },
                etiqueta = "La numeración automática empieza en",
                teclado = KeyboardType.Number,
            )
            CampoTexto(
                valor = estado.tamanoBloque,
                alCambiar = { texto -> viewModel.cambiar { it.copy(tamanoBloque = texto.filter(Char::isDigit).take(3)) } },
                etiqueta = "Números reservados por celular",
                teclado = KeyboardType.Number,
                ayuda = "Para dar de alta clientes sin internet cuando haya varios celulares.",
            )
            Spacer(Modifier.height(4.dp))
            BotonDorado(texto = "Guardar ajustes", alTocar = viewModel::guardar, icono = IconosShalom.Check, modifier = Modifier.fillMaxWidth())
        }
    }
}
