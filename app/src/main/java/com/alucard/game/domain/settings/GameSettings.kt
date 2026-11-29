package com.alucard.game.domain.settings

import kotlinx.coroutines.flow.StateFlow

/** Mano dominante: decide en qué lado van el joystick y las acciones (Fase 5). */
enum class Handedness {
    /** Movimiento a la izquierda, acciones a la derecha. */
    RIGHT,

    /** Movimiento a la derecha, acciones a la izquierda. */
    LEFT,
}

/** Ajustes locales del juego. El idioma se guarda aparte, con el sistema de Android. */
data class GameSettings(
    /** Volumen general, de 0 a 100. */
    val masterVolume: Int = 80,
    val musicEnabled: Boolean = true,
    /** Volumen de los efectos de sonido, de 0 a 100, sobre el general. */
    val effectsVolume: Int = 100,
    val vibrationEnabled: Boolean = true,
    val handedness: Handedness = Handedness.RIGHT,
) {
    /** Volumen final de la música (0 a 1). */
    val musicLevel: Float get() = if (musicEnabled) masterVolume / 100f else 0f

    /** Volumen final de los efectos (0 a 1). */
    val effectsLevel: Float get() = masterVolume / 100f * (effectsVolume / 100f)

    companion object {
        val DEFAULT = GameSettings()
    }
}

interface SettingsRepository {
    val settings: StateFlow<GameSettings>

    fun update(transform: (GameSettings) -> GameSettings)

    fun resetToDefaults()
}
