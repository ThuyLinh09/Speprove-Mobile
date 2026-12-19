package com.example.speprove.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConfirmPasswordValidatorTest {
    private val password = "Abcd1234"

    @Test
    fun `TC-AND-UNIT-001 accepts exact match`() {
        assertNull(ConfirmPasswordValidator.validate(password, password))
    }

    @Test
    fun `TC-AND-UNIT-001 blank confirmation requires input instead of reporting mismatch`() {
        assertEquals(ConfirmPasswordError.REQUIRED, ConfirmPasswordValidator.validate(password, ""))
        assertEquals(ConfirmPasswordError.REQUIRED, ConfirmPasswordValidator.validate(password, "   "))
    }

    @Test
    fun `TC-AND-UNIT-001 comparison is case sensitive`() {
        assertEquals(ConfirmPasswordError.MISMATCH, ConfirmPasswordValidator.validate(password, "abcd1234"))
    }

    @Test
    fun trailingSpaceChangesThePassword() {
        assertEquals(ConfirmPasswordError.MISMATCH, ConfirmPasswordValidator.validate(password, "Abcd1234 "))
    }
}
