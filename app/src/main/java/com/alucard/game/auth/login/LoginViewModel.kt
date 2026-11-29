package com.alucard.game.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alucard.game.AlucardApp
import com.alucard.game.domain.auth.AuthError
import com.alucard.game.domain.auth.AuthRepository
import com.alucard.game.domain.auth.AuthResult
import com.alucard.game.domain.auth.CredentialValidator
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val validator: CredentialValidator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events: Flow<LoginEvent> = _events.receiveAsFlow()

    private var email = ""
    private var password = ""

    fun onEmailChanged(value: String) {
        email = value
        // El error desaparece en cuanto el jugador corrige el campo.
        _uiState.update { it.copy(emailError = null, formError = null) }
    }

    fun onPasswordChanged(value: String) {
        password = value
        _uiState.update { it.copy(passwordError = null, formError = null) }
    }

    fun onSignInClicked() {
        if (_uiState.value.isLoading) return

        val emailError = validator.validateEmail(email)
        val passwordError = validator.validatePasswordForLogin(password)
        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(emailError = emailError, passwordError = passwordError, formError = null)
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, formError = null) }
        viewModelScope.launch {
            when (val result = authRepository.signIn(email.trim(), password)) {
                AuthResult.Success -> {
                    if (authRepository.hasAcceptedCurrentTerms()) {
                        _uiState.update { it.copy(isLoading = false) }
                        _events.send(LoginEvent.NavigateToHome)
                    } else {
                        // Se mantiene la carga hasta que el jugador responda al pop-up.
                        _events.send(LoginEvent.ShowTerms)
                    }
                }
                is AuthResult.Failure ->
                    _uiState.update { it.copy(isLoading = false, formError = result.error) }
            }
        }
    }

    fun onTermsAnswered(accepted: Boolean) {
        viewModelScope.launch {
            if (accepted) {
                authRepository.acceptCurrentTerms()
                _uiState.update { it.copy(isLoading = false) }
                _events.send(LoginEvent.NavigateToHome)
            } else {
                authRepository.signOut()
                _uiState.update { it.copy(isLoading = false, formError = AuthError.TERMS_NOT_ACCEPTED) }
            }
        }
    }

    /** Aviso que deja otra pantalla al volver (por ejemplo, el registro). */
    fun showNotice(error: AuthError) {
        _uiState.update { it.copy(formError = error) }
    }

    fun onCreateAccountClicked() {
        if (_uiState.value.isLoading) return
        _events.trySend(LoginEvent.NavigateToRegister)
    }

    fun onForgotPasswordClicked() {
        if (_uiState.value.isLoading) return
        _events.trySend(LoginEvent.NavigateToPasswordReset)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                LoginViewModel(app.container.authRepository, app.container.credentialValidator)
            }
        }
    }
}
