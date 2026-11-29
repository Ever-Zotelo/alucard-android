package com.alucard.game.data.account

import com.alucard.game.domain.auth.AuthError
import com.alucard.game.domain.auth.AuthResult
import com.alucard.game.domain.auth.RecoveryCode
import com.alucard.game.domain.auth.SignUpResult
import com.alucard.game.domain.terms.Terms
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalAccountRepositoryTest {

    private val store = InMemoryAccountStore()
    private var now = 1_000_000L
    // Pocas iteraciones para que las pruebas sean rápidas; la app usa 120 000.
    private val repo = LocalAccountRepository(
        store = store,
        hasher = Pbkdf2SecretHasher(iterations = 1_000),
        playerIds = PlayerIdGenerator(),
        ioDispatcher = Dispatchers.Unconfined,
        clock = { now },
    )

    private fun signUp(email: String = "Van@Orden.org", password: String = "estacade") = runBlocking {
        repo.signUp(email, password, "Van Helsing") as SignUpResult.Success
    }

    @Test
    fun registroCreaCuentaConSesionYPerfil() = runBlocking {
        val result = signUp()
        assertTrue(RecoveryCode.isWellFormed(result.recoveryCode))

        val account = store.accounts.values.single()
        assertEquals("van@orden.org", account.email)
        assertTrue(PlayerIdGenerator.PATTERN.matches(account.playerId))
        assertEquals(account.id, store.getSessionAccountId())
        assertEquals("Van Helsing", repo.currentProfile.value?.displayName)
        assertFalse(repo.hasAcceptedCurrentTerms())
    }

    @Test
    fun laContrasenaNoSeGuardaEnTextoPlano() {
        signUp(password = "estacade")
        val account = store.accounts.values.single()
        assertFalse(String(account.password.hash, Charsets.ISO_8859_1).contains("estacade"))
        assertEquals(16, account.password.salt.size)
        assertNotEquals(account.password.salt.toList(), account.recoveryCode.salt.toList())
    }

    @Test
    fun correoRepetidoNoCreaOtraCuenta() = runBlocking {
        signUp(email = "van@orden.org")
        val again = repo.signUp("  VAN@orden.ORG ", "otraclave", "Otro")
        assertEquals(SignUpResult.Failure(AuthError.EMAIL_ALREADY_IN_USE), again)
        assertEquals(1, store.accounts.size)
    }

    @Test
    fun playerIdOcupadoSeReintenta() = runBlocking {
        signUp(email = "a@b.co")
        store.takenPlayerIds += store.accounts.values.single().playerId
        signUp(email = "c@d.co")
        assertEquals(2, store.accounts.values.map { it.playerId }.toSet().size)
    }

    @Test
    fun inicioDeSesionCorrectoEIncorrecto() = runBlocking {
        signUp()
        repo.signOut()
        assertNull(store.getSessionAccountId())
        assertNull(repo.currentProfile.value)

        assertEquals(AuthResult.Failure(AuthError.INVALID_CREDENTIALS), repo.signIn("van@orden.org", "mal"))
        assertEquals(AuthResult.Failure(AuthError.INVALID_CREDENTIALS), repo.signIn("nadie@orden.org", "estacade"))
        assertNull(store.getSessionAccountId())

        assertEquals(AuthResult.Success, repo.signIn(" VAN@orden.org ", "estacade"))
        assertNotNull(store.getSessionAccountId())
        assertEquals(0, store.accounts.values.single().failedAttempts)
    }

    @Test
    fun bloqueoTrasCincoFallosYDesbloqueoTrasEsperar() = runBlocking {
        signUp()
        repo.signOut()
        repeat(LocalAccountRepository.MAX_FAILED_ATTEMPTS - 1) {
            assertEquals(AuthResult.Failure(AuthError.INVALID_CREDENTIALS), repo.signIn("van@orden.org", "mal"))
        }
        assertEquals(AuthResult.Failure(AuthError.TOO_MANY_ATTEMPTS), repo.signIn("van@orden.org", "mal"))
        // Bloqueada: ni siquiera la contraseña correcta funciona.
        assertEquals(AuthResult.Failure(AuthError.TOO_MANY_ATTEMPTS), repo.signIn("van@orden.org", "estacade"))

        now += LocalAccountRepository.LOCK_DURATION_MS + 1
        assertEquals(AuthResult.Success, repo.signIn("van@orden.org", "estacade"))
    }

    @Test
    fun condicionesSeGuardanYSeRespetanEnLaSesion() = runBlocking {
        signUp()
        // Sesión sin condiciones aceptadas: al reabrir la app se pide entrar otra vez.
        assertFalse(repo.hasActiveSession())
        assertNull(store.getSessionAccountId())

        assertEquals(AuthResult.Success, repo.signIn("van@orden.org", "estacade"))
        repo.acceptCurrentTerms()
        assertEquals(Terms.CURRENT_VERSION, store.accounts.values.single().termsVersion)
        assertTrue(repo.hasAcceptedCurrentTerms())
        assertTrue(repo.hasActiveSession())

        // Si suben la versión de las condiciones, hay que aceptarlas de nuevo.
        val id = store.accounts.keys.single()
        store.updateTermsAccepted(id, Terms.CURRENT_VERSION - 1, now)
        assertFalse(repo.hasActiveSession())
    }

    @Test
    fun recuperarContrasenaConCodigo() = runBlocking {
        val code = signUp().recoveryCode
        repo.signOut()

        assertEquals(
            AuthResult.Failure(AuthError.INVALID_RECOVERY_CODE),
            repo.resetPassword("van@orden.org", "AAAA-AAAA-AAAA", "nuevaclave"),
        )
        assertEquals(
            AuthResult.Failure(AuthError.INVALID_RECOVERY_CODE),
            repo.resetPassword("nadie@orden.org", code, "nuevaclave"),
        )
        // El código se acepta en minúsculas y sin guiones.
        val typed = RecoveryCode.normalize(code).lowercase()
        assertEquals(AuthResult.Success, repo.resetPassword("van@orden.org", typed, "nuevaclave"))

        assertEquals(AuthResult.Failure(AuthError.INVALID_CREDENTIALS), repo.signIn("van@orden.org", "estacade"))
        assertEquals(AuthResult.Success, repo.signIn("van@orden.org", "nuevaclave"))
    }

    @Test
    fun personajeSeGuardaEnElPerfil() = runBlocking {
        signUp()
        assertTrue(repo.selectCharacter("vampire_gothic"))
        assertEquals("vampire_gothic", store.accounts.values.single().characterId)
        assertEquals("vampire_gothic", repo.currentProfile.value?.characterId)
        assertFalse(repo.selectCharacter("no_existe"))
        repo.signOut()
        assertFalse(repo.selectCharacter("hunter_coat"))
    }
}
