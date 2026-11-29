package com.alucard.game.auth.login

import com.alucard.game.domain.auth.AuthError
import com.alucard.game.domain.auth.EmailError
import com.alucard.game.domain.auth.PasswordError

/** Todo lo que la pantalla de inicio de sesión necesita para dibujarse. */
data class LoginUiState(
    val emailError: EmailError? = null,
    val passwordError: PasswordError? = null,
    /** Error que no pertenece a un campo concreto (credenciales, bloqueo, condiciones). */
    val formError: AuthError? = null,
    val isLoading: Boolean = false,
)

/** Acciones de un solo uso, que no deben repetirse al recrear la vista. */
sealed interface LoginEvent {
    data object NavigateToRegister : LoginEvent
    data object NavigateToPasswordReset : LoginEvent
    data object ShowTerms : LoginEvent
    data object NavigateToHome : LoginEvent
}
