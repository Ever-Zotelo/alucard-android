package com.alucard.game.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.alucard.game.domain.settings.GameSettings
import com.alucard.game.domain.settings.Handedness
import com.alucard.game.domain.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Ajustes guardados en el dispositivo (SharedPreferences), que se conservan entre sesiones.
 * Son preferencias del dispositivo, no de la cuenta: no van en la base de datos.
 * El idioma lo guarda Android (ver AppLanguage).
 */
class LocalSettingsRepository(context: Context) : SettingsRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    override val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    override fun update(transform: (GameSettings) -> GameSettings) {
        _settings.update { current ->
            transform(current).sanitized().also(::write)
        }
    }

    override fun resetToDefaults() {
        prefs.edit { clear() }
        _settings.value = GameSettings.DEFAULT
    }

    private fun read(): GameSettings {
        val defaults = GameSettings.DEFAULT
        return GameSettings(
            masterVolume = prefs.getInt(KEY_MASTER_VOLUME, defaults.masterVolume),
            musicEnabled = prefs.getBoolean(KEY_MUSIC_ENABLED, defaults.musicEnabled),
            effectsVolume = prefs.getInt(KEY_EFFECTS_VOLUME, defaults.effectsVolume),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION_ENABLED, defaults.vibrationEnabled),
            handedness = prefs.getString(KEY_HANDEDNESS, null)
                ?.let { stored -> Handedness.entries.firstOrNull { it.name == stored } }
                ?: defaults.handedness,
        ).sanitized()
    }

    private fun write(settings: GameSettings) {
        prefs.edit {
            putInt(KEY_MASTER_VOLUME, settings.masterVolume)
            putBoolean(KEY_MUSIC_ENABLED, settings.musicEnabled)
            putInt(KEY_EFFECTS_VOLUME, settings.effectsVolume)
            putBoolean(KEY_VIBRATION_ENABLED, settings.vibrationEnabled)
            putString(KEY_HANDEDNESS, settings.handedness.name)
        }
    }

    private fun GameSettings.sanitized() = copy(
        masterVolume = masterVolume.coerceIn(0, 100),
        effectsVolume = effectsVolume.coerceIn(0, 100),
    )

    private companion object {
        const val FILE_NAME = "alucard_settings"
        const val KEY_MASTER_VOLUME = "master_volume"
        const val KEY_MUSIC_ENABLED = "music_enabled"
        const val KEY_EFFECTS_VOLUME = "effects_volume"
        const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        const val KEY_HANDEDNESS = "handedness"
    }
}
