package com.alucard.game.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alucard.game.AlucardApp
import com.alucard.game.domain.auth.AuthRepository
import com.alucard.game.domain.profile.PlayerProfile
import com.alucard.game.domain.profile.ProfileRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val profile: PlayerProfile? = null,
    val isSigningOut: Boolean = false,
)

sealed interface HomeEvent {
    data object NavigateToLogin : HomeEvent
}

class HomeViewModel(
    profileRepository: ProfileRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val signingOut = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> =
        combine(profileRepository.currentProfile, signingOut) { profile, isSigningOut ->
            HomeUiState(profile = profile, isSigningOut = isSigningOut)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            HomeUiState(profile = profileRepository.currentProfile.value),
        )

    private val _events = Channel<HomeEvent>(Channel.BUFFERED)
    val events: Flow<HomeEvent> = _events.receiveAsFlow()

    /** Se llama después de que el jugador confirma en el diálogo. */
    fun onSignOutConfirmed() {
        if (signingOut.value) return
        signingOut.value = true
        viewModelScope.launch {
            authRepository.signOut()
            _events.send(HomeEvent.NavigateToLogin)
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                HomeViewModel(app.container.profileRepository, app.container.authRepository)
            }
        }
    }
}
