package com.alucard.game.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alucard.game.AlucardApp
import com.alucard.game.domain.profile.PlayerProfile
import com.alucard.game.domain.profile.ProfileRepository
import kotlinx.coroutines.flow.StateFlow

/**
 * Perfil del jugador actual, leído de la base de datos local.
 * Solo lectura: las estadísticas las modificará el sistema de partidas (Fase 6).
 */
class ProfileViewModel(profileRepository: ProfileRepository) : ViewModel() {

    val profile: StateFlow<PlayerProfile?> = profileRepository.currentProfile

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                ProfileViewModel(app.container.profileRepository)
            }
        }
    }
}
