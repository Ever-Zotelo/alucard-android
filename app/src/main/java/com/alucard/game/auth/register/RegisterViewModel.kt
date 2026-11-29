package com.alucard.game.auth.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alucard.game.AlucardApp
import com.alucard.game.domain.auth.AuthError
import com.alucard.game.domain.auth.AuthRepository
import com.alucard.game.domain.auth.CredentialValidator
import com.alucard.game.domain.auth.SignUpResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Registro: crear cuenta → mostrar el código de recuperación → aceptar las
 * condiciones → menú principal. Si se rechazan, la cuenta queda creada pero sin
 * sesión, y se vuelve al inicio de sesión.
 */
class RegisterViewModel(
    private val authRepository: AuthRepository,
    private val validator: CredentialValidator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private val _events = Channel<RegisterEvent>(Channel.BUFFERED)
    val events: Flow<RegisterEvent> = _events.receiveAsFlow()

    private var playerName = ""
    private var email = ""
    private var password = ""
    private var confirmation = ""

    fun onPlayerNameChanged(value: String) {
        playerName = value
        _uiState.update { it.copy(playerNameError = null, formError = null) }
    }

    fun onEmailChanged(value: String) {
        email = value
        _uiState.update { it.copy(emailError = null, formError = null) }
    }

    fun onPasswordChanged(value: String) {
        password = value
        // Cambiar la contraseña también invalida el error de la repetición.
        _uiState.update { it.copy(passwordError = null, confirmationError = null, formError = null) }
    }

    fun onConfirmationChanged(value: String) {
        confirmation = value
        _uiState.update { it.copy(confirmationError = null, formError = null) }
    }

    fun onCreateAccountClicked() {
        if (_uiState.value.isLoading) return

        val nameError = validator.validatePlayerName(playerName)
        val emailError = validator.validateEmail(email)
        val passwordError = validator.validateNewPassword(password)
        val confirmationError =
            if (passwordError == null) validator.validatePasswordConfirmation(password, confirmation) else null

        if (nameError != null || emailError != null || passwordError != null || confirmationError != null) {
            _uiState.update {
                it.copy(
                    playerNameError = nameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmationError = confirmationError,
                    formError = null,
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, formError = null) }
        viewModelScope.launch {
            when (val result = authRepository.signUp(email.trim(), password, playerName.trim())) {
                // Se mantiene la carga mientras se muestran los pop-ups.
                is SignUpResult.Success -> _events.send(RegisterEvent.ShowRecoveryCode(result.recoveryCode))
                is SignUpResult.Failure ->
                    _uiState.update { it.copy(isLoading = false, formError = result.error) }
            }
        }
    }

    fun onRecoveryCodeSaved() {
        _events.trySend(RegisterEvent.ShowTerms)
    }

    fun onTermsAnswered(accepted: Boolean) {
        viewModelScope.launch {
            if (accepted) {
                authRepository.acceptCurrentTerms()
                _events.send(RegisterEvent.NavigateToHome)
            } else {
                authRepository.signOut()
                _uiState.update { it.copy(isLoading = false) }
                _events.send(RegisterEvent.NavigateBackWithNotice(AuthError.TERMS_NOT_ACCEPTED))
            }
        }
    }

    fun onBackToLoginClicked() {
        if (_uiState.value.isLoading) return
        _events.trySend(RegisterEvent.NavigateBack)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                RegisterViewModel(app.container.authRepository, app.container.credentialValidator)
            }
        }
    }
}
