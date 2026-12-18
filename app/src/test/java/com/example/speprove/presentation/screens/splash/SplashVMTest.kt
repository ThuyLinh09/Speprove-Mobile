package com.example.speprove.presentation.screens.splash

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class SplashVMTest {
    @get:Rule val main = MainDispatcherRule()
    private val auth = mock<AuthUseCase>()

    @Test
    fun activeSessionOpensMainScreen() = runTest {
        whenever(auth.checkAuth()).thenReturn(true)
        val vm = SplashVM(auth)

        assertEquals(SplashUiState.Main, vm.uiState.first { it != SplashUiState.Loading })
    }

    @Test
    fun missingSessionOpensLoginScreen() = runTest {
        whenever(auth.checkAuth()).thenReturn(false)
        val vm = SplashVM(auth)

        assertEquals(SplashUiState.Login, vm.uiState.first { it != SplashUiState.Loading })
    }

    @Test
    fun networkFailureAllowsOneRetryWithoutForcingLogout() = runTest {
        whenever(auth.checkAuth()).thenAnswer { throw AppException.NetworkUnavailable }.thenReturn(true)
        val vm = SplashVM(auth)
        assertEquals(
            SplashUiState.Error(AppException.NetworkUnavailable),
            vm.uiState.first { it != SplashUiState.Loading }
        )

        vm.retry()
        vm.retry()
        assertEquals(SplashUiState.Main, vm.uiState.first { it != SplashUiState.Loading })
        verify(auth, times(2)).checkAuth()
    }
}
