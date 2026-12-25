@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.cases

import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.audio.*
import com.example.speprove.data.local.PendingVoiceRoomCreation
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.models.pagination.Pagination
import com.example.speprove.domain.models.voiceRoom.*
import com.example.speprove.domain.params.voiceRoom.*
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.VoiceRoomUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.navigation.VoiceRoomNavigationState
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomVM
import com.example.speprove.presentation.screens.voiceRoomDetail.*
import com.example.speprove.testing.*
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.*

class RoomRecoveryTest {
    @get:Rule val main = MainDispatcherRule()
    private val rooms = mock<VoiceRoomUseCase>()
    private val profile = mock<AccountUseCase>()
    private val pending = mock<PendingVoiceRoomCreation>()
    private val tokens = mock<TokenStorage>()
    private val navigation = VoiceRoomNavigationState()
    private val events = MutableSharedFlow<VoiceRoomRealtimeEvent>()
    private val marked = mutableSetOf<String>()
    private val travel = room()
    private val mine = travel.copy(id = "mine", host = VoiceRoomHost("an", "An", null))
    private val audio = mock<VoiceRoomAudioClient>()
    private val sound = MutableStateFlow(VoiceRoomAudioState())

    private fun access(room: VoiceRoom) = VoiceRoomConnection(room, "token", "wss://room.test", null)

    private suspend fun TestScope.lobby(): VoiceRoomVM {
        whenever(rooms.getActiveRooms(any())).thenReturn(pageOf(travel))
        whenever(rooms.observeLobby()).thenReturn(events)
        whenever(profile.getAccountId()).thenReturn("an")
        whenever(tokens.getAccountId()).thenReturn("an")
        whenever(pending.contains(any())).thenAnswer { it.getArgument<String>(0) in marked }
        whenever(pending.markPending(any())).thenAnswer {
            marked.add(it.getArgument(0))
            Unit
        }
        doAnswer { marked.remove(it.getArgument<String>(0)) }.whenever(pending).clear(any())
        return VoiceRoomVM(rooms, profile, navigation, pending, tokens).also { runCurrent() }
    }

    @Test
    fun `a lost creation response is checked before creating another room`() = main.runClockTest {
        val vm = lobby()
        whenever(rooms.createRoom(any())).thenAnswer { throw AppException.NetworkUnavailable }.thenReturn(mine)
        whenever(rooms.joinRoom(eq("mine"), any())).thenReturn(access(mine))
        vm.openCreateDialog()
        vm.createAndJoin(CreateVoiceRoomParams("  "))
        assertEquals(UiRequestState.Error(AppException.Validation), vm.uiState.value.createState)
        vm.createAndJoin(CreateVoiceRoomParams(" Travel "))
        runCurrent()
        assertTrue(vm.uiState.value.creationUncertain)
        assertEquals(R.string.voice_room_creation_not_found, vm.uiState.value.creationCheckMessageRes)
        vm.createAndJoin(CreateVoiceRoomParams("Travel"))
        runCurrent()
        verify(rooms).createRoom(CreateVoiceRoomParams("Travel"))
        vm.retryRoomCreation()
        vm.createAndJoin(CreateVoiceRoomParams("Travel"))
        runCurrent()
        assertEquals("mine", vm.uiState.value.joinedRoomId)
        assertNotNull(navigation.takeConnection("mine"))
        assertTrue(marked.isEmpty())
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a host who already owns a room is sent back to it`() = main.runClockTest {
        val vm = lobby()
        whenever(rooms.createRoom(any())).thenAnswer { throw AppException.VoiceRoomAlreadyActive }
        whenever(rooms.getActiveRooms(any())).thenAnswer {
            if (it.getArgument<GetVoiceRoomsParams>(0).page == 1) Page(listOf(travel), Pagination(1, 12, 13, 2, true, false))
            else Page(listOf(mine), Pagination(2, 12, 13, 2, false, true))
        }
        whenever(rooms.joinRoom(eq("mine"), any())).thenAnswer { throw AppException.NetworkUnavailable }
            .thenReturn(access(mine))
        vm.openCreateDialog()
        vm.createAndJoin(CreateVoiceRoomParams("Travel"))
        runCurrent()
        assertTrue(vm.uiState.value.showExistingRoomDialog)
        vm.joinExistingRoom()
        runCurrent()
        assertEquals(R.string.error_network_unavailable, vm.uiState.value.joinErrorRes)
        vm.joinExistingRoom()
        runCurrent()
        assertEquals("mine", vm.uiState.value.joinedRoomId)
        assertFalse(vm.uiState.value.showExistingRoomDialog)
        vm.onRoomNavigationHandled("mine")
        assertNull(vm.uiState.value.joinedRoomId)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a new room that cannot be joined is kept for another try`() = main.runClockTest {
        val vm = lobby()
        whenever(rooms.createRoom(any())).thenReturn(mine)
        whenever(rooms.joinRoom(eq("mine"), any())).thenAnswer { throw AppException.ServiceTimeout }
            .thenReturn(access(mine))
        vm.openCreateDialog()
        vm.createAndJoin(CreateVoiceRoomParams("Travel"))
        runCurrent()
        assertEquals(mine, vm.uiState.value.createdRoom)
        assertNotNull(vm.uiState.value.joinErrorRes)
        vm.createAndJoin(CreateVoiceRoomParams("Travel"))
        runCurrent()
        verify(rooms).createRoom(any())
        assertEquals("mine", vm.uiState.value.joinedRoomId)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `unreadable links and closed rooms are explained`() = main.runClockTest {
        val vm = lobby()
        vm.openInviteDialog()
        vm.joinInvite("hello")
        assertEquals(R.string.voice_room_invite_unreadable, vm.uiState.value.joinErrorRes)
        assertNull(vm.uiState.value.messageRes)
        vm.dismissInviteDialog()
        assertFalse(vm.uiState.value.showInviteDialog)
        whenever(rooms.getRoom(travel.id)).thenAnswer { throw AppException.NotFound }
        vm.selectRoom(travel)
        runCurrent()
        assertEquals(R.string.voice_room_closed, vm.uiState.value.messageRes)
        vm.clearMessage()
        assertNull(vm.uiState.value.messageRes)
        verify(rooms, never()).joinRoom(any(), any())
        vm.viewModelScope.cancel()
    }

    @Test
    fun `the lobby follows live changes and reconnects on refresh`() = main.runClockTest {
        val vm = lobby()
        vm.onResume()
        runCurrent()
        events.emit(VoiceRoomRealtimeEvent.Connected)
        advanceTimeBy(400)
        assertEquals(UiRequestState.Success, vm.uiState.value.realtimeState)
        events.emit(VoiceRoomRealtimeEvent.ParticipantCountChanged(travel.id, 2))
        runCurrent()
        assertEquals(2, vm.uiState.value.rooms.items.single().currentParticipants)
        whenever(rooms.getActiveRooms(any())).thenReturn(pageOf(mine))
        events.emit(VoiceRoomRealtimeEvent.RoomChanged(travel.id))
        advanceTimeBy(400)
        assertEquals("mine", vm.uiState.value.rooms.items.single().id)
        events.emit(VoiceRoomRealtimeEvent.Disconnected(AppException.NetworkUnavailable))
        runCurrent()
        assertEquals(UiRequestState.Error(AppException.NetworkUnavailable), vm.uiState.value.realtimeState)
        vm.refresh()
        runCurrent()
        verify(rooms, times(2)).observeLobby()
        vm.setLevel(VoiceRoomLevel.BEGINNER)
        vm.setTopicType(VoiceRoomTopicType.PART_1)
        runCurrent()
        assertEquals(VoiceRoomLevel.BEGINNER, vm.uiState.value.rooms.filter.level)
        vm.clearFilters()
        runCurrent()
        assertNull(vm.uiState.value.rooms.filter.topicType)
        vm.onScreenStopped()
        assertEquals(UiRequestState.Idle, vm.uiState.value.realtimeState)
        vm.viewModelScope.cancel()
    }

    private suspend fun TestScope.call(id: String = "minh"): VoiceRoomDetailVM {
        val members = travel.members.map {
            VoiceRoomAudioParticipant(it.id, it.name, it.id == id, false, false, true)
        }
        whenever(audio.state).thenReturn(sound)
        whenever(profile.getProfile()).thenReturn(user(id))
        whenever(rooms.observeRoom(travel.id)).thenReturn(events)
        whenever(rooms.getRoom(travel.id)).thenReturn(travel)
        whenever(audio.connect(any(), any(), any())).thenAnswer {
            sound.value = VoiceRoomAudioState(VoiceRoomAudioStatus.CONNECTED, members, canPublish = true)
        }
        navigation.saveConnection(access(travel))
        val vm = VoiceRoomDetailVM(rooms, navigation, audio, profile)
        vm.setMicrophonePermission(true)
        vm.load(travel.id)
        vm.onScreenStarted()
        runCurrent()
        events.emit(VoiceRoomRealtimeEvent.Connected)
        advanceTimeBy(300)
        return vm
    }

    @Test
    fun `microphone failures leave the learner muted with a reason`() = main.runClockTest {
        val vm = call("an")
        whenever(audio.setMicrophoneEnabled(true)).thenReturn(false).thenAnswer { throw IllegalStateException() }
            .thenAnswer { throw SecurityException() }
        vm.toggleMicrophone()
        runCurrent()
        assertEquals(R.string.voice_room_microphone_failed, vm.uiState.value.microphoneErrorRes)
        vm.toggleMicrophone()
        runCurrent()
        verify(audio).stopMicrophone()
        vm.toggleMicrophone()
        runCurrent()
        assertFalse(vm.uiState.value.microphonePermissionGranted)
        assertEquals(R.string.voice_room_microphone_permission, vm.uiState.value.microphoneErrorRes)
        vm.setMicrophonePermission(true)
        events.emit(VoiceRoomRealtimeEvent.SpeakingPermissionChanged("an", false))
        runCurrent()
        vm.toggleMicrophone()
        assertEquals(R.string.voice_room_microphone_restricted, vm.uiState.value.microphoneErrorRes)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `host actions report invalid settings and rejected requests`() = main.runClockTest {
        val vm = call()
        vm.showRoomSettings()
        vm.saveRoomSettings(UpdateVoiceRoomParams(title = " ", maxParticipants = 4))
        assertEquals(R.string.voice_room_settings_invalid, vm.uiState.value.hostMessageRes)
        val settings = UpdateVoiceRoomParams(title = "Travel B", maxParticipants = 5)
        whenever(rooms.updateRoom(travel.id, settings)).thenAnswer { throw AppException.BadRequest }
        vm.saveRoomSettings(settings)
        runCurrent()
        assertEquals(R.string.voice_room_settings_rejected, vm.uiState.value.hostMessageRes)
        vm.dismissRoomSettings()
        assertFalse(vm.uiState.value.showRoomSettings)
        whenever(rooms.kickParticipant(any(), any())).thenAnswer { throw AppException.Forbidden }
        vm.requestHostAction(VoiceRoomMemberAction.KICK, "an")
        vm.confirmHostAction()
        runCurrent()
        assertEquals(R.string.voice_room_host_permission_lost, vm.uiState.value.hostMessageRes)
        vm.dismissHostConfirmation()
        assertNull(vm.uiState.value.hostConfirmation)
        whenever(rooms.renewInviteCode(travel.id)).thenReturn("new-code")
        vm.renewInvite()
        runCurrent()
        assertEquals(R.string.voice_room_invite_renewed, vm.uiState.value.hostMessageRes)
        assertEquals("new-code", vm.uiState.value.room?.inviteCode)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `pinning a missing question fails and a member cannot pin`() = main.runClockTest {
        val vm = call()
        whenever(rooms.pinQuestion(any(), any())).thenAnswer { throw AppException.NotFound }
            .thenReturn(PinnedQuestion("q2", "Do you travel?", 1))
        vm.pinQuestion("q1")
        runCurrent()
        assertEquals(R.string.voice_room_question_missing, vm.uiState.value.pinErrorRes)
        vm.pinQuestion("q2")
        runCurrent()
        assertEquals("q2", vm.uiState.value.room?.pinnedQuestion?.questionId)
        vm.unpinQuestion()
        runCurrent()
        assertNull(vm.uiState.value.room?.pinnedQuestion)
        events.emit(VoiceRoomRealtimeEvent.HostTransferred(travel.id, VoiceRoomHost("an", "An", null)))
        runCurrent()
        vm.pinQuestion("q1")
        assertEquals(R.string.voice_room_question_host_only, vm.uiState.value.pinErrorRes)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `messages wait for the live connection and count while unread`() = main.runClockTest {
        val vm = call()
        events.emit(VoiceRoomRealtimeEvent.ChatMessageReceived(VoiceRoomChatMessage("m1", "an", "An", null, "Hi", 1)))
        runCurrent()
        assertEquals(1, vm.uiState.value.unreadChatCount)
        vm.selectTab(VoiceRoomDetailTab.CHAT)
        assertEquals(0, vm.uiState.value.unreadChatCount)
        vm.updateMessageDraft("Hello")
        events.emit(VoiceRoomRealtimeEvent.Disconnected(AppException.NetworkUnavailable))
        runCurrent()
        vm.sendMessage()
        assertEquals(R.string.voice_room_chat_offline, vm.uiState.value.chatErrorRes)
        assertEquals("Hello", vm.uiState.value.messageDraft)
        vm.retryRoomSync()
        runCurrent()
        verify(rooms, times(2)).observeRoom(travel.id)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `leaving without a server reply still closes the call with a notice`() = main.runClockTest {
        val vm = call("an")
        whenever(rooms.leaveRoom(travel.id)).thenAnswer { throw AppException.NetworkUnavailable }
        vm.leaveRoom()
        runCurrent()
        assertEquals(UiRequestState.Success, vm.uiState.value.leaveState)
        assertEquals(R.string.voice_room_leave_sync_error, vm.uiState.value.exitMessageRes)
        assertEquals(R.string.voice_room_leave_sync_error, navigation.takeExitMessage())
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a removed member leaves the call with the reason`() = main.runClockTest {
        val vm = call("an")
        events.emit(VoiceRoomRealtimeEvent.MemberKicked("an"))
        advanceUntilIdle()
        assertEquals(UiRequestState.Success, vm.uiState.value.leaveState)
        assertEquals(R.string.voice_room_removed, vm.uiState.value.exitMessageRes)
        vm.viewModelScope.cancel()
    }
}
