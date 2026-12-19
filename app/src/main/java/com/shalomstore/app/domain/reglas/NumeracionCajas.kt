package com.shalomstore.app.domain.reglas

/** Bloque de números de caja reservado por este celular. */
data class BloqueNumeros(val id: String, val desde: Int, val hasta: Int, val siguiente: Int)

/**
 * De dónde salen los bloques. Hoy es la base del celular; con la sincronización (etapa 8)
 * el bloque se reserva en la nube con una transacción, y el resto del código no cambia.
 */
interface FuenteNumeracion {
    suspend fun bloqueActivo(): BloqueNumeros?
    suspend fun reservarBloque(): BloqueNumeros
    suspend fun actualizarSiguiente(bloqueId: String, siguiente: Int)
    suspend fun numeroUsado(numero: Int): Boolean
}

/** Entrega el próximo número de caja libre. Funciona sin internet. */
class AsignadorNumeros(private val fuente: FuenteNumeracion) {

    suspend fun siguiente(): Int {
        repeat(MAXIMO_DE_BLOQUES) {
            val bloque = fuente.bloqueActivo() ?: fuente.reservarBloque()
            var numero = bloque.siguiente
            while (numero <= bloque.hasta && fuente.numeroUsado(numero)) numero++
            if (numero <= bloque.hasta) {
                fuente.actualizarSiguiente(bloque.id, numero + 1)
                return numero
            }
            // Bloque agotado: se marca y se pide otro.
            fuente.actualizarSiguiente(bloque.id, bloque.hasta + 1)
        }
        error("No se pudo asignar un número de caja.")
    }

    private companion object {
        const val MAXIMO_DE_BLOQUES = 1_000
    }
}

object NumeracionCajas {

    /** Rango del próximo bloque cuando se reserva en el mismo celular (sin nube). */
    fun proximoBloqueLocal(
        inicioAutomatico: Int,
        maxNumeroUsado: Int?,
        maxHastaBloques: Int?,
        tamano: Int,
    ): IntRange {
        val desde = maxOf(inicioAutomatico, (maxNumeroUsado ?: 0) + 1, (maxHastaBloques ?: 0) + 1)
        return desde until desde + tamano.coerceAtLeast(1)
    }

    /**
     * Número elegido a mano, para clientes que ya tenían caja antes de la app.
     * Solo se permiten números por debajo del inicio de la numeración automática.
     */
    fun validarNumeroManual(numero: Int, inicioAutomatico: Int, yaExiste: Boolean): String? = when {
        numero < 1 -> "El número de caja tiene que ser mayor a 0."
        inicioAutomatico <= 1 ->
            "Para cargar clientes con su número anterior, primero indicá en Ajustes desde qué número sigue la numeración automática."
        numero >= inicioAutomatico ->
            "Los números a mano van del 1 al ${inicioAutomatico - 1}. Desde el $inicioAutomatico se asignan solos."
        yaExiste -> "La caja $numero ya es de otro cliente."
        else -> null
    }
}
