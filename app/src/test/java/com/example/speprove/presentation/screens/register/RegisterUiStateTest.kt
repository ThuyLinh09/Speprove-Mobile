package com.example.speprove.presentation.screens.register

import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.UiRequestState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RegisterUiStateTest {
    private val form = RegisterUiState(
        fullName = "Minh An",
        email = "  Minh.An@Example.COM ",
        password = "Abcd1234",
        confirmPassword = "Abcd1234"
    )

    @Test
    fun completedFormAllowsRegistrationWithNormalizedEmail() {
        assertEquals("minh.an@example.com", form.normalizedEmail)
        assertTrue(form.isRegisterEnable)
    }

    @Test
    fun everyRegistrationFieldIsRequired() {
        assertFalse(form.copy(fullName = "   ").isRegisterEnable)
        assertFalse(form.copy(email = "   ").isRegisterEnable)
        assertFalse(form.copy(password = "").isRegisterEnable)
        assertFalse(form.copy(confirmPassword = "").isRegisterEnable)
    }

    @Test
    fun anyUnresolvedFieldErrorBlocksRegistration() {
        assertFalse(form.copy(fullNameError = R.string.register_full_name_too_long).isRegisterEnable)
        assertFalse(form.copy(emailError = R.string.login_email_invalid).isRegisterEnable)
        assertFalse(form.copy(passwordError = R.string.account_password_rule).isRegisterEnable)
        assertFalse(form.copy(confirmPasswordError = R.string.password_mismatch).isRegisterEnable)
    }

    @Test
    fun retryAllowedOnlyAfterCooldownExpires() {
        val limited = form.copy(
            registerState = UiRequestState.Error(AppException.TooManyRequests(60)),
            retrySeconds = 60
        )

        assertFalse(limited.isRegisterEnable)
        assertTrue(limited.copy(retrySeconds = 0).isRegisterEnable)
    }

    @Test
    fun pendingRequestBlocksDuplicateRegistrationButNetworkFailureAllowsRetry() {
        val pending = form.copy(registerState = UiRequestState.Loading)
        val failed = pending.copy(registerState = UiRequestState.Error(AppException.NetworkUnavailable))

        assertFalse(pending.isRegisterEnable)
        assertTrue(failed.isRegisterEnable)
    }

    @Test
    fun successfulRequestBlocksResubmissionBeforeOtpScreenOpens() {
        assertFalse(form.copy(registerState = UiRequestState.Success).isRegisterEnable)
    }
}
