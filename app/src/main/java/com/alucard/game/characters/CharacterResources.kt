package com.alucard.game.characters

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.alucard.game.R
import com.alucard.game.domain.characters.CharacterType
import com.alucard.game.domain.characters.GameCharacter

/** Textos e ilustración de cada personaje del catálogo (CharacterRoster). */
data class CharacterVisuals(
    @StringRes val name: Int,
    @StringRes val description: Int,
    @DrawableRes val portrait: Int,
)

object CharacterResources {

    private val visuals: Map<String, CharacterVisuals> = mapOf(
        "vampire_aristocrat" to CharacterVisuals(
            R.string.character_vampire_aristocrat_name,
            R.string.character_vampire_aristocrat_desc,
            R.drawable.portrait_vampire_aristocrat,
        ),
        "vampire_gothic" to CharacterVisuals(
            R.string.character_vampire_gothic_name,
            R.string.character_vampire_gothic_desc,
            R.drawable.portrait_vampire_gothic,
        ),
        "vampire_warrior" to CharacterVisuals(
            R.string.character_vampire_warrior_name,
            R.string.character_vampire_warrior_desc,
            R.drawable.portrait_vampire_warrior,
        ),
        "hunter_coat" to CharacterVisuals(
            R.string.character_hunter_coat_name,
            R.string.character_hunter_coat_desc,
            R.drawable.portrait_hunter_coat,
        ),
        "hunter_tactical" to CharacterVisuals(
            R.string.character_hunter_tactical_name,
            R.string.character_hunter_tactical_desc,
            R.drawable.portrait_hunter_tactical,
        ),
        "hunter_veteran" to CharacterVisuals(
            R.string.character_hunter_veteran_name,
            R.string.character_hunter_veteran_desc,
            R.drawable.portrait_hunter_veteran,
        ),
        "human_explorer" to CharacterVisuals(
            R.string.character_human_explorer_name,
            R.string.character_human_explorer_desc,
            R.drawable.portrait_human_explorer,
        ),
        "human_investigator" to CharacterVisuals(
            R.string.character_human_investigator_name,
            R.string.character_human_investigator_desc,
            R.drawable.portrait_human_investigator,
        ),
    )

    fun of(character: GameCharacter): CharacterVisuals = visuals.getValue(character.id)

    /** Retrato del personaje, o el avatar encapuchado si aún no ha elegido. */
    @DrawableRes
    fun portraitOrPlaceholder(characterId: String?): Int =
        characterId?.let(visuals::get)?.portrait ?: R.drawable.ic_avatar_placeholder

    @StringRes
    fun nameOf(characterId: String?): Int? = characterId?.let(visuals::get)?.name

    @StringRes
    fun typeLabel(type: CharacterType): Int = when (type) {
        CharacterType.VAMPIRE -> R.string.character_type_vampire
        CharacterType.HUNTER -> R.string.character_type_hunter
        CharacterType.HUMAN -> R.string.character_type_human
    }
}
