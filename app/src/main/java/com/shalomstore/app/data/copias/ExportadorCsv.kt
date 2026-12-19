package com.shalomstore.app.data.copias

import android.content.Context
import android.net.Uri
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.TipoPago
import com.shalomstore.app.core.util.Csv
import com.shalomstore.app.core.util.Dinero
import com.shalomstore.app.core.util.Fechas
import com.shalomstore.app.data.local.dao.ExportacionDao
import com.shalomstore.app.data.servicios.Guardia
import com.shalomstore.app.domain.ErrorDeNegocio
import com.shalomstore.app.domain.modelo.Planilla
import com.shalomstore.app.domain.repositorio.ExportacionRepositorio
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Exporta planillas CSV para abrir en Excel o Google Sheets (montos con coma decimal). */
@Singleton
class ExportadorCsv @Inject constructor(
    @ApplicationContext private val contexto: Context,
    private val dao: ExportacionDao,
    private val guardia: Guardia,
) : ExportacionRepositorio {

    override suspend fun exportar(planilla: Planilla, uriDestino: String) {
        guardia.exigir(Permiso.VER_REPORTES)
        withContext(Dispatchers.IO) {
            val contenido = armar(planilla)
            val salida = contexto.contentResolver.openOutputStream(Uri.parse(uriDestino))
                ?: throw ErrorDeNegocio("No se pudo abrir el lugar elegido.")
            salida.use { it.write(contenido.toByteArray(Charsets.UTF_8)) }
        }
    }

    private fun pesos(centavos: Long): String = Dinero.paraEditar(centavos)

    private suspend fun armar(planilla: Planilla): String = when (planilla) {
        Planilla.CLIENTES -> Csv.armar(
            listOf("Caja", "Nombre", "Apodo", "TikTok", "Teléfono", "Dirección", "Localidad", "Estado", "Saldo"),
            dao.clientes().map {
                listOf(
                    it.numeroCaja.toString(), it.nombre, it.apodo, it.usuarioTiktok?.let { u -> "@$u" }, it.telefono,
                    it.direccion, it.localidad, it.estado.name, pesos(it.saldo),
                )
            },
        )
        Planilla.VENTAS -> Csv.armar(
            listOf("Fecha", "Caja", "Cliente", "Prenda", "Cantidad", "Precio unitario", "Descuento", "Total", "Estado", "Live"),
            dao.ventas().map {
                listOf(
                    Fechas.fechaHora(it.fechaApartado), it.numeroCaja.toString(), it.cliente, it.descripcion,
                    it.cantidad.toString(), pesos(it.precioUnitario), pesos(it.descuento),
                    pesos(it.cantidad * it.precioUnitario - it.descuento), it.estado.etiqueta, it.live,
                )
            },
        )
        Planilla.STOCK -> Csv.armar(
            listOf("Código", "Prenda", "Categoría", "Talle", "Color", "Stock", "Precio"),
            dao.stock().map {
                listOf(it.codigo, it.nombre, it.categoria, it.talle, it.color, it.stock.toString(), pesos(it.precio))
            },
        )
        Planilla.PAGOS -> Csv.armar(
            listOf("Fecha", "Caja", "Cliente", "Tipo", "Medio", "Monto", "Referencia", "Anulado"),
            dao.pagos().map {
                listOf(
                    Fechas.fechaHora(it.fecha), it.numeroCaja.toString(), it.cliente, it.tipo.etiqueta, it.metodo.etiqueta,
                    (if (it.tipo == TipoPago.REINTEGRO) "-" else "") + pesos(it.monto), it.referencia,
                    if (it.anulado) "Sí" else "No",
                )
            },
        )
        Planilla.GASTOS -> Csv.armar(
            listOf("Fecha", "Categoría", "Descripción", "Medio", "Monto"),
            dao.gastos().map {
                listOf(Fechas.fecha(it.fecha), it.categoria.etiqueta, it.descripcion, it.metodo.etiqueta, pesos(it.monto))
            },
        )
    }
}
