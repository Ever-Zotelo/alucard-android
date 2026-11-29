package com.alucard.game.data.account

/** Cuenta tal como está guardada. Nunca sale de la capa de datos. */
data class StoredAccount(
    val id: Long,
    val playerId: String,
    /** Siempre en minúsculas y sin espacios. */
    val email: String,
    val displayName: String,
    val password: HashedSecret,
    val recoveryCode: HashedSecret,
    val characterId: String?,
    val gamesPlayed: Int,
    val gamesWon: Int,
    /** Versión de las condiciones aceptada; null si nunca las ha aceptado. */
    val termsVersion: Int?,
    val createdAtMillis: Long,
    val failedAttempts: Int,
    val lockedUntilMillis: Long,
)

data class NewAccount(
    val playerId: String,
    val email: String,
    val displayName: String,
    val password: HashedSecret,
    val recoveryCode: HashedSecret,
    val createdAtMillis: Long,
)

/** Se lanza si el correo o el Player ID ya existen (restricción UNIQUE). */
class DuplicateAccountException(val field: Field) : RuntimeException("Duplicate $field") {
    enum class Field { EMAIL, PLAYER_ID }
}

/**
 * Acceso a las cuentas y a la sesión guardada.
 *
 * La implementación real es SqliteAccountStore. Las pruebas usan una versión en
 * memoria, por eso la lógica de LocalAccountRepository no depende de Android.
 * Todas las funciones bloquean: llámalas fuera del hilo principal.
 */
interface AccountStore {
    fun findByEmail(email: String): StoredAccount?

    fun findById(id: Long): StoredAccount?

    fun playerIdExists(playerId: String): Boolean

    /** Devuelve el id de la cuenta creada o lanza [DuplicateAccountException]. */
    fun insert(account: NewAccount): Long

    fun updatePassword(id: Long, password: HashedSecret)

    fun updateLoginAttempts(id: Long, failedAttempts: Int, lockedUntilMillis: Long)

    fun updateTermsAccepted(id: Long, version: Int, acceptedAtMillis: Long)

    fun updateCharacter(id: Long, characterId: String)

    /** Última conexión, que ven los amigos. */
    fun updateLastSeen(id: Long, atMillis: Long)

    fun getSessionAccountId(): Long?

    /** null cierra la sesión. */
    fun setSessionAccountId(id: Long?, atMillis: Long)
}
