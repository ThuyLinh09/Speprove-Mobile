package com.example.speprove.cases

import androidx.compose.ui.test.*
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomConnection
import com.example.speprove.domain.models.voiceRoom.VoiceRoomHost
import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType
import com.example.speprove.domain.params.voiceRoom.GetVoiceRoomsParams
import com.example.speprove.domain.params.voiceRoom.JoinVoiceRoomParams
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.VoiceRoomUseCase
import com.example.speprove.presentation.common.navigation.VoiceRoomNavigationState
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomScreen
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomVM
import com.example.speprove.testing.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.mockito.kotlin.*

class RoomLobbyTest : ComposeCase() {
    private val rooms = mock<VoiceRoomUseCase>()
    private val navigation = VoiceRoomNavigationState()
    private var entered: VoiceRoomConnection? = null

    private fun lobby(vararg entries: VoiceRoom) {
        val profiles = mock<AccountUseCase>()
        whenever(rooms.observeLobby()).thenReturn(emptyFlow())
        runBlocking {
            whenever(profiles.getAccountId()).thenReturn("an")
            whenever(rooms.getActiveRooms(any())).thenAnswer { call ->
                val request = call.getArgument<GetVoiceRoomsParams>(0)
                pageOf(*entries.filter {
                    it.title.contains(request.search, ignoreCase = true) &&
                        (request.level == null || it.level == request.level)
                }.toTypedArray())
            }
            whenever(rooms.getRoom(any())).thenAnswer { call -> entries.single { it.id == call.getArgument<String>(0) } }
        }
        val vm = track(VoiceRoomVM(rooms, profiles, navigation, mock(), mock()))
        render { VoiceRoomScreen(vm) { entered = navigation.takeConnection(it) } }
    }

    @Test
    fun `TC-AND-UI-029 search by title combine level then clear both filters`() {
        lobby(room(), room().copy(id = "music", title = "Music B", level = VoiceRoomLevel.ADVANCED))
        field().performTextInput("Travel")
        advanceMainLooper()
        click(R.string.voice_room_level_label)
        ui.onAllNodesWithText(label(R.string.voice_room_level_beginner)).onLast().performClick()
        text("Travel A").assertExists()
        text("Music B").assertDoesNotExist()
        ui.onAllNodesWithText(label(R.string.voice_room_level_beginner)).onFirst().performClick()
        click(R.string.voice_room_level_advanced)
        node(R.string.voice_room_empty_filter).assertExists()
        click(R.string.voice_room_clear_filters)
        advanceMainLooper()
        text("Travel A").assertExists()
        text("Music B").assertExists()
    }

    @Test
    fun `TC-AND-UI-030 public creation opens the new room without PIN`() {
        val created = room().copy(id = "new", title = "Travel C", maxParticipants = 3,
            host = VoiceRoomHost("an", "An", null))
        runBlocking {
            whenever(rooms.createRoom(any())).thenReturn(created)
            whenever(rooms.joinRoom("new", JoinVoiceRoomParams())).thenReturn(VoiceRoomConnection(created, "key", "url", null))
        }
        lobby()
        click(R.string.voice_room_create)
        ui.onAllNodes(hasSetTextAction()).onLast().performTextInput("Travel C")
        click(R.string.voice_room_topic_free_talk)
        click(R.string.voice_room_topic_part_1)
        click(R.string.voice_room_level_all)
        click(R.string.voice_room_level_beginner)
        text(label(R.string.voice_room_people_option, 2)).performClick()
        text(label(R.string.voice_room_people_option, 3)).performClick()
        ui.onAllNodes(hasText(label(R.string.voice_room_create)) and hasClickAction()).onLast().performClick()
        settle()
        runBlocking {
            verify(rooms).createRoom(argThat {
                title == "Travel C" && !isPrivate && maxParticipants == 3 &&
                    level == VoiceRoomLevel.BEGINNER && topicType == VoiceRoomTopicType.PART_1
            })
        }
        assertEquals("an", entered?.room?.host?.id)
        assertEquals("new", entered?.room?.id)
        node(R.string.voice_room_pin_title).assertDoesNotExist()
    }

    @Test
    fun `TC-AND-UI-031 invalid PIN can be corrected without losing a leading zero`() {
        val privateRoom = room().copy(isPrivate = true)
        runBlocking {
            whenever(rooms.joinRoom("room", JoinVoiceRoomParams("123456"))).thenAnswer { throw AppException.VoiceRoomInvalidPin }
            whenever(rooms.joinRoom("room", JoinVoiceRoomParams("012345")))
                .thenReturn(VoiceRoomConnection(privateRoom, "key", "url", null))
        }
        lobby(privateRoom)
        text("Travel A").performClick()
        ui.onAllNodes(hasSetTextAction()).onLast().performTextInput("123456")
        click(R.string.voice_room_join)
        node(R.string.voice_room_pin_incorrect).assertExists()
        assertNull(entered)
        ui.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("012345")
        click(R.string.voice_room_join)
        settle()
        assertEquals(privateRoom, entered?.room)
        assertEquals("minh", entered?.room?.host?.id)
    }
}
