@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.cases

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.data.remote.dto.auth.TokenResponse
import com.example.speprove.data.repositoryImpl.AuthRepositoryImpl
import com.example.speprove.domain.params.account.UpdateProfileParams
import com.example.speprove.domain.params.auth.LoginParams
import com.example.speprove.domain.repository.AccountRepository
import com.example.speprove.domain.repository.AuthRepository
import com.example.speprove.domain.repository.FileRepository
import com.example.speprove.domain.repository.NotificationRepository
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.useCases.NotificationUseCase
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.login.LoginVM
import com.example.speprove.presentation.screens.notification.NotificationVM
import com.example.speprove.testing.*
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.*

class AccountFlowTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun `TC-AND-INT-001 login normalizes the email and ignores duplicate submissions`() = runTest {
        val repo = mock<AuthRepository>()
        val vm = LoginVM(AuthUseCase(repo), SavedStateHandle())
        vm.onEmailChange(" An@Example.com ")
        vm.onPasswordChange("Abcd1234")
        vm.login()
        vm.login()
        assertEquals(UiRequestState.Loading, vm.uiState.value.loginState)
        runCurrent()
        verify(repo).login(LoginParams("an@example.com", "Abcd1234"))
        verifyNoMoreInteractions(repo)
        assertEquals(UiRequestState.Success, vm.uiState.value.loginState)
    }

    @Test
    fun `TC-AND-INT-003 removing avatar alone sends no name or upload`() = runTest {
        val accounts = mock<AccountRepository>()
        val files = mock<FileRepository>()
        val params = UpdateProfileParams(null, null, true)
        whenever(accounts.updateProfile(params)).thenReturn(user().copy(avatarUrl = ""))
        val result = AccountUseCase(accounts, files).updateProfile(null, null, true)
        verify(accounts).updateProfile(params)
        verifyNoInteractions(files)
        assertEquals("Minh An", result.fullName)
        assertEquals("", result.avatarUrl)
    }

    @Test
    fun `TC-AND-INT-016 marking all read refreshes both filters and badge`() = runTest {
        val repo = mock<NotificationRepository>()
        var inbox = notices()
        whenever(repo.updates()).thenReturn(emptyFlow())
        whenever(repo.getUnreadCount()).thenAnswer { inbox.count { it.unread } }
        whenever(repo.getNotifications(any(), any(), any())).thenAnswer { call ->
            val unreadOnly = call.getArgument<Boolean>(2)
            pageOf(*inbox.filter { !unreadOnly || it.unread }.toTypedArray())
        }
        whenever(repo.markAllRead()).thenAnswer { inbox = inbox.map { it.copy(unread = false) } }
        val vm = NotificationVM(NotificationUseCase(repo))
        vm.observe(true)
        runCurrent()
        assertEquals(2, vm.unreadCount.value)
        vm.markAllRead()
        runCurrent()
        verify(repo).markAllRead()
        assertEquals(0, vm.unreadCount.value)
        vm.filter(true)
        runCurrent()
        assertTrue(vm.list.value.items.isEmpty())
        vm.filter(false)
        runCurrent()
        assertEquals(3, vm.list.value.items.size)
        assertFalse(vm.list.value.items.any { it.unread })
        vm.viewModelScope.cancel()
    }

    @Test
    fun `TC-AND-INT-019 rejected credentials never reveal whether the email exists`() = runTest {
        val api = mock<ApiInterface>()
        val storage = mock<TokenStorage>()
        whenever(api.login(any())).thenAnswer {
            retrofit2.Response.error<ApiResponse<TokenResponse>>(401,
                """{"errorCode":"ACC_003","message":"Invalid credentials"}""".toResponseBody())
        }
        val vm = LoginVM(AuthUseCase(AuthRepositoryImpl(api, storage, mock())), SavedStateHandle())
        for (email in listOf("an@example.com", "unknown@example.com")) {
            vm.onEmailChange(email)
            vm.onPasswordChange("Wrong1234")
            vm.login()
            runCurrent()
            verify(api).login(LoginParams(email, "Wrong1234"))
            val error = vm.uiState.value.loginState as UiRequestState.Error
            assertEquals(R.string.error_invalid_credentials, ErrorMessageProvider.get(error.exception))
        }
        verifyNoInteractions(storage)
    }
}
