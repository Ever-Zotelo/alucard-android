package com.alucard.game.domain.friends

import kotlinx.coroutines.flow.Flow

/** Datos públicos de otro jugador (nunca incluye el correo). */
data class PlayerSummary(
    val playerId: String,
    val displayName: String,
    val characterId: String?,
    /** Última vez que inició sesión o la cerró; null si nunca ha entrado. */
    val lastSeenAtMillis: Long?,
)

data class FriendRequest(
    val id: Long,
    val player: PlayerSummary,
    val createdAtMillis: Long,
)

data class FriendsOverview(
    val friends: List<PlayerSummary> = emptyList(),
    val incoming: List<FriendRequest> = emptyList(),
    val outgoing: List<FriendRequest> = emptyList(),
)

enum class FriendError {
    INVALID_ID,
    NOT_FOUND,
    SELF,
    ALREADY_FRIENDS,
    ALREADY_SENT,
    NOT_SIGNED_IN,
}

sealed interface FriendResult {
    data object RequestSent : FriendResult

    /** El otro jugador ya te había enviado una solicitud: se acepta directamente. */
    data object BecameFriends : FriendResult
    data object Done : FriendResult
    data class Failure(val error: FriendError) : FriendResult
}

interface FriendsRepository {
    /** Amigos y solicitudes del jugador actual; se actualiza cuando cambian. */
    fun observeOverview(): Flow<FriendsOverview>

    suspend fun sendRequest(playerId: String): FriendResult

    suspend fun accept(requestId: Long): FriendResult

    /** Rechaza una solicitud recibida o cancela una enviada. */
    suspend fun decline(requestId: Long): FriendResult

    suspend fun remove(playerId: String): FriendResult
}
