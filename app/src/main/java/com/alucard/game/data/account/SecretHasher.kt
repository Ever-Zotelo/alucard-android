package com.alucard.game.data.account

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Resultado de cifrar una contraseña o un código: lo único que se guarda en la base de datos. */
class HashedSecret(
    val hash: ByteArray,
    val salt: ByteArray,
    val iterations: Int,
)

interface SecretHasher {
    fun hash(secret: String): HashedSecret

    fun verify(secret: String, stored: HashedSecret): Boolean
}

/**
 * PBKDF2 con HMAC-SHA256 y sal aleatoria por cuenta: la contraseña nunca se
 * guarda en texto plano ni se puede recuperar a partir de la base de datos.
 *
 * Cada hash guarda su número de iteraciones, así que se puede subir en el futuro
 * sin invalidar las cuentas existentes.
 */
class Pbkdf2SecretHasher(
    private val iterations: Int = DEFAULT_ITERATIONS,
) : SecretHasher {

    private val random = SecureRandom()

    override fun hash(secret: String): HashedSecret {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        return HashedSecret(derive(secret, salt, iterations), salt, iterations)
    }

    override fun verify(secret: String, stored: HashedSecret): Boolean {
        val candidate = derive(secret, stored.salt, stored.iterations)
        // Comparación en tiempo constante.
        return MessageDigest.isEqual(candidate, stored.hash)
    }

    private fun derive(secret: String, salt: ByteArray, rounds: Int): ByteArray {
        val chars = secret.toCharArray()
        val spec = PBEKeySpec(chars, salt, rounds, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    companion object {
        const val DEFAULT_ITERATIONS = 120_000
        private const val ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val SALT_BYTES = 16
        private const val KEY_BITS = 256
    }
}
