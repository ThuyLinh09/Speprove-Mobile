@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.presentation.screens.register

import androidx.lifecycle.SavedStateHandle
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.GoogleLoginParams
import com.example.speprove.domain.params.auth.RegisterParams
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.testing.MainDispatcherRule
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
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever

class RegisterVMTest {
    @get:Rule val main = MainDispatcherRule()
    private val auth = mock<AuthUseCase>()
    private val params = RegisterParams("an@example.com", "Minh An", "Abcd1234", "Abcd1234")

    private fun registerForm() = RegisterVM(auth, SavedStateHandle()).apply {
        onFullNameChange("  Minh An  ")
        onEmailChange(" AN@Example.com ")
        onPasswordChange(params.password)
        onConfirmPasswordChange(params.confirmPassword)
    }

    @Test
    fun registrationTrimsNameNormalizesEmailAndUsesServerCooldown() = main.runEmailTest {
        whenever(auth.register(params)).thenReturn(45)
        val vm = registerForm()
        vm.register()
        vm.register()
        runCurrent()

        verify(auth).register(params)
        verifyNoMoreInteractions(auth)
        val state = vm.uiState.value
        assertEquals(UiRequestState.Success, state.registerState)
        assertEquals(params.email, state.email)
        assertEquals(45_000L, state.otpResendAvailableAt)
        assertFalse(state.signedInWithGoogle)
    }

    @Test
    fun nameLimitsApplyAfterTrimming() = runTest {
        val vm = registerForm()
        vm.onFullNameChange("   ")
        vm.register()
        assertEquals(R.string.register_full_name_required, vm.uiState.value.fullNameError)
        vm.onFullNameChange("A".repeat(57))
        vm.register()
        assertEquals(R.string.register_full_name_too_long, vm.uiState.value.fullNameError)
        runCurrent()
        verifyNoInteractions(auth)

        vm.onFullNameChange(" " + "B".repeat(56) + " ")
        assertTrue(vm.uiState.value.isRegisterEnable)
    }

    @Test
    fun changingPasswordInvalidatesPreviousConfirmationUntilItMatches() = runTest {
        val vm = registerForm()
        vm.onPasswordChange("Updated123")
        assertEquals(R.string.password_mismatch, vm.uiState.value.confirmPasswordError)
        vm.register()
        runCurrent()
        verifyNoInteractions(auth)

        vm.onConfirmPasswordChange("Updated123")
        assertTrue(vm.uiState.value.isRegisterEnable)
    }

    @Test
    fun duplicateEmailErrorClearsAfterEmailIsEdited() = runTest {
        whenever(auth.register(params)).thenAnswer { throw AppException.DuplicateEntry }
        val vm = registerForm()
        vm.register()
        runCurrent()
        assertEquals(UiRequestState.Error(AppException.DuplicateEntry), vm.uiState.value.registerState)

        vm.onEmailChange("other@example.com")
        assertEquals(UiRequestState.Idle, vm.uiState.value.registerState)
        assertTrue(vm.uiState.value.isRegisterEnable)
    }

    @Test
    fun googleSignUpSkipsEmailOtp() = runTest {
        val vm = RegisterVM(auth, SavedStateHandle())
        vm.loginWithGoogle("google-token")
        runCurrent()

        verify(auth).loginWithGoogle(GoogleLoginParams("google-token"))
        verifyNoMoreInteractions(auth)
        assertTrue(vm.uiState.value.signedInWithGoogle)
        assertEquals(UiRequestState.Success, vm.uiState.value.registerState)
        assertEquals(0L, vm.uiState.value.otpResendAvailableAt)
    }
}
