@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.presentation.screens.forgotPassword

import androidx.lifecycle.SavedStateHandle
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.ForgotPasswordParams
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.testing.MainDispatcherRule
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

class ForgotPasswordVMTest {
    @get:Rule val main = MainDispatcherRule()
    private val auth = mock<AuthUseCase>()
    private val savedState = SavedStateHandle()
    private val params = ForgotPasswordParams("an@example.com")

    @Test
    fun invalidEmailDoesNotSendOtp() = runTest {
        val vm = ForgotPasswordVM(auth, savedState)
        vm.onEmailChange("an@")
        vm.send()
        runCurrent()

        assertEquals(R.string.login_email_invalid, vm.uiState.value.emailError)
        verifyNoInteractions(auth)
        vm.onEmailChange(params.email)
        assertTrue(vm.uiState.value.canSend)
    }

    @Test
    fun sendingLocksRecipientAndKeepsOtpDeadlineWhenScreenIsRecreated() = main.runEmailTest {
        whenever(auth.forgotPassword(params)).thenReturn(60)
        val vm = ForgotPasswordVM(auth, savedState)
        vm.onEmailChange(" An@example.COM ")
        vm.send()
        vm.onEmailChange("other@example.com")
        vm.send()
        runCurrent()
        verify(auth).forgotPassword(params)
        assertEquals(params.email, vm.uiState.value.email)
        assertEquals(UiRequestState.Success, vm.uiState.value.forgotPasswordState)
        assertEquals(60_000L, vm.uiState.value.otpResendAvailableAt)

        advanceTimeBy(15_000)
        val restored = ForgotPasswordVM(auth, savedState)
        restored.onEmailChange(params.email)
        assertEquals(45, restored.uiState.value.retrySeconds)
        assertFalse(restored.uiState.value.canSend)
        advanceUntilIdle()
        assertTrue(restored.uiState.value.canSend)
    }

    @Test
    fun unknownAccountStaysOnEmailFormAndAllowsCorrection() = runTest {
        whenever(auth.forgotPassword(params)).thenAnswer { throw AppException.NotFound }
        val vm = ForgotPasswordVM(auth, savedState)
        vm.onEmailChange(params.email)
        vm.send()
        runCurrent()

        assertEquals(UiRequestState.Error(AppException.NotFound), vm.uiState.value.forgotPasswordState)
        assertEquals(0L, vm.uiState.value.otpResendAvailableAt)
        vm.onEmailChange("other@example.com")
        assertEquals(UiRequestState.Idle, vm.uiState.value.forgotPasswordState)
        assertTrue(vm.uiState.value.canSend)
    }

    @Test
    fun sendingLimitOnlyBlocksTheAffectedEmail() = main.runEmailTest {
        whenever(auth.forgotPassword(params)).thenAnswer { throw AppException.TooManyRequests(10) }
        val vm = ForgotPasswordVM(auth, savedState)
        vm.onEmailChange(params.email)
        vm.send()
        runCurrent()
        assertEquals(10, vm.uiState.value.retrySeconds)
        vm.onEmailChange("other@example.com")
        assertTrue(vm.uiState.value.canSend)
        vm.onEmailChange("AN@EXAMPLE.COM")
        assertFalse(vm.uiState.value.canSend)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.canSend)
    }
}
