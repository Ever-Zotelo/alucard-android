package com.alucard.game.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alucard.game.AlucardApp
import com.alucard.game.domain.settings.GameSettings
import com.alucard.game.domain.settings.Handedness
import com.alucard.game.domain.settings.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

/**
 * Opciones del juego. Cada cambio se guarda y se aplica al momento: el
 * AudioController y el HapticController leen los mismos ajustes.
 */
class SettingsViewModel(
    private val repository: SettingsRepository,
) : ViewModel() {

    val settings: StateFlow<GameSettings> = repository.settings

    fun onMasterVolumeChanged(value: Int) = repository.update { it.copy(masterVolume = value) }

    fun onMusicToggled(enabled: Boolean) = repository.update { it.copy(musicEnabled = enabled) }

    fun onEffectsVolumeChanged(value: Int) = repository.update { it.copy(effectsVolume = value) }

    fun onVibrationToggled(enabled: Boolean) = repository.update { it.copy(vibrationEnabled = enabled) }

    fun onHandednessChanged(handedness: Handedness) = repository.update { it.copy(handedness = handedness) }

    fun onRestoreConfirmed() = repository.resetToDefaults()

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                SettingsViewModel(app.container.settingsRepository)
            }
        }
    }
}
