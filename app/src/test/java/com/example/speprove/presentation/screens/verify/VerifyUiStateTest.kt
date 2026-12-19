package com.example.speprove.presentation.screens.verify

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.OtpType
import com.example.speprove.presentation.common.UiRequestState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerifyUiStateTest {
    private val form = VerifyUiState(email = "an@example.com", otpText = "012345")

    @Test
    fun `TC-AND-UNIT-003 verification requires exactly six ascii digits and allows leading zero`() {
        assertTrue(form.canVerify)
        assertFalse(form.copy(otpText = "12345").canVerify)
        assertFalse(form.copy(otpText = "1234567").canVerify)
        assertFalse(form.copy(otpText = "12345a").canVerify)
        assertFalse(form.copy(otpText = "１２３４５６").canVerify)
    }

    @Test
    fun `TC-AND-UNIT-004 resend cooldown allows verification but blocks resending until zero`() {
        val waiting = form.copy(resendSeconds = 1)

        assertTrue(waiting.canVerify)
        assertFalse(waiting.canResend)
        assertTrue(waiting.copy(resendSeconds = 0, otpText = "").canResend)
    }

    @Test
    fun `TC-AND-UNIT-004 verification lock blocks both actions and preserves separate resend cooldown`() {
        val locked = form.copy(verifySeconds = 1, resendSeconds = 0)

        assertTrue(locked.verificationLocked)
        assertFalse(locked.canVerify)
        assertFalse(locked.canResend)
        assertTrue(locked.copy(verifySeconds = 0).canResend)

        val waitingToResend = locked.copy(verifySeconds = 0, resendSeconds = 10)
        assertTrue(waitingToResend.canVerify)
        assertFalse(waitingToResend.canResend)
    }

    @Test
    fun missingEmailAndPendingOrCompletedRequestsBlockOtpActions() {
        assertActionsDisabled(form.copy(email = "   "))
        assertActionsDisabled(form.copy(requestState = UiRequestState.Loading))
        assertActionsDisabled(form.copy(requestState = UiRequestState.Success))
    }

    @Test
    fun missingRegistrationRequiresStartingOverButDoesNotClosePasswordRecovery() {
        val expired = form.copy(requestState = UiRequestState.Error(AppException.NotFound))

        assertTrue(expired.registrationExpired)
        assertFalse(expired.alreadyVerified)
        assertActionsDisabled(expired)
        assertFalse(expired.copy(type = OtpType.FORGOT_PASSWORD).registrationClosed)
    }

    @Test
    fun conflictClosesAnAlreadyVerifiedRegistrationOnly() {
        val verified = form.copy(requestState = UiRequestState.Error(AppException.Conflict))

        assertTrue(verified.alreadyVerified)
        assertFalse(verified.registrationExpired)
        assertActionsDisabled(verified)
        assertFalse(verified.copy(type = OtpType.FORGOT_PASSWORD).registrationClosed)
    }

    private fun assertActionsDisabled(state: VerifyUiState) {
        assertFalse(state.canEdit)
        assertFalse(state.canVerify)
        assertFalse(state.canResend)
    }
}
