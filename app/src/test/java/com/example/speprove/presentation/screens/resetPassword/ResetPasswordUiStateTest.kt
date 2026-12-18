package com.example.speprove.presentation.screens.resetPassword

import com.example.speprove.R
import com.example.speprove.presentation.common.UiRequestState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResetPasswordUiStateTest {
    private val form = ResetPasswordUiState(newPassword = "Abcd1234", confirmPassword = "Abcd1234")

    @Test
    fun `TC-AND-UNIT-006 passwords must be nonblank and match before submitting`() {
        assertFalse(ResetPasswordUiState().canSubmit)
        assertFalse(form.copy(newPassword = "   ", confirmPassword = "   ").canSubmit)
        assertFalse(form.copy(confirmPassword = "Abcd1235").canSubmit)
        assertTrue(form.canSubmit)
    }

    @Test
    fun matchingPasswordsCannotBypassFieldErrors() {
        assertFalse(form.copy(newPasswordError = R.string.account_password_rule).canSubmit)
        assertFalse(form.copy(confirmPasswordError = R.string.password_mismatch).canSubmit)
    }

    @Test
    fun cooldownAllowsEditingButDelaysSubmission() {
        val waiting = form.copy(retrySeconds = 1)

        assertTrue(waiting.canEdit)
        assertFalse(waiting.canSubmit)
        assertTrue(waiting.copy(retrySeconds = 0).canSubmit)
    }

    @Test
    fun `TC-AND-UNIT-007 expired reset session still requires new code after cooldown ends`() {
        assertTrue(form.canEdit)
        assertTrue(form.canSubmit)
        val expired = form.copy(requiresNewCode = true, retrySeconds = 0)

        assertFalse(expired.canEdit)
        assertFalse(expired.canSubmit)
    }

    @Test
    fun pendingAndCompletedResetsPreventEditingAndDuplicateSubmission() {
        val pending = form.copy(resetPasswordState = UiRequestState.Loading)
        val completed = form.copy(resetPasswordState = UiRequestState.Success)

        assertFalse(pending.canEdit)
        assertFalse(pending.canSubmit)
        assertFalse(completed.canEdit)
        assertFalse(completed.canSubmit)
    }
}
