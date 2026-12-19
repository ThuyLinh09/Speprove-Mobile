@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.cases

import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.audio.VoiceRoomAudioClient
import com.example.speprove.data.audio.VoiceRoomAudioState
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.VoiceRoomConnection
import com.example.speprove.domain.models.voiceRoom.VoiceRoomRealtimeEvent
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.VoiceRoomUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.navigation.VoiceRoomNavigationState
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomVM
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailVM
import com.example.speprove.testing.*
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.*

class RoomFlowTest {
    @get:Rule val main = MainDispatcherRule()
    private val rooms = mock<VoiceRoomUseCase>()
    private val travel = room()

    @Test
    fun `TC-AND-INT-017 last seat taken before join does not open a call`() = runTest {
        val navigation = VoiceRoomNavigationState()
        whenever(rooms.getActiveRooms(any())).thenReturn(pageOf(travel))
        whenever(rooms.getRoom(travel.id)).thenReturn(travel)
        whenever(rooms.joinRoom(eq(travel.id), any())).thenAnswer { throw AppException.VoiceRoomFull }
        val vm = VoiceRoomVM(rooms, mock(), navigation, mock(), mock())
        runCurrent()
        vm.selectRoom(vm.uiState.value.rooms.items.single())
        runCurrent()
        assertEquals(R.string.voice_room_full, vm.uiState.value.messageRes)
        assertNull(vm.uiState.value.joinedRoomId)
        assertNull(navigation.takeConnection(travel.id))
        vm.viewModelScope.cancel()
    }

    @Test
    fun `TC-AND-INT-018 closing a room disconnects the host and both listeners`() = runTest {
        val events = MutableSharedFlow<VoiceRoomRealtimeEvent>()
        whenever(rooms.observeRoom(travel.id)).thenReturn(events)
        whenever(rooms.observeLobby()).thenReturn(events)
        whenever(rooms.getRoom(travel.id)).thenReturn(travel)
        whenever(rooms.getActiveRooms(any())).thenReturn(pageOf(travel))
        val lobby = VoiceRoomVM(rooms, mock(), VoiceRoomNavigationState(), mock(), mock())
        lobby.onResume()
        val clients = listOf("minh", "an", "binh").map { id ->
            val audio = mock<VoiceRoomAudioClient>()
            whenever(audio.state).thenReturn(MutableStateFlow(VoiceRoomAudioState()))
            val profile = mock<AccountUseCase>()
            whenever(profile.getProfile()).thenReturn(user(id))
            val navigation = VoiceRoomNavigationState()
            navigation.saveConnection(VoiceRoomConnection(travel, "token", "wss://example.test", null))
            VoiceRoomDetailVM(rooms, navigation, audio, profile).apply {
                load(travel.id)
                onScreenStarted()
            }
        }
        runCurrent()
        assertEquals(listOf(travel), lobby.uiState.value.rooms.items)
        clients.first().closeRoom()
        runCurrent()
        verify(rooms).closeRoom(travel.id)
        assertEquals(UiRequestState.Success, clients.first().uiState.value.leaveState)
        whenever(rooms.getActiveRooms(any())).thenReturn(pageOf())
        events.emit(VoiceRoomRealtimeEvent.RoomClosed(travel.id))
        advanceUntilIdle()
        clients.forEach {
            assertEquals(UiRequestState.Success, it.uiState.value.leaveState)
            assertNull(it.uiState.value.room)
            it.viewModelScope.cancel()
        }
        assertTrue(lobby.uiState.value.rooms.items.isEmpty())
        lobby.viewModelScope.cancel()
    }
}
