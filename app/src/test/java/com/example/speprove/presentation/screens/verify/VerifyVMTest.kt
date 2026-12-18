@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.presentation.screens.verify

import androidx.lifecycle.SavedStateHandle
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.OtpType
import com.example.speprove.domain.params.auth.ResendOtpParams
import com.example.speprove.domain.params.auth.VerifyParams
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.testing.MainDispatcherRule
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever

class VerifyVMTest {
    @get:Rule val main = MainDispatcherRule()
    private val auth = mock<AuthUseCase>()
    private val params = VerifyParams("an@example.com", "012345")

    private fun form(type: OtpType = OtpType.REGISTER) = VerifyVM(auth, SavedStateHandle()).apply {
        initialize(params.email, type, 0L)
        onOtpChange(params.otp)
    }

    @Test
    fun incompleteCodeCannotVerifyAndValidRegistrationIsSentOnlyOnce() = main.runClockTest {
        val vm = form()
        vm.onOtpChange("01234")
        vm.verify()
        runCurrent()
        verifyNoInteractions(auth)

        vm.onOtpChange(params.otp)
        vm.verify()
        vm.verify()
        runCurrent()
        verify(auth).verifyRegister(params)
        verifyNoMoreInteractions(auth)
        assertEquals(UiRequestState.Success, vm.uiState.value.requestState)
        assertEquals("", vm.uiState.value.otpText)
        assertNull(vm.resetToken)
    }

    @Test
    fun recoveryCodeIssuesTemporaryResetTokenThatCanBeCleared() = main.runClockTest {
        whenever(auth.verifyForgotPassword(params)).thenReturn("reset-token")
        val vm = form(OtpType.FORGOT_PASSWORD)
        advanceTimeBy(2_000)
        vm.verify()
        runCurrent()

        assertEquals(UiRequestState.Success, vm.uiState.value.requestState)
        assertEquals("reset-token", vm.resetToken)
        assertEquals(302_000L, vm.resetTokenExpiresAt)
        vm.clearResetToken()
        assertNull(vm.resetToken)
        assertEquals(0L, vm.resetTokenExpiresAt)
    }

    @Test
    fun invalidCodeCanBeCorrectedWithoutRestartingRegistration() = main.runClockTest {
        whenever(auth.verifyRegister(params)).thenAnswer { throw AppException.OtpInvalid }
        val vm = form()
        vm.verify()
        runCurrent()
        assertEquals(AppException.OtpInvalid, vm.uiState.value.error)

        vm.onOtpChange("234567")
        assertNull(vm.uiState.value.error)
        vm.verify()
        runCurrent()
        verify(auth).verifyRegister(params.copy(otp = "234567"))
        assertEquals(UiRequestState.Success, vm.uiState.value.requestState)
    }

    @Test
    fun expiredRegistrationRequiresRestartInsteadOfResending() = main.runClockTest {
        whenever(auth.verifyRegister(params)).thenAnswer { throw AppException.NotFound }
        val vm = form()
        vm.verify()
        runCurrent()
        vm.resendOtp()
        vm.verify()
        runCurrent()

        assertTrue(vm.uiState.value.registrationExpired)
        verify(auth).verifyRegister(params)
        verifyNoMoreInteractions(auth)
    }

    @Test
    fun resendClearsOldCodeAndRestartsOnlyResendCountdown() = main.runClockTest {
        val resend = ResendOtpParams(params.email, OtpType.FORGOT_PASSWORD)
        whenever(auth.resendOtp(resend)).thenReturn(60)
        val vm = form(OtpType.FORGOT_PASSWORD)
        vm.resendOtp()
        runCurrent()
        assertEquals("", vm.uiState.value.otpText)
        assertTrue(vm.uiState.value.otpResent)
        assertEquals(60, vm.uiState.value.resendSeconds)
        vm.onOtpChange("654321")
        assertFalse(vm.uiState.value.otpResent)
        assertTrue(vm.uiState.value.canVerify)
        vm.resendOtp()
        advanceUntilIdle()
        verify(auth).resendOtp(resend)
        assertTrue(vm.uiState.value.canResend)
    }

    @Test
    fun verificationLimitSurvivesRecreationAndBlocksBothRequestsUntilDeadline() = main.runClockTest {
        whenever(auth.verifyRegister(params)).thenAnswer { throw AppException.TooManyRequests(30) }
        val handle = SavedStateHandle()
        val vm = VerifyVM(auth, handle)
        vm.initialize(params.email, OtpType.REGISTER, 0L)
        vm.onOtpChange(params.otp)
        vm.verify()
        runCurrent()
        assertEquals(30, vm.uiState.value.verifySeconds)

        advanceTimeBy(29_500)
        val restored = VerifyVM(auth, handle)
        restored.initialize(params.email, OtpType.REGISTER, 0L)
        runCurrent()
        restored.onOtpChange(params.otp)
        assertEquals(1, restored.uiState.value.verifySeconds)
        assertFalse(restored.uiState.value.canResend)
        assertFalse(restored.uiState.value.canVerify)
        restored.resendOtp()
        restored.verify()
        advanceTimeBy(500)
        runCurrent()

        verify(auth).verifyRegister(params)
        verifyNoMoreInteractions(auth)
        assertTrue(restored.uiState.value.canVerify)
        assertTrue(restored.uiState.value.canResend)
    }
}
