package com.alucard.game.domain

import com.alucard.game.data.account.Pbkdf2SecretHasher
import com.alucard.game.data.account.PlayerIdGenerator
import com.alucard.game.domain.auth.CredentialValidator
import com.alucard.game.domain.auth.RecoveryCode
import com.alucard.game.domain.auth.RecoveryCodeError
import com.alucard.game.domain.profile.PlayerProfile
import com.alucard.game.domain.settings.GameSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountRulesTest {

    @Test
    fun codigoDeRecuperacion() {
        val code = RecoveryCode.generate()
        assertTrue(Regex("^[A-Z2-9]{4}-[A-Z2-9]{4}-[A-Z2-9]{4}$").matches(code))
        assertTrue(RecoveryCode.isWellFormed(code.lowercase().replace("-", " ")))
        assertFalse(RecoveryCode.isWellFormed("KQ7M-3XTP"))
        assertFalse(RecoveryCode.isWellFormed("KQ7M-3XTP-H9W0"))

        val validator = CredentialValidator()
        assertEquals(RecoveryCodeError.EMPTY, validator.validateRecoveryCode(" - "))
        assertEquals(RecoveryCodeError.INVALID_FORMAT, validator.validateRecoveryCode("123"))
        assertNull(validator.validateRecoveryCode(code))
    }

    @Test
    fun playerIdsConFormatoYVariados() {
        val generator = PlayerIdGenerator()
        val ids = List(200) { generator.next() }
        assertTrue(ids.all(PlayerIdGenerator.PATTERN::matches))
        assertTrue(ids.toSet().size > 190)
    }

    @Test
    fun hashDeContrasena() {
        val hasher = Pbkdf2SecretHasher(iterations = 1_000)
        val stored = hasher.hash("estacade")
        assertTrue(hasher.verify("estacade", stored))
        assertFalse(hasher.verify("Estacade", stored))
        // Misma contraseña, distinta sal: hashes distintos.
        assertFalse(stored.hash.contentEquals(hasher.hash("estacade").hash))
    }

    @Test
    fun porcentajeDeVictorias() {
        fun profile(played: Int, won: Int) = PlayerProfile("ALU-AAAAAA", "Mina", null, played, won, 0)
        assertNull(profile(0, 0).winRatePercent)
        assertEquals(58, profile(12, 7).winRatePercent)
        assertEquals(100, profile(3, 3).winRatePercent)
    }

    @Test
    fun volumenesDeLosAjustes() {
        val settings = GameSettings(masterVolume = 50, musicEnabled = true, effectsVolume = 40)
        assertEquals(0.5f, settings.musicLevel, 0.0001f)
        assertEquals(0.2f, settings.effectsLevel, 0.0001f)
        assertEquals(0f, settings.copy(musicEnabled = false).musicLevel, 0.0001f)
    }
}
