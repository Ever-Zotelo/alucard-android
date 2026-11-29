package com.alucard.game.data.account

import com.alucard.game.domain.auth.AuthError
import com.alucard.game.domain.auth.AuthRepository
import com.alucard.game.domain.auth.AuthResult
import com.alucard.game.domain.auth.RecoveryCode
import com.alucard.game.domain.auth.SignUpResult
import com.alucard.game.domain.characters.CharacterRoster
import com.alucard.game.domain.profile.PlayerProfile
import com.alucard.game.domain.profile.ProfileRepository
import com.alucard.game.domain.terms.Terms
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Cuentas locales guardadas en SQLite.
 *
 * - Contraseñas y códigos de recuperación cifrados con PBKDF2 y sal propia.
 * - Bloqueo temporal tras varios intentos fallidos.
 * - Mismo tiempo de respuesta exista o no el correo, para no revelar qué cuentas hay.
 * - Guarda la última conexión, que verán los amigos.
 */
class LocalAccountRepository(
    private val store: AccountStore,
    private val hasher: SecretHasher,
    private val playerIds: PlayerIdGenerator,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) : AuthRepository, ProfileRepository, SessionAccount {

    private val _currentProfile = MutableStateFlow<PlayerProfile?>(null)
    override val currentProfile: StateFlow<PlayerProfile?> = _currentProfile.asStateFlow()

    /** Evita que dos operaciones de cuenta se mezclen (por ejemplo, dos pulsaciones). */
    private val mutex = Mutex()

    /** Hash de relleno para que un correo inexistente tarde lo mismo que uno real. */
    private val dummySecret: HashedSecret by lazy { hasher.hash("alucard-dummy-secret") }

    override suspend fun hasActiveSession(): Boolean = locked {
        val account = store.getSessionAccountId()?.let(store::findById)
        when {
            account == null -> {
                store.setSessionAccountId(null, clock())
                publish(null)
                false
            }
            account.termsVersion != Terms.CURRENT_VERSION -> {
                // Condiciones nuevas o no aceptadas: hay que volver a iniciar sesión.
                store.setSessionAccountId(null, clock())
                publish(null)
                false
            }
            else -> {
                store.updateLastSeen(account.id, clock())
                publish(account)
                true
            }
        }
    }

    override suspend fun signIn(email: String, password: String): AuthResult = locked {
        val now = clock()
        val account = store.findByEmail(normalizeEmail(email))
        if (account == null) {
            hasher.verify(password, dummySecret)
            return@locked AuthResult.Failure(AuthError.INVALID_CREDENTIALS)
        }
        if (account.lockedUntilMillis > now) {
            return@locked AuthResult.Failure(AuthError.TOO_MANY_ATTEMPTS)
        }
        if (!hasher.verify(password, account.password)) {
            val attempts = account.failedAttempts + 1
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                store.updateLoginAttempts(account.id, 0, now + LOCK_DURATION_MS)
                return@locked AuthResult.Failure(AuthError.TOO_MANY_ATTEMPTS)
            }
            store.updateLoginAttempts(account.id, attempts, 0L)
            return@locked AuthResult.Failure(AuthError.INVALID_CREDENTIALS)
        }
        if (account.failedAttempts != 0 || account.lockedUntilMillis != 0L) {
            store.updateLoginAttempts(account.id, 0, 0L)
        }
        store.setSessionAccountId(account.id, now)
        store.updateLastSeen(account.id, now)
        publish(account)
        AuthResult.Success
    }

    override suspend fun signUp(email: String, password: String, playerName: String): SignUpResult = locked {
        val normalizedEmail = normalizeEmail(email)
        if (store.findByEmail(normalizedEmail) != null) {
            return@locked SignUpResult.Failure(AuthError.EMAIL_ALREADY_IN_USE)
        }
        val recoveryCode = RecoveryCode.generate()
        val passwordHash = hasher.hash(password)
        val recoveryHash = hasher.hash(RecoveryCode.normalize(recoveryCode))
        val now = clock()

        repeat(MAX_PLAYER_ID_TRIES) {
            val playerId = playerIds.next()
            if (store.playerIdExists(playerId)) return@repeat
            try {
                val id = store.insert(
                    NewAccount(
                        playerId = playerId,
                        email = normalizedEmail,
                        displayName = playerName.trim(),
                        password = passwordHash,
                        recoveryCode = recoveryHash,
                        createdAtMillis = now,
                    ),
                )
                store.setSessionAccountId(id, now)
                store.updateLastSeen(id, now)
                publish(store.findById(id))
                return@locked SignUpResult.Success(recoveryCode)
            } catch (e: DuplicateAccountException) {
                if (e.field == DuplicateAccountException.Field.EMAIL) {
                    return@locked SignUpResult.Failure(AuthError.EMAIL_ALREADY_IN_USE)
                }
                // Player ID repetido por coincidencia: se prueba con otro.
            }
        }
        SignUpResult.Failure(AuthError.UNKNOWN)
    }

    override suspend fun resetPassword(email: String, recoveryCode: String, newPassword: String): AuthResult =
        locked {
            val now = clock()
            val account = store.findByEmail(normalizeEmail(email))
            val code = RecoveryCode.normalize(recoveryCode)
            if (account == null) {
                hasher.verify(code, dummySecret)
                return@locked AuthResult.Failure(AuthError.INVALID_RECOVERY_CODE)
            }
            if (account.lockedUntilMillis > now) {
                return@locked AuthResult.Failure(AuthError.TOO_MANY_ATTEMPTS)
            }
            if (!hasher.verify(code, account.recoveryCode)) {
                val attempts = account.failedAttempts + 1
                if (attempts >= MAX_FAILED_ATTEMPTS) {
                    store.updateLoginAttempts(account.id, 0, now + LOCK_DURATION_MS)
                    return@locked AuthResult.Failure(AuthError.TOO_MANY_ATTEMPTS)
                }
                store.updateLoginAttempts(account.id, attempts, 0L)
                return@locked AuthResult.Failure(AuthError.INVALID_RECOVERY_CODE)
            }
            store.updatePassword(account.id, hasher.hash(newPassword))
            store.updateLoginAttempts(account.id, 0, 0L)
            AuthResult.Success
        }

    override suspend fun hasAcceptedCurrentTerms(): Boolean = locked {
        val account = store.getSessionAccountId()?.let(store::findById)
        account?.termsVersion == Terms.CURRENT_VERSION
    }

    override suspend fun acceptCurrentTerms() = locked {
        val id = store.getSessionAccountId() ?: return@locked
        store.updateTermsAccepted(id, Terms.CURRENT_VERSION, clock())
        publish(store.findById(id))
    }

    override suspend fun signOut() = locked {
        store.getSessionAccountId()?.let { store.updateLastSeen(it, clock()) }
        store.setSessionAccountId(null, clock())
        publish(null)
    }

    override suspend fun selectCharacter(characterId: String): Boolean = locked {
        val account = store.getSessionAccountId()?.let(store::findById) ?: return@locked false
        val character = CharacterRoster.find(characterId) ?: return@locked false
        if (!character.isUnlockedFor(account.gamesWon)) return@locked false
        store.updateCharacter(account.id, characterId)
        publish(store.findById(account.id))
        true
    }

    override suspend fun currentAccountId(): Long? = locked { store.getSessionAccountId() }

    private fun publish(account: StoredAccount?) {
        _currentProfile.value = account?.let {
            PlayerProfile(
                playerId = it.playerId,
                displayName = it.displayName,
                characterId = it.characterId,
                gamesPlayed = it.gamesPlayed,
                gamesWon = it.gamesWon,
                createdAtMillis = it.createdAtMillis,
            )
        }
    }

    private suspend fun <T> locked(block: suspend () -> T): T =
        withContext(ioDispatcher) { mutex.withLock { block() } }

    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
        const val LOCK_DURATION_MS = 30_000L
        private const val MAX_PLAYER_ID_TRIES = 10

        fun normalizeEmail(email: String): String = email.trim().lowercase()
    }
}
