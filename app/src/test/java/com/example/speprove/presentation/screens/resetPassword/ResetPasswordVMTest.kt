@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.presentation.screens.resetPassword

import androidx.lifecycle.SavedStateHandle
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.ResetPasswordParams
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.testing.MainDispatcherRule
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

class ResetPasswordVMTest {
    @get:Rule val main = MainDispatcherRule()
    private val auth = mock<AuthUseCase>()
    private val params = ResetPasswordParams("Updated123", "Updated123", "reset-token")

    private fun form() = ResetPasswordVM(auth, SavedStateHandle()).apply {
        resumeSession(60_000L)
        onNewPasswordChange(params.newPassword)
        onConfirmPasswordChange(params.confirmPassword)
    }

    @Test
    fun invalidPasswordsAreRejectedWithoutSubmittingToken() = main.runClockTest {
        val vm = form()
        vm.onNewPasswordChange("Abc1234")
        vm.onConfirmPasswordChange("Abc1234")
        vm.resetPassword(params.resetToken)
        assertEquals(R.string.account_password_rule, vm.uiState.value.newPasswordError)

        vm.onNewPasswordChange(params.newPassword)
        vm.resetPassword(params.resetToken)
        assertEquals(R.string.password_mismatch, vm.uiState.value.confirmPasswordError)
        runCurrent()
        verifyNoInteractions(auth)
        vm.pauseSession()
    }

    @Test
    fun successSubmitsOnceAndClearsBothPasswordFields() = main.runClockTest {
        val vm = form()
        vm.resetPassword(params.resetToken)
        vm.resetPassword(params.resetToken)
        runCurrent()

        verify(auth).resetPassword(params)
        assertEquals(UiRequestState.Success, vm.uiState.value.resetPasswordState)
        assertEquals("", vm.uiState.value.newPassword)
        assertEquals("", vm.uiState.value.confirmPassword)
    }

    @Test
    fun returningAfterExpiryClearsPasswordsAndPreventsSubmission() = main.runClockTest {
        val vm = form()
        vm.pauseSession()
        advanceTimeBy(60_000)
        vm.resumeSession(60_000L)
        vm.resetPassword(params.resetToken)
        runCurrent()

        assertTrue(vm.uiState.value.requiresNewCode)
        assertEquals("", vm.uiState.value.newPassword)
        verifyNoInteractions(auth)
    }

    @Test
    fun serverRejectingTokenImmediatelyRequiresAnotherCode() = main.runClockTest {
        whenever(auth.resetPassword(params)).thenAnswer { throw AppException.InvalidToken }
        val vm = form()
        vm.resetPassword(params.resetToken)
        runCurrent()
        assertTrue(vm.uiState.value.requiresNewCode)
        assertFalse(vm.uiState.value.canEdit)
        assertFalse(vm.uiState.value.resetUnconfirmed)
    }

    @Test
    fun timeoutRemainsUnconfirmedEvenAfterSessionExpires() = main.runClockTest {
        whenever(auth.resetPassword(params)).thenAnswer { throw AppException.ServiceTimeout }
        val vm = form()
        vm.resetPassword(params.resetToken)
        runCurrent()
        assertTrue(vm.uiState.value.resetUnconfirmed)
        assertFalse(vm.uiState.value.requiresNewCode)

        advanceTimeBy(60_000)
        runCurrent()
        assertTrue(vm.uiState.value.requiresNewCode)
        assertTrue(vm.uiState.value.resetUnconfirmed)
    }

    @Test
    fun shortRateLimitAllowsRetryWithinOriginalSession() = main.runClockTest {
        whenever(auth.resetPassword(params)).thenAnswer { throw AppException.TooManyRequests(10) }
        val vm = form()
        vm.resetPassword(params.resetToken)
        runCurrent()
        assertEquals(10, vm.uiState.value.retrySeconds)
        vm.resetPassword(params.resetToken)
        advanceTimeBy(10_000)
        runCurrent()
        verify(auth).resetPassword(params)
        assertTrue(vm.uiState.value.canSubmit)
        vm.pauseSession()
    }

    @Test
    fun retryAtTokenExpiryRequiresNewCodeEvenAfterCooldown() = main.runClockTest {
        whenever(auth.resetPassword(params)).thenAnswer { throw AppException.TooManyRequests(60) }
        val vm = form()
        vm.resetPassword(params.resetToken)
        runCurrent()
        assertTrue(vm.uiState.value.requiresNewCode)
        assertEquals(60, vm.uiState.value.retrySeconds)
        advanceTimeBy(60_000)
        runCurrent()
        assertEquals(0, vm.uiState.value.retrySeconds)
        assertFalse(vm.uiState.value.canSubmit)
    }
}
