package com.alucard.game.domain.auth

/** Motivos por los que un correo no es válido. La interfaz los traduce a textos. */
enum class EmailError { EMPTY, INVALID_FORMAT }

/** Motivos por los que una contraseña no es válida. */
enum class PasswordError { EMPTY, TOO_SHORT, TOO_LONG }

/** Motivos por los que la repetición de la contraseña no es válida. */
enum class PasswordConfirmationError { EMPTY, MISMATCH }

/** Motivos por los que un código de recuperación no es válido. */
enum class RecoveryCodeError { EMPTY, INVALID_FORMAT }

/** Motivos por los que un nombre de jugador no es válido. */
enum class PlayerNameError { EMPTY, TOO_SHORT, TOO_LONG, INVALID_CHARACTERS }

/**
 * Validación local de credenciales, en Kotlin puro para poder probarla sin Android.
 *
 * Comprueba el formato antes de consultar la base de datos; es el repositorio
 * quien decide si la cuenta existe y si la contraseña es correcta.
 */
class CredentialValidator {

    fun validateEmail(rawEmail: String): EmailError? {
        val email = rawEmail.trim()
        return when {
            email.isEmpty() -> EmailError.EMPTY
            !EMAIL_PATTERN.matches(email) -> EmailError.INVALID_FORMAT
            else -> null
        }
    }

    /** Para iniciar sesión basta con que no esté vacía: la comprobación real la hace Firebase. */
    fun validatePasswordForLogin(password: String): PasswordError? =
        if (password.isEmpty()) PasswordError.EMPTY else null

    /** Reglas para crear una contraseña nueva (registro). */
    fun validateNewPassword(password: String): PasswordError? = when {
        password.isEmpty() -> PasswordError.EMPTY
        password.length < MIN_PASSWORD_LENGTH -> PasswordError.TOO_SHORT
        password.length > MAX_PASSWORD_LENGTH -> PasswordError.TOO_LONG
        else -> null
    }

    fun validatePasswordConfirmation(password: String, confirmation: String): PasswordConfirmationError? =
        when {
            confirmation.isEmpty() -> PasswordConfirmationError.EMPTY
            confirmation != password -> PasswordConfirmationError.MISMATCH
            else -> null
        }

    fun validateRecoveryCode(input: String): RecoveryCodeError? = when {
        RecoveryCode.normalize(input).isEmpty() -> RecoveryCodeError.EMPTY
        !RecoveryCode.isWellFormed(input) -> RecoveryCodeError.INVALID_FORMAT
        else -> null
    }

    fun validatePlayerName(rawName: String): PlayerNameError? {
        val name = rawName.trim()
        return when {
            name.isEmpty() -> PlayerNameError.EMPTY
            name.length < MIN_PLAYER_NAME_LENGTH -> PlayerNameError.TOO_SHORT
            name.length > MAX_PLAYER_NAME_LENGTH -> PlayerNameError.TOO_LONG
            !PLAYER_NAME_PATTERN.matches(name) -> PlayerNameError.INVALID_CHARACTERS
            else -> null
        }
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 8
        const val MAX_PASSWORD_LENGTH = 64
        const val MIN_PLAYER_NAME_LENGTH = 3
        const val MAX_PLAYER_NAME_LENGTH = 16

        // Comprobación de formato razonable, no exhaustiva: algo@dominio.ext
        private val EMAIL_PATTERN =
            Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)*\\.[A-Za-z]{2,}$")

        // Letras (incluidas tildes y ñ), números, espacio, guion y guion bajo.
        private val PLAYER_NAME_PATTERN = Regex("^[\\p{L}\\p{N} _-]+$")
    }
}
