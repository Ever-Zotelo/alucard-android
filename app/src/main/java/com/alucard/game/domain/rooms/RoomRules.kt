package com.alucard.game.domain.rooms

import java.security.SecureRandom

/** Reglas de las salas, independientes de la base de datos para poder probarlas. */
object RoomRules {

    /** Mínimo y máximo de jugadores. El mínimo de depuración se ajusta en GameConfig. */
    const val MIN_PLAYERS = 4
    const val MAX_PLAYERS = 10
    const val CODE_LENGTH = 6
    const val CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

    private val random = SecureRandom()

    fun newCode(): String = String(CharArray(CODE_LENGTH) { CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)] })

    fun normalizeCode(input: String): String = input.trim().uppercase().filter { it != '-' && !it.isWhitespace() }

    fun clampCapacity(requested: Int, minPlayers: Int): Int = requested.coerceIn(minPlayers, MAX_PLAYERS)

    fun canStart(status: RoomStatus, playerCount: Int, minPlayers: Int): Boolean =
        status == RoomStatus.WAITING && playerCount >= minPlayers

    /** Comprobaciones para entrar, en orden de prioridad. null = puede entrar. */
    fun joinError(
        status: RoomStatus,
        playerCount: Int,
        maxPlayers: Int,
        alreadyInThisRoom: Boolean,
        inAnotherRoom: Boolean,
    ): RoomError? = when {
        alreadyInThisRoom -> null
        status == RoomStatus.CLOSED -> RoomError.CLOSED
        status == RoomStatus.IN_GAME -> RoomError.ALREADY_STARTED
        inAnotherRoom -> RoomError.ALREADY_IN_ANOTHER_ROOM
        playerCount >= maxPlayers -> RoomError.FULL
        else -> null
    }

    /**
     * Nuevo anfitrión cuando se va el actual: el jugador que lleva más tiempo en la
     * sala. Recibe los ids en orden de llegada (sin el que se va). null = sala vacía.
     */
    fun nextHost(remainingByArrival: List<Long>): Long? = remainingByArrival.firstOrNull()
}
