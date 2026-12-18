package com.example.speprove.presentation.screens.login

import com.example.speprove.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginUiStateTest {
    private val form = LoginUiState(email = "  Minh.An@Example.COM ", password = "Abcd1234")

    @Test
    fun completedFormAllowsLoginWithNormalizedEmail() {
        assertEquals("minh.an@example.com", form.normalizedEmail)
        assertTrue(form.isLoginEnable)
    }

    @Test
    fun whitespaceOnlyEmailBlocksLogin() {
        assertFalse(form.copy(email = "   ").isLoginEnable)
    }

    @Test
    fun blankPasswordBlocksLogin() {
        assertFalse(form.copy(password = "").isLoginEnable)
        assertFalse(form.copy(password = "   ").isLoginEnable)
    }

    @Test
    fun eitherFieldErrorBlocksLoginEvenWhenBothFieldsAreFilled() {
        assertFalse(form.copy(email = "an@", emailError = R.string.login_email_invalid).isLoginEnable)
        assertFalse(form.copy(password = "Abc1234", passwordError = R.string.account_password_rule).isLoginEnable)
    }

    @Test
    fun `TC-AND-UNIT-005 login becomes available when retry countdown ends`() {
        assertFalse(form.copy(retrySeconds = 0, password = "").isLoginEnable)
        val locked = form.copy(retrySeconds = 1)

        assertFalse(locked.isLoginEnable)
        assertTrue(locked.copy(retrySeconds = 0).isLoginEnable)
    }
}
