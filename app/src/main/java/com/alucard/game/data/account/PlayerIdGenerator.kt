package com.alucard.game.data.account

import java.security.SecureRandom

/**
 * Player ID con el formato ALU-XXXXXX, que servirá para buscar y agregar amigos.
 * La unicidad la garantiza la base de datos (columna UNIQUE); aquí solo se genera.
 */
class PlayerIdGenerator {

    private val random = SecureRandom()

    fun next(): String = PREFIX + String(CharArray(LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] })

    companion object {
        const val PREFIX = "ALU-"
        const val LENGTH = 6
        /** Sin caracteres que se confunden al leerlos o dictarlos (0/O, 1/I/L). */
        const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

        val PATTERN = Regex("^ALU-[$ALPHABET]{$LENGTH}$")
    }
}
