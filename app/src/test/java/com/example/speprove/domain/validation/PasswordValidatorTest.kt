package com.example.speprove.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PasswordValidatorTest {
    @Test
    fun blankPasswordRequiresInput() {
        assertEquals(PasswordError.REQUIRED, PasswordValidator.validate(""))
        assertEquals(PasswordError.REQUIRED, PasswordValidator.validate("        "))
    }

    @Test
    fun rejectsSevenCharactersEvenWithLettersAndDigits() {
        assertEquals(PasswordError.INVALID_FORMAT, PasswordValidator.validate("Abc1234"))
    }

    @Test
    fun `TC-AND-UNIT-008 accepts eight characters with letters and digits`() {
        assertNull(PasswordValidator.validate("Abcd1234"))
    }

    @Test
    fun `TC-AND-UNIT-008 rejects password without english letters`() {
        assertEquals(PasswordError.INVALID_FORMAT, PasswordValidator.validate("12345678"))
        assertEquals(PasswordError.INVALID_FORMAT, PasswordValidator.validate("đ1234567"))
    }

    @Test
    fun `TC-AND-UNIT-008 rejects password without digits`() {
        assertEquals(PasswordError.INVALID_FORMAT, PasswordValidator.validate("abcdefgh"))
    }

    @Test
    fun `TC-AND-UNIT-008 rejects underscore but allows other punctuation`() {
        assertEquals(PasswordError.INVALID_FORMAT, PasswordValidator.validate("Abcd_123"))
        assertNull(PasswordValidator.validate("Abcd!123"))
    }

    @Test
    fun acceptsExactlySeventyTwoAsciiCharacters() {
        assertNull(PasswordValidator.validate("a".repeat(71) + "1"))
    }

    @Test
    fun rejectsSeventyThreeAsciiCharactersAsInvalidLength() {
        assertEquals(PasswordError.INVALID_FORMAT, PasswordValidator.validate("a".repeat(72) + "1"))
    }

    @Test
    fun `TC-AND-UNIT-002 accepts multibyte password at utf8 limit`() {
        val password = "a".repeat(69) + "1đ"

        assertNull(PasswordValidator.validate(password))
    }

    @Test
    fun `TC-AND-UNIT-002 rejects multibyte password one byte over utf8 limit`() {
        val password = "a".repeat(69) + "1€"

        assertEquals(PasswordError.TOO_MANY_BYTES, PasswordValidator.validate(password))
    }
}
