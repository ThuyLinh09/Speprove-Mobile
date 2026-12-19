package com.example.speprove.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailValidatorTest {
    @Test
    fun normalizationTrimsWhitespaceAndLowercasesEmail() {
        assertEquals("minh.an@example.com", EmailValidator.normalize("  Minh.An@Example.COM  "))
    }

    @Test
    fun acceptsPlusAddressWithSubdomain() {
        assertTrue(EmailValidator.isValid("minh.an+practice@mail.example.com"))
    }

    @Test
    fun rejectsMissingLocalPart() {
        assertFalse(EmailValidator.isValid("@example.com"))
    }

    @Test
    fun rejectsMissingOrIncompleteDomain() {
        assertFalse(EmailValidator.isValid("an@"))
        assertFalse(EmailValidator.isValid("an@example"))
        assertFalse(EmailValidator.isValid("an@example."))
    }

    @Test
    fun normalizationDoesNotHideWhitespaceInsideEmail() {
        val email = EmailValidator.normalize("  Minh An@example.com  ")

        assertFalse(EmailValidator.isValid(email))
    }
}
