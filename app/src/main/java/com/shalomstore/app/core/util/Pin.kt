package com.shalomstore.app.core.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PIN de los perfiles y código de recuperación del dueño/a.
 * Nunca se guarda el PIN: se guarda el resultado de PBKDF2 (con sal al azar), que no se puede revertir.
 */
object Pin {

    const val LARGO_MINIMO = 4
    const val LARGO_MAXIMO = 6
    private const val ITERACIONES = 20_000
    private const val BITS_CLAVE = 256
    private const val ALGORITMO = "PBKDF2WithHmacSHA256"
    private const val PREFIJO = "pbkdf2"

    /** Letras y números sin los que se confunden (0/O, 1/I/L). */
    private const val ALFABETO_CODIGO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

    fun esValido(pin: String): Boolean = pin.length in LARGO_MINIMO..LARGO_MAXIMO && pin.all { it in '0'..'9' }

    /** Devuelve el texto a guardar: "pbkdf2$iteraciones$sal$resultado". */
    fun calcular(secreto: String, sal: ByteArray = nuevaSal(), iteraciones: Int = ITERACIONES): String {
        val codificador = Base64.getEncoder()
        return listOf(PREFIJO, iteraciones.toString(), codificador.encodeToString(sal), codificador.encodeToString(derivar(secreto, sal, iteraciones)))
            .joinToString("\$")
    }

    fun verificar(secreto: String, guardado: String): Boolean {
        val partes = guardado.split('$')
        if (partes.size != 4 || partes[0] != PREFIJO) return false
        val iteraciones = partes[1].toIntOrNull()?.takeIf { it > 0 } ?: return false
        val decodificador = Base64.getDecoder()
        val sal = runCatching { decodificador.decode(partes[2]) }.getOrNull() ?: return false
        val esperado = runCatching { decodificador.decode(partes[3]) }.getOrNull() ?: return false
        return MessageDigest.isEqual(esperado, derivar(secreto, sal, iteraciones))
    }

    /** Código para recuperar el acceso del dueño/a, por ejemplo "K7MQ-3XPA". */
    fun codigoRecuperacion(azar: SecureRandom = SecureRandom()): String {
        val letras = (1..8).map { ALFABETO_CODIGO[azar.nextInt(ALFABETO_CODIGO.length)] }.joinToString("")
        return letras.substring(0, 4) + "-" + letras.substring(4)
    }

    /** Para comparar códigos sin importar mayúsculas, espacios o guiones. */
    fun normalizarCodigo(texto: String): String = texto.uppercase().filter { it.isLetterOrDigit() }

    private fun nuevaSal(): ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }

    private fun derivar(secreto: String, sal: ByteArray, iteraciones: Int): ByteArray {
        val especificacion = PBEKeySpec(secreto.toCharArray(), sal, iteraciones, BITS_CLAVE)
        return try {
            SecretKeyFactory.getInstance(ALGORITMO).generateSecret(especificacion).encoded
        } finally {
            especificacion.clearPassword()
        }
    }
}
