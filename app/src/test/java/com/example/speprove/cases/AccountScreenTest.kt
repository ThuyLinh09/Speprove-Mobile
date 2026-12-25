package com.example.speprove.cases

import androidx.compose.runtime.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.lifecycle.SavedStateHandle
import com.example.speprove.R
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.domain.params.auth.ChangePasswordParams
import com.example.speprove.domain.params.auth.LoginParams
import com.example.speprove.domain.params.voice.UpdateSelectedVoiceParams
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.navigation.AppDestinations
import com.example.speprove.presentation.common.navigation.BottomNavigationBar
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.screens.account.AccountScreen
import com.example.speprove.presentation.screens.account.AccountVM
import com.example.speprove.domain.models.forecast.ForecastFilter
import com.example.speprove.presentation.screens.forecast.components.ForecastsBody
import com.example.speprove.presentation.screens.login.LoginScreen
import com.example.speprove.presentation.screens.login.LoginVM
import com.example.speprove.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*
import org.robolectric.RuntimeEnvironment

class AccountScreenTest : ComposeCase() {
    private val auth = mock<AuthUseCase>()
    private val profiles = mock<AccountUseCase>()
    private val voices = mock<VoiceUseCase>()
    private val storage = mock<TokenStorage>()
    private val original = user().copy(avatarUrl = "file:///avatar.png", selectedVoiceId = "v1")
    private lateinit var vm: AccountVM

    @Before
    fun setup() {
        runBlocking {
            whenever(voices.getListVoice()).thenReturn(listOf(
                Voice("v1", "Alex", 1, "en-US", true), Voice("v2", "Sam", 1, "en-GB", false)))
            whenever(profiles.getProfile()).thenReturn(original)
        }
        whenever(storage.accountSessionGeneration()).thenReturn(1L)
        whenever(storage.clearSessionIfCurrent(1L)).thenReturn(true)
        vm = track(AccountVM(storage, voices, profiles, auth, RuntimeEnvironment.getApplication()))
    }

    @Composable
    private fun Profile() {
        AccountScreen({}, {}, {}, accountVM = vm)
    }

    private fun edit() = icon(R.string.edit_profile).performClick()

    private fun avatar() = ui.onNode(SemanticsMatcher("Edit avatar") {
        it.config.getOrNull(SemanticsActions.OnClick)?.label == label(R.string.edit_avatar)
    }).performClick()

    @Test
    fun `TC-AND-UI-049 email is visible but cannot be edited`() {
        render { Profile() }
        text(original.email).assertExists()
        edit()
        ui.onAllNodes(hasSetTextAction() and hasText(original.email)).assertCountEquals(0)
        field().assertTextContains(original.fullName)
        avatar()
        node(R.string.profile_pick_avatar).assertExists()
    }

    @Test
    fun `TC-AND-UI-050 cancel then save name without changing avatar or email`() {
        val updated = original.copy(fullName = "An")
        runBlocking { whenever(profiles.updateProfile("An", null, false)).thenReturn(updated) }
        render { Profile() }
        edit()
        field().performTextReplacement("An")
        click(R.string.cancel)
        edit()
        field().assertTextContains(original.fullName)
        field().performTextReplacement("An")
        click(R.string.save)
        settle()
        text("An").assertExists()
        assertEquals(updated, vm.uiState.value.account)
        runBlocking { verify(profiles).updateProfile("An", null, false) }
    }

    @Test
    fun `TC-AND-UI-051 avatar removal takes effect only after saving`() {
        val removed = original.copy(avatarUrl = "")
        runBlocking { whenever(profiles.updateProfile(null, null, true)).thenReturn(removed) }
        render { Profile() }
        edit()
        avatar()
        click(R.string.profile_remove_avatar)
        settle()
        node(R.string.profile_avatar_removal_pending).assertExists()
        assertEquals(original, vm.uiState.value.account)
        click(R.string.save)
        settle()
        assertEquals(removed, vm.uiState.value.account)
        edit()
        avatar()
        node(R.string.profile_pick_avatar).assertExists()
        node(R.string.profile_view_avatar).assertDoesNotExist()
    }

    @Test
    fun `TC-AND-UI-024 previewing a voice does not select it until saved`() {
        runBlocking { whenever(voices.getSampleAudioUrl("v2")).thenReturn("file:///sample.mp3") }
        render { Profile() }
        click(R.string.settings_voice)
        ui.onNodeWithContentDescription(label(R.string.voice_play_sample, "Sam")).performClick()
        runBlocking { verify(voices).getSampleAudioUrl("v2") }
        node(R.string.save).assertIsNotEnabled()
        assertEquals("v1", vm.uiState.value.selectedVoiceId)
        text("Sam").performClick()
        click(R.string.save)
        settle()
        runBlocking { verify(voices).updateSelectedVoice(UpdateSelectedVoiceParams("v2")) }
        click(R.string.settings_voice)
        ui.onNode(hasText("Sam") and isSelected()).assertExists()
    }

    @Test
    fun `TC-AND-UI-043 invalid login fields show errors on blur and prevent requests`() {
        val login = track(LoginVM(auth, SavedStateHandle()))
        render { LoginScreen({}, login, {}, {}) }
        field().performTextInput("an@")
        field(1).performClick().performTextInput("Abcd1234")
        node(R.string.login_email_invalid).assertExists()
        action(R.string.login).assertIsNotEnabled()
        field().performTextReplacement(original.email)
        field(1).performTextClearance()
        field().performClick()
        node(R.string.login_password_required).assertExists()
        action(R.string.login).assertIsNotEnabled()
        verifyNoInteractions(auth)
    }

    @Test
    fun `TC-AND-UI-042 successful login hands off to forecast and shows matching profile`() {
        val login = track(LoginVM(auth, SavedStateHandle()))
        var loggedIn by mutableStateOf(false)
        var tab by mutableStateOf(AppDestinations.FORECAST)
        render {
            if (!loggedIn) LoginScreen({ loggedIn = true }, login, {}, {})
            else androidx.compose.foundation.layout.Box {
                if (tab == AppDestinations.PROFILE) Profile()
                else ForecastsBody(PagedListState(filter = ForecastFilter(), hasLoaded = true), {})
                BottomNavigationBar(tab.route) { tab = it }
            }
        }
        field().performTextInput(original.email)
        field(1).performTextInput("Abcd1234")
        action(R.string.login).performClick()
        ui.onNode(hasText(label(R.string.forecast_collection)) and isHeading()).assertExists()
        runBlocking { verify(auth).login(LoginParams(original.email, "Abcd1234")) }
        click(R.string.account)
        text(original.fullName).assertExists()
        text(original.email).assertExists()
    }

    @Test
    fun `TC-AND-UI-052 changing password ends session and requires the new password`() {
        var password = "Abcd1234"
        runBlocking {
            whenever(auth.changePassword(any())).thenAnswer {
                val params = it.getArgument<ChangePasswordParams>(0)
                assertEquals(password, params.currentPassword)
                assertEquals(params.newPassword, params.confirmPassword)
                password = params.newPassword
            }
            whenever(auth.login(any())).thenAnswer {
                if (it.getArgument<LoginParams>(0).password != password) throw AppException.InvalidCredentials
            }
        }
        val login = track(LoginVM(auth, SavedStateHandle()))
        var showLogin by mutableStateOf(false)
        render {
            if (showLogin) LoginScreen({}, login, {}, {})
            else AccountScreen({ showLogin = true }, {}, {}, accountVM = vm)
        }
        click(R.string.change_password)
        field().performTextInput("Abcd1234")
        field(1).performTextInput("Changed123")
        field(2).performTextInput("Changed123")
        click(R.string.save)
        settle()
        verify(storage).clearSessionIfCurrent(1L)
        field().performTextInput(original.email)
        field(1).performTextInput("Abcd1234")
        action(R.string.login).performClick()
        node(R.string.error_invalid_credentials).assertExists()
        field(1).performTextReplacement("Changed123")
        action(R.string.login).performClick()
        settle()
        assertEquals(UiRequestState.Success, login.uiState.value.loginState)
    }
}
