package com.alucard.game.domain.auth

import java.security.SecureRandom

/**
 * Código de recuperación de la cuenta, con el formato XXXX-XXXX-XXXX.
 *
 * Sustituye al correo de recuperación, que no se puede enviar sin servidor.
 * Usa un alfabeto sin caracteres que se confunden (0/O, 1/I/L).
 */
object RecoveryCode {

    const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    const val LENGTH = 12
    private const val GROUP = 4

    private val random = SecureRandom()

    fun generate(): String = format(String(CharArray(LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] }))

    /** Quita espacios y guiones y pasa a mayúsculas, para comparar lo que escribe el jugador. */
    fun normalize(input: String): String =
        input.uppercase().filter { it != '-' && !it.isWhitespace() }

    fun format(normalized: String): String = normalized.chunked(GROUP).joinToString("-")

    fun isWellFormed(input: String): Boolean {
        val code = normalize(input)
        return code.length == LENGTH && code.all { it in ALPHABET }
    }
}
