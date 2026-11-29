package com.alucard.game.domain.profile

import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/** Datos públicos del perfil del jugador con la sesión iniciada. */
data class PlayerProfile(
    val playerId: String,
    val displayName: String,
    /** null hasta que se elija personaje. */
    val characterId: String?,
    val gamesPlayed: Int,
    val gamesWon: Int,
    val createdAtMillis: Long,
) {
    /** Porcentaje de victorias redondeado; null si aún no ha jugado ninguna partida. */
    val winRatePercent: Int?
        get() = if (gamesPlayed <= 0) null else (gamesWon * 100.0 / gamesPlayed).roundToInt()
}

/** Perfil del jugador actual; se actualiza al iniciar o cerrar sesión y al elegir personaje. */
interface ProfileRepository {
    val currentProfile: StateFlow<PlayerProfile?>

    /** Guarda el personaje elegido. false si el id no existe o no está desbloqueado. */
    suspend fun selectCharacter(characterId: String): Boolean
}
