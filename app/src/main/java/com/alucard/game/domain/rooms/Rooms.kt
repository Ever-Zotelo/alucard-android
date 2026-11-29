package com.alucard.game.domain.rooms

import kotlinx.coroutines.flow.Flow

enum class RoomStatus { WAITING, IN_GAME, CLOSED }

enum class RoomVisibility { PUBLIC, PRIVATE }

data class RoomPlayer(
    val playerId: String,
    val displayName: String,
    val characterId: String?,
    val isHost: Boolean,
    val isYou: Boolean,
)

data class Room(
    val id: Long,
    /** Código para unirse, por ejemplo "K7QM3X". */
    val code: String,
    val status: RoomStatus,
    val visibility: RoomVisibility,
    val minPlayers: Int,
    val maxPlayers: Int,
    /** Ordenados por llegada; el anfitrión siempre está incluido. */
    val players: List<RoomPlayer>,
    val createdAtMillis: Long,
) {
    val host: RoomPlayer? get() = players.firstOrNull { it.isHost }
    val youAreHost: Boolean get() = players.any { it.isHost && it.isYou }
    val canStart: Boolean get() = RoomRules.canStart(status, players.size, minPlayers)
}

/** Sala que aparece al buscar partida. */
data class RoomListing(
    val id: Long,
    val code: String,
    val hostName: String,
    val playerCount: Int,
    val maxPlayers: Int,
)

data class RoomInvite(
    val id: Long,
    val roomId: Long,
    val roomCode: String,
    val fromName: String,
    val playerCount: Int,
    val maxPlayers: Int,
)

enum class RoomError {
    NOT_SIGNED_IN,
    NOT_FOUND,
    CLOSED,
    ALREADY_STARTED,
    FULL,
    ALREADY_IN_ANOTHER_ROOM,
    NOT_HOST,
    NOT_ENOUGH_PLAYERS,
    NOT_A_FRIEND,
    ALREADY_INVITED,
    ALREADY_IN_ROOM,
}

sealed interface RoomResult<out T> {
    data class Success<T>(val value: T) : RoomResult<T>
    data class Failure(val error: RoomError) : RoomResult<Nothing>
}

interface RoomRepository {
    /** Sala en la que está el jugador actual, o null. */
    suspend fun currentRoomId(): Long?

    fun observeRoom(roomId: Long): Flow<Room?>

    /** Salas públicas en espera con hueco libre. */
    suspend fun findOpenRooms(): List<RoomListing>

    fun observeInvites(): Flow<List<RoomInvite>>

    suspend fun createRoom(maxPlayers: Int, visibility: RoomVisibility): RoomResult<Long>

    suspend fun joinById(roomId: Long): RoomResult<Long>

    suspend fun joinByCode(code: String): RoomResult<Long>

    suspend fun leave(roomId: Long)

    suspend fun invite(roomId: Long, friendPlayerId: String): RoomResult<Unit>

    suspend fun declineInvite(inviteId: Long)

    /** Comprueba que se puede empezar. La partida en sí llega en la Fase 5. */
    suspend fun checkCanStart(roomId: Long): RoomResult<Unit>
}
