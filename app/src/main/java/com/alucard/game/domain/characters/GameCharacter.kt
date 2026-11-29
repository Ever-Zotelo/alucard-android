package com.alucard.game.domain.characters

/**
 * Estilo visual del personaje.
 *
 * Es solo la APARIENCIA: el rol real de la partida (cazador o vampiro impostor) lo
 * asigna el sistema de partida en secreto y no tiene relación con esto. Un jugador
 * con aspecto de vampiro puede ser cazador, y al revés.
 */
enum class CharacterType { VAMPIRE, HUNTER, HUMAN }

/** Cómo se consigue un personaje. Hoy todos son FREE; la estructura admite más tipos. */
sealed interface UnlockRule {
    data object Free : UnlockRule

    /** Ejemplo para el futuro: se desbloquea al ganar cierto número de partidas. */
    data class WinGames(val wins: Int) : UnlockRule
}

data class GameCharacter(
    /** Identificador estable que se guarda en la base de datos. No lo cambies. */
    val id: String,
    val type: CharacterType,
    val unlock: UnlockRule = UnlockRule.Free,
) {
    fun isUnlockedFor(gamesWon: Int): Boolean = when (unlock) {
        UnlockRule.Free -> true
        is UnlockRule.WinGames -> gamesWon >= unlock.wins
    }
}

/** Personajes disponibles. Para añadir uno: entrada aquí + textos + retrato (ver CharacterResources). */
object CharacterRoster {
    val all: List<GameCharacter> = listOf(
        GameCharacter("vampire_aristocrat", CharacterType.VAMPIRE),
        GameCharacter("vampire_gothic", CharacterType.VAMPIRE),
        GameCharacter("vampire_warrior", CharacterType.VAMPIRE),
        GameCharacter("hunter_coat", CharacterType.HUNTER),
        GameCharacter("hunter_tactical", CharacterType.HUNTER),
        GameCharacter("hunter_veteran", CharacterType.HUNTER),
        GameCharacter("human_explorer", CharacterType.HUMAN),
        GameCharacter("human_investigator", CharacterType.HUMAN),
    )

    fun find(id: String?): GameCharacter? = all.firstOrNull { it.id == id }

    fun isValidId(id: String): Boolean = find(id) != null
}
