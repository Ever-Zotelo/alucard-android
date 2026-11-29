package com.alucard.game.auth.reset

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
import com.alucard.game.domain.auth.EmailError
import com.alucard.game.domain.auth.PasswordConfirmationError
import com.alucard.game.domain.auth.PasswordError
import com.alucard.game.domain.auth.RecoveryCodeError
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PasswordResetUiState(
    val emailError: EmailError? = null,
    val codeError: RecoveryCodeError? = null,
    val passwordError: PasswordError? = null,
    val confirmationError: PasswordConfirmationError? = null,
    val formError: AuthError? = null,
    val isLoading: Boolean = false,
    /** true cuando la contraseña ya se ha cambiado. */
    val isDone: Boolean = false,
)

sealed interface PasswordResetEvent {
    data object NavigateBack : PasswordResetEvent
}

/** Cambia la contraseña con el correo y el código de recuperación de la cuenta. */
class PasswordResetViewModel(
    private val authRepository: AuthRepository,
    private val validator: CredentialValidator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PasswordResetUiState())
    val uiState: StateFlow<PasswordResetUiState> = _uiState.asStateFlow()

    private val _events = Channel<PasswordResetEvent>(Channel.BUFFERED)
    val events: Flow<PasswordResetEvent> = _events.receiveAsFlow()

    private var email = ""
    private var code = ""
    private var password = ""
    private var confirmation = ""

    fun onEmailChanged(value: String) {
        email = value
        _uiState.update { it.copy(emailError = null, formError = null) }
    }

    fun onCodeChanged(value: String) {
        code = value
        _uiState.update { it.copy(codeError = null, formError = null) }
    }

    fun onPasswordChanged(value: String) {
        password = value
        _uiState.update { it.copy(passwordError = null, confirmationError = null, formError = null) }
    }

    fun onConfirmationChanged(value: String) {
        confirmation = value
        _uiState.update { it.copy(confirmationError = null, formError = null) }
    }

    fun onSubmitClicked() {
        if (_uiState.value.isLoading) return

        val emailError = validator.validateEmail(email)
        val codeError = validator.validateRecoveryCode(code)
        val passwordError = validator.validateNewPassword(password)
        val confirmationError =
            if (passwordError == null) validator.validatePasswordConfirmation(password, confirmation) else null
        if (emailError != null || codeError != null || passwordError != null || confirmationError != null) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    codeError = codeError,
                    passwordError = passwordError,
                    confirmationError = confirmationError,
                    formError = null,
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, formError = null) }
        viewModelScope.launch {
            when (val result = authRepository.resetPassword(email.trim(), code, password)) {
                AuthResult.Success -> _uiState.update { it.copy(isLoading = false, isDone = true) }
                is AuthResult.Failure -> _uiState.update { it.copy(isLoading = false, formError = result.error) }
            }
        }
    }

    fun onBackClicked() {
        if (_uiState.value.isLoading) return
        _events.trySend(PasswordResetEvent.NavigateBack)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                PasswordResetViewModel(app.container.authRepository, app.container.credentialValidator)
            }
        }
    }
}
