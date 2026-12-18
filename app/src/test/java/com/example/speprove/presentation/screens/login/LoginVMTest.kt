@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.presentation.screens.login

import androidx.lifecycle.SavedStateHandle
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.GoogleLoginParams
import com.example.speprove.domain.params.auth.LoginParams
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.testing.MainDispatcherRule
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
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

class LoginVMTest {
    @get:Rule val main = MainDispatcherRule()
    private val auth = mock<AuthUseCase>()
    private val params = LoginParams("an@example.com", "Abcd1234")

    private fun loginForm() = LoginVM(auth, SavedStateHandle()).apply {
        onEmailChange("  An@Example.COM ")
        onPasswordChange(params.password)
    }

    @Test
    fun invalidFieldsBlockRequestUntilCorrected() = runTest {
        val vm = LoginVM(auth, SavedStateHandle())
        vm.onEmailChange("an@")
        vm.login()
        runCurrent()

        assertEquals(R.string.login_email_invalid, vm.uiState.value.emailError)
        assertEquals(R.string.login_password_required, vm.uiState.value.passwordError)
        verifyNoInteractions(auth)

        vm.onEmailChange(params.email)
        vm.onPasswordChange(params.password)
        assertTrue(vm.uiState.value.isLoginEnable)
    }

    @Test
    fun repeatedSubmissionsSendNormalizedCredentialsOnlyOnce() = runTest {
        val vm = loginForm()
        vm.login()
        assertEquals(UiRequestState.Loading, vm.uiState.value.loginState)
        vm.login()
        vm.loginWithGoogle("another-provider")
        runCurrent()
        vm.login()
        runCurrent()

        assertEquals(UiRequestState.Success, vm.uiState.value.loginState)
        verify(auth).login(params)
        verifyNoMoreInteractions(auth)
    }

    @Test
    fun editingPasswordClearsRejectedCredentialsAndAllowsRetry() = runTest {
        whenever(auth.login(params)).thenAnswer { throw AppException.InvalidCredentials }
        val vm = loginForm()
        vm.login()
        runCurrent()
        assertEquals(UiRequestState.Error(AppException.InvalidCredentials), vm.uiState.value.loginState)

        vm.onPasswordChange("Updated123")
        assertEquals(UiRequestState.Idle, vm.uiState.value.loginState)
        vm.login()
        runCurrent()
        verify(auth).login(params.copy(password = "Updated123"))
        assertEquals(UiRequestState.Success, vm.uiState.value.loginState)
    }

    @Test
    fun rateLimitFollowsNormalizedEmailAndExpiresOnTime() = main.runEmailTest {
        whenever(auth.login(params)).thenAnswer { throw AppException.TooManyRequests(60) }
        val vm = loginForm()
        vm.login()
        runCurrent()
        assertEquals(60, vm.uiState.value.retrySeconds)

        vm.onEmailChange("other@example.com")
        assertTrue(vm.uiState.value.isLoginEnable)
        advanceTimeBy(59_001)
        vm.onEmailChange(" AN@example.com ")
        assertEquals(1, vm.uiState.value.retrySeconds)
        vm.login()
        runCurrent()
        assertFalse(vm.uiState.value.isLoginEnable)
        verify(auth).login(params)

        advanceTimeBy(999)
        runCurrent()
        assertTrue(vm.uiState.value.isLoginEnable)
    }

    @Test
    fun googleLoginDoesNotNeedPasswordAndIgnoresLateFailureCallback() = runTest {
        val vm = LoginVM(auth, SavedStateHandle())
        vm.googleSignInFailed()
        assertEquals(UiRequestState.Error(AppException.ExternalService), vm.uiState.value.loginState)
        vm.loginWithGoogle("google-token")
        vm.googleSignInFailed()
        runCurrent()

        verify(auth).loginWithGoogle(GoogleLoginParams("google-token"))
        assertEquals(UiRequestState.Success, vm.uiState.value.loginState)
    }

    @Test
    fun resetFormKeepsEmailButClearsPasswordAndErrors() = runTest {
        val vm = loginForm()
        vm.onPasswordChange("short")
        vm.login()
        vm.resetForm()

        assertEquals(params.email, vm.uiState.value.normalizedEmail)
        assertEquals("", vm.uiState.value.password)
        assertNull(vm.uiState.value.passwordError)
        assertFalse(vm.uiState.value.isLoginEnable)
    }
}
