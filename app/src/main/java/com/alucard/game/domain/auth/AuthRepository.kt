package com.alucard.game.domain.auth

/**
 * Contrato de autenticación que usan las pantallas.
 *
 * La implementación es LocalAccountRepository: cuentas guardadas en la base de
 * datos SQLite del propio dispositivo, con las contraseñas cifradas con PBKDF2.
 */
interface AuthRepository {

    /**
     * true si hay una sesión guardada y el jugador ha aceptado las condiciones
     * vigentes. Si la sesión existe pero las condiciones no, se cierra la sesión.
     */
    suspend fun hasActiveSession(): Boolean

    /** Inicia sesión. Después hay que comprobar las condiciones con [hasAcceptedCurrentTerms]. */
    suspend fun signIn(email: String, password: String): AuthResult

    /** Crea la cuenta, deja la sesión iniciada y devuelve el código de recuperación. */
    suspend fun signUp(email: String, password: String, playerName: String): SignUpResult

    /** Cambia la contraseña si el correo y el código de recuperación coinciden. */
    suspend fun resetPassword(email: String, recoveryCode: String, newPassword: String): AuthResult

    suspend fun hasAcceptedCurrentTerms(): Boolean

    /** Guarda en la cuenta la aceptación de la versión vigente de las condiciones. */
    suspend fun acceptCurrentTerms()

    suspend fun signOut()
}

sealed interface AuthResult {
    data object Success : AuthResult
    data class Failure(val error: AuthError) : AuthResult
}

sealed interface SignUpResult {
    /** [recoveryCode] solo existe aquí: en la base de datos se guarda cifrado. */
    data class Success(val recoveryCode: String) : SignUpResult
    data class Failure(val error: AuthError) : SignUpResult
}

/** Errores de autenticación que la interfaz sabe explicar al jugador. */
enum class AuthError {
    INVALID_CREDENTIALS,
    INVALID_RECOVERY_CODE,
    EMAIL_ALREADY_IN_USE,
    TOO_MANY_ATTEMPTS,
    TERMS_NOT_ACCEPTED,
    UNKNOWN,
}
