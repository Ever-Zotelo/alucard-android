package com.alucard.game.auth.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alucard.game.AlucardApp
import com.alucard.game.domain.auth.AuthRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** A dónde ir después de la pantalla de carga. */
enum class SplashDestination { LOGIN, HOME }

/**
 * Comprueba si hay sesión mientras se muestra la pantalla de carga.
 * Al vivir en un ViewModel, la comprobación no se repite si la Activity se recrea.
 */
class SplashViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _destination = MutableStateFlow<SplashDestination?>(null)
    val destination: StateFlow<SplashDestination?> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            val hasSession = async { authRepository.hasActiveSession() }
            delay(MIN_SPLASH_MS)
            _destination.value = if (hasSession.await()) SplashDestination.HOME else SplashDestination.LOGIN
        }
    }

    companion object {
        /** Tiempo mínimo para que el título y las brasas se lleguen a ver. */
        private const val MIN_SPLASH_MS = 1_600L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                SplashViewModel(app.container.authRepository)
            }
        }
    }
}
