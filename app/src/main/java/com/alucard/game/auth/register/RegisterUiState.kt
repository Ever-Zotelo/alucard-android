package com.alucard.game.auth.register

import com.alucard.game.domain.auth.AuthError
import com.alucard.game.domain.auth.EmailError
import com.alucard.game.domain.auth.PasswordConfirmationError
import com.alucard.game.domain.auth.PasswordError
import com.alucard.game.domain.auth.PlayerNameError

/** Todo lo que la pantalla de registro necesita para dibujarse. */
data class RegisterUiState(
    val playerNameError: PlayerNameError? = null,
    val emailError: EmailError? = null,
    val passwordError: PasswordError? = null,
    val confirmationError: PasswordConfirmationError? = null,
    /** Error que no pertenece a un campo concreto (correo en uso, error inesperado). */
    val formError: AuthError? = null,
    val isLoading: Boolean = false,
)

/** Acciones de un solo uso, que no deben repetirse al recrear la vista. */
sealed interface RegisterEvent {
    data class ShowRecoveryCode(val code: String) : RegisterEvent
    data object ShowTerms : RegisterEvent
    data object NavigateToHome : RegisterEvent
    data object NavigateBack : RegisterEvent

    /** Vuelve al inicio de sesión con un aviso (condiciones rechazadas). */
    data class NavigateBackWithNotice(val notice: AuthError) : RegisterEvent
}
