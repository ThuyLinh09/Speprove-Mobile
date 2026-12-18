@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.presentation.screens.account

import android.content.Context
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.domain.params.auth.ChangePasswordParams
import com.example.speprove.domain.params.auth.SetPasswordParams
import com.example.speprove.domain.params.voice.UpdateSelectedVoiceParams
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever

class AccountVMTest {
    @get:Rule val main = MainDispatcherRule()
    private val storage = mock<TokenStorage>()
    private val accounts = mock<AccountUseCase>()
    private val auth = mock<AuthUseCase>()
    private val voices = mock<VoiceUseCase>()
    private val context = mock<Context>()
    private val profile = Account(
        id = "account-1",
        fullName = "Minh An",
        email = "an@example.com",
        avatarUrl = "https://example.com/avatar.png",
        status = "ACTIVE",
        createdAt = "2026-01-01",
        selectedVoiceId = null,
        balance = 20,
        hasPassword = true
    )
    private val password = "Updated123"
    private val change = ChangePasswordParams("Abcd1234", password, password)

    private val defaultVoice = Voice("v1", "Alex", 1, "en-US", true)
    private val otherVoice = Voice("v2", "Sam", 1, "en-GB", false)

    private suspend fun TestScope.loadedAccount(
        account: Account = profile,
        availableVoices: List<Voice> = emptyList()
    ): AccountVM {
        whenever(storage.accountSessionGeneration()).thenReturn(1L)
        whenever(accounts.getProfile()).thenReturn(account)
        whenever(voices.getListVoice()).thenReturn(availableVoices)
        whenever(context.getString(any<Int>())).thenReturn("Message")
        val vm = AccountVM(storage, voices, accounts, auth, context)
        vm.loadProfile()
        runCurrent()
        assertEquals(account, vm.uiState.value.account)
        return vm
    }

    @Test
    fun invalidNamesAndEmptyChangesDoNotUpdateTheProfile() = runTest {
        val vm = loadedAccount()
        vm.updateProfile("   ", null, false)
        vm.updateProfile("A".repeat(57), null, false)
        vm.updateProfile(null, null, false)
        runCurrent()

        verify(accounts).getProfile()
        verifyNoMoreInteractions(accounts)
        assertEquals(profile, vm.uiState.value.account)
    }

    @Test
    fun nameChangeKeepsAvatarAndUsesProfileReturnedByServer() = runTest {
        val vm = loadedAccount()
        val renamed = profile.copy(fullName = "An", balance = 25)
        whenever(accounts.updateProfile("An", null, false)).thenReturn(renamed)
        vm.updateProfile("  An  ", null, false)
        vm.updateProfile("Another", null, false)
        runCurrent()

        verify(accounts).updateProfile("An", null, false)
        assertEquals(renamed, vm.uiState.value.account)
        assertEquals(UiRequestState.Success, vm.uiState.value.profileUpdateState)
    }

    @Test
    fun removingAvatarExplicitlyClearsImageAndPreservesOtherFields() = runTest {
        val vm = loadedAccount()
        val updated = profile.copy(avatarUrl = "")
        whenever(accounts.updateProfile(null, null, true)).thenReturn(updated)
        vm.updateProfile(null, null, true)
        runCurrent()

        assertEquals(updated, vm.uiState.value.account)
        verify(accounts).updateProfile(null, null, true)
    }

    @Test
    fun failedUpdatePreservesOriginalProfileAndCanBeRetried() = runTest {
        val vm = loadedAccount()
        val renamed = profile.copy(fullName = "An")
        whenever(accounts.updateProfile("An", null, false))
            .thenAnswer { throw AppException.NetworkUnavailable }
            .thenReturn(renamed)

        vm.updateProfile("An", null, false)
        runCurrent()
        assertEquals(profile, vm.uiState.value.account)
        assertEquals(UiRequestState.Error(AppException.NetworkUnavailable), vm.uiState.value.profileUpdateState)
        vm.resetProfileUpdateState()
        assertEquals(UiRequestState.Idle, vm.uiState.value.profileUpdateState)
        vm.updateProfile("An", null, false)
        runCurrent()
        assertEquals(renamed, vm.uiState.value.account)
    }

    @Test
    fun profileRefreshDuringFailedUpdateIsResumedAfterwards() = runTest {
        val vm = loadedAccount()
        val refreshed = profile.copy(balance = 50)
        whenever(accounts.getProfile()).thenReturn(refreshed)
        whenever(accounts.updateProfile("An", null, false)).thenAnswer { throw AppException.Conflict }

        vm.updateProfile("An", null, false)
        vm.loadProfile()
        vm.loadProfile()
        runCurrent()

        verify(accounts, times(2)).getProfile()
        assertEquals(refreshed, vm.uiState.value.account)
        assertEquals(UiRequestState.Error(AppException.Conflict), vm.uiState.value.profileUpdateState)
    }

    @Test
    fun existingPasswordRequiresCurrentPasswordAndValidConfirmation() = runTest {
        val vm = loadedAccount()
        vm.changePassword(null, password, password)
        vm.changePassword(change.currentPassword, password, "Different123")
        vm.changePassword(change.currentPassword, "Abc1234", "Abc1234")
        runCurrent()

        verifyNoInteractions(auth)
        assertEquals(UiRequestState.Idle, vm.uiState.value.passwordState)
    }

    @Test
    fun `TC-AND-INT-004 initial password keeps session and enables password change`() = runTest {
        val password = "Abcd1234"
        val vm = loadedAccount(profile.copy(hasPassword = false))
        vm.changePassword(null, password, password)
        runCurrent()

        verify(auth).setPassword(SetPasswordParams(password, password))
        verify(auth, never()).changePassword(any())
        assertEquals(profile, vm.uiState.value.account)
        assertEquals(UiRequestState.Success, vm.uiState.value.passwordState)
        assertEquals(UiRequestState.Idle, vm.uiState.value.logoutState)
    }

    @Test
    fun uncertainInitialPasswordIsConfirmedByReloadingProfile() = runTest {
        val vm = loadedAccount(profile.copy(hasPassword = false))
        whenever(auth.setPassword(SetPasswordParams(password, password))).thenAnswer {
            throw AppException.ServiceTimeout
        }
        whenever(accounts.getProfile()).thenReturn(profile)
        vm.changePassword(null, password, password)
        runCurrent()

        assertEquals(profile, vm.uiState.value.account)
        assertEquals(UiRequestState.Success, vm.uiState.value.passwordState)
        assertEquals(UiRequestState.Idle, vm.uiState.value.logoutState)
    }

    @Test
    fun changingPasswordEndsOnlyTheCurrentSession() = runTest {
        val vm = loadedAccount()
        whenever(storage.clearSessionIfCurrent(1L)).thenReturn(true)
        vm.changePassword(change.currentPassword, password, password)
        runCurrent()

        verify(auth).changePassword(change)
        verify(storage).clearSessionIfCurrent(1L)
        assertEquals(UiRequestState.Success, vm.uiState.value.passwordState)
        assertEquals(UiRequestState.Success, vm.uiState.value.logoutState)
    }

    @Test
    fun wrongCurrentPasswordKeepsSessionActive() = runTest {
        val vm = loadedAccount()
        whenever(auth.changePassword(change)).thenAnswer { throw AppException.InvalidCurrentPassword }
        vm.changePassword(change.currentPassword, password, password)
        runCurrent()

        verify(storage).clearPendingPasswordCheck(1L)
        verify(storage, never()).clearSessionIfCurrent(1L)
        assertEquals(UiRequestState.Error(AppException.InvalidCurrentPassword), vm.uiState.value.passwordState)
        assertEquals(UiRequestState.Idle, vm.uiState.value.logoutState)
    }

    @Test
    fun passwordResponseForAnOlderSessionDoesNotLogOutNewAccount() = runTest {
        val vm = loadedAccount()
        whenever(storage.clearSessionIfCurrent(1L)).thenReturn(false)
        vm.changePassword(change.currentPassword, password, password)
        runCurrent()

        verify(auth).changePassword(change)
        verify(storage).clearSessionIfCurrent(1L)
        assertEquals(UiRequestState.Idle, vm.uiState.value.passwordState)
        assertEquals(UiRequestState.Idle, vm.uiState.value.logoutState)
    }

    @Test
    fun missingPreferredVoiceFallsBackToDefaultWithoutUpdatingServer() = runTest {
        val vm = loadedAccount(profile.copy(selectedVoiceId = "removed"), listOf(otherVoice, defaultVoice))
        assertEquals(defaultVoice.id, vm.uiState.value.selectedVoiceId)
        vm.selectVoice("removed")
        runCurrent()

        verify(voices, never()).updateSelectedVoice(any())
        verify(storage).saveSelectedVoiceId(defaultVoice.id, 1L)
    }

    @Test
    fun newVoiceIsPersistedOnlyAfterSuccessfulUpdate() = runTest {
        val vm = loadedAccount(profile.copy(selectedVoiceId = defaultVoice.id), listOf(defaultVoice, otherVoice))
        vm.selectVoice(otherVoice.id)
        assertEquals(defaultVoice.id, vm.uiState.value.selectedVoiceId)
        vm.selectVoice(otherVoice.id)
        runCurrent()

        verify(voices).updateSelectedVoice(UpdateSelectedVoiceParams(otherVoice.id))
        verify(storage).saveSelectedVoiceId(otherVoice.id, 1L)
        assertEquals(otherVoice.id, vm.uiState.value.selectedVoiceId)
        assertEquals(otherVoice.id, vm.uiState.value.account?.selectedVoiceId)
        assertEquals(UiRequestState.Success, vm.uiState.value.voiceUpdateState)
    }

    @Test
    fun `TC-AND-INT-015 unavailable voice refreshes catalog and preserves current selection`() = runTest {
        val vm = loadedAccount(profile.copy(selectedVoiceId = defaultVoice.id), listOf(defaultVoice, otherVoice))
        whenever(voices.getListVoice()).thenReturn(listOf(defaultVoice))
        whenever(voices.updateSelectedVoice(UpdateSelectedVoiceParams(otherVoice.id))).thenAnswer {
            throw AppException.NotFound
        }
        vm.selectVoice(otherVoice.id)
        runCurrent()

        assertEquals(UiRequestState.Error(AppException.NotFound), vm.uiState.value.voiceUpdateState)
        assertEquals(listOf(defaultVoice), vm.uiState.value.voices)
        assertEquals(defaultVoice.id, vm.uiState.value.selectedVoiceId)
        verify(storage, never()).saveSelectedVoiceId(otherVoice.id, 1L)
        vm.resetVoiceUpdateState()
        vm.loadProfile()
        runCurrent()
        assertEquals(defaultVoice.id, vm.uiState.value.selectedVoiceId)
    }

    @Test
    fun logoutCannotAffectANewerSession() = runTest {
        val vm = loadedAccount()
        whenever(storage.accountSessionGeneration()).thenReturn(2L)
        vm.logout()
        runCurrent()

        verifyNoInteractions(auth)
        assertEquals(UiRequestState.Idle, vm.uiState.value.logoutState)
    }

    @Test
    fun logoutIsSentOnceAndSucceedsAfterLocalSessionIsCleared() = runTest {
        val vm = loadedAccount()
        whenever(storage.accountSessionGeneration()).thenReturn(1L, null)
        vm.logout()
        vm.logout()
        runCurrent()

        verify(auth).logout()
        assertEquals(UiRequestState.Success, vm.uiState.value.logoutState)
    }

    @Test
    fun failedLogoutKeepsProfileAndAllowsDismissingMessage() = runTest {
        val vm = loadedAccount()
        whenever(auth.logout()).thenAnswer { throw AppException.NetworkUnavailable }
        vm.logout()
        runCurrent()

        assertEquals(UiRequestState.Error(AppException.NetworkUnavailable), vm.uiState.value.logoutState)
        assertEquals(profile, vm.uiState.value.account)
        assertEquals("Message", vm.uiState.value.snackbarMessage)
        vm.dismissSnackbar()
        assertNull(vm.uiState.value.snackbarMessage)
    }
}
