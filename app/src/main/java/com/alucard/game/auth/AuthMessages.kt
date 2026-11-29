package com.alucard.game.auth

import android.content.Context
import com.alucard.game.R
import com.alucard.game.data.account.LocalAccountRepository
import com.alucard.game.domain.auth.AuthError
import com.alucard.game.domain.auth.CredentialValidator
import com.alucard.game.domain.auth.EmailError
import com.alucard.game.domain.auth.PasswordConfirmationError
import com.alucard.game.domain.auth.PasswordError
import com.alucard.game.domain.auth.PlayerNameError
import com.alucard.game.domain.auth.RecoveryCodeError

/*
 * Traducción de los errores del dominio a textos de strings.xml.
 * Se comparte entre inicio de sesión, registro y recuperación de contraseña.
 */

fun EmailError.toMessage(context: Context): String = when (this) {
    EmailError.EMPTY -> context.getString(R.string.error_email_empty)
    EmailError.INVALID_FORMAT -> context.getString(R.string.error_email_invalid)
}

fun PasswordError.toMessage(context: Context): String = when (this) {
    PasswordError.EMPTY -> context.getString(R.string.error_password_empty)
    PasswordError.TOO_SHORT ->
        context.getString(R.string.error_password_too_short, CredentialValidator.MIN_PASSWORD_LENGTH)
    PasswordError.TOO_LONG ->
        context.getString(R.string.error_password_too_long, CredentialValidator.MAX_PASSWORD_LENGTH)
}

fun PasswordConfirmationError.toMessage(context: Context): String = when (this) {
    PasswordConfirmationError.EMPTY -> context.getString(R.string.error_confirm_empty)
    PasswordConfirmationError.MISMATCH -> context.getString(R.string.error_confirm_mismatch)
}

fun RecoveryCodeError.toMessage(context: Context): String = when (this) {
    RecoveryCodeError.EMPTY -> context.getString(R.string.error_code_empty)
    RecoveryCodeError.INVALID_FORMAT -> context.getString(R.string.error_code_invalid)
}

fun PlayerNameError.toMessage(context: Context): String = when (this) {
    PlayerNameError.EMPTY -> context.getString(R.string.error_name_empty)
    PlayerNameError.TOO_SHORT ->
        context.getString(R.string.error_name_too_short, CredentialValidator.MIN_PLAYER_NAME_LENGTH)
    PlayerNameError.TOO_LONG ->
        context.getString(R.string.error_name_too_long, CredentialValidator.MAX_PLAYER_NAME_LENGTH)
    PlayerNameError.INVALID_CHARACTERS -> context.getString(R.string.error_name_invalid_chars)
}

fun AuthError.toMessage(context: Context): String = when (this) {
    AuthError.INVALID_CREDENTIALS -> context.getString(R.string.error_auth_invalid_credentials)
    AuthError.INVALID_RECOVERY_CODE -> context.getString(R.string.error_auth_invalid_recovery)
    AuthError.EMAIL_ALREADY_IN_USE -> context.getString(R.string.error_auth_email_in_use)
    AuthError.TOO_MANY_ATTEMPTS -> context.getString(
        R.string.error_auth_too_many_attempts,
        (LocalAccountRepository.LOCK_DURATION_MS / 1000).toInt(),
    )
    AuthError.TERMS_NOT_ACCEPTED -> context.getString(R.string.error_terms_not_accepted)
    AuthError.UNKNOWN -> context.getString(R.string.error_unknown)
}
