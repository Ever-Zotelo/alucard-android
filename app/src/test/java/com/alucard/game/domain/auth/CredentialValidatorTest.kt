package com.alucard.game.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CredentialValidatorTest {

    private val validator = CredentialValidator()

    @Test
    fun emailVacioOConEspaciosEsEmpty() {
        assertEquals(EmailError.EMPTY, validator.validateEmail(""))
        assertEquals(EmailError.EMPTY, validator.validateEmail("   "))
    }

    @Test
    fun emailsMalFormadosSonInvalidos() {
        listOf("vlad", "vlad@", "@castillo.com", "vlad@castillo", "vlad@castillo.", "vlad castillo@x.com", "vlad@-castillo.com")
            .forEach { assertEquals(it, EmailError.INVALID_FORMAT, validator.validateEmail(it)) }
    }

    @Test
    fun emailsValidosPasan() {
        listOf("vlad@castillo.com", "  mina.harker@londres.co.uk  ", "van_helsing+caza@orden.org")
            .forEach { assertNull(it, validator.validateEmail(it)) }
    }

    @Test
    fun passwordDeLoginSoloExigeQueNoEsteVacia() {
        assertEquals(PasswordError.EMPTY, validator.validatePasswordForLogin(""))
        assertNull(validator.validatePasswordForLogin("x"))
    }

    @Test
    fun passwordNuevaRespetaLongitudes() {
        assertEquals(PasswordError.EMPTY, validator.validateNewPassword(""))
        assertEquals(PasswordError.TOO_SHORT, validator.validateNewPassword("1234567"))
        assertNull(validator.validateNewPassword("12345678"))
        assertNull(validator.validateNewPassword("a".repeat(CredentialValidator.MAX_PASSWORD_LENGTH)))
        assertEquals(PasswordError.TOO_LONG, validator.validateNewPassword("a".repeat(CredentialValidator.MAX_PASSWORD_LENGTH + 1)))
    }

    @Test
    fun repeticionDeContrasena() {
        assertEquals(PasswordConfirmationError.EMPTY, validator.validatePasswordConfirmation("secreta1", ""))
        assertEquals(PasswordConfirmationError.MISMATCH, validator.validatePasswordConfirmation("secreta1", "secreta2"))
        assertEquals(PasswordConfirmationError.MISMATCH, validator.validatePasswordConfirmation("Secreta1", "secreta1"))
        assertNull(validator.validatePasswordConfirmation("secreta1", "secreta1"))
    }

    @Test
    fun nombreDeJugador() {
        assertEquals(PlayerNameError.EMPTY, validator.validatePlayerName("  "))
        assertEquals(PlayerNameError.TOO_SHORT, validator.validatePlayerName("Al"))
        assertEquals(PlayerNameError.TOO_LONG, validator.validatePlayerName("a".repeat(17)))
        assertEquals(PlayerNameError.INVALID_CHARACTERS, validator.validatePlayerName("Drácula<3"))
        assertNull(validator.validatePlayerName("Señora Muñoz"))
        assertNull(validator.validatePlayerName("Van_Helsing-2"))
    }
}
