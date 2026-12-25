package com.example.speprove.cases

import android.Manifest
import androidx.compose.ui.test.*
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.VoiceRoomAudioClient
import com.example.speprove.data.audio.VoiceRoomAudioParticipant
import com.example.speprove.data.audio.VoiceRoomAudioState
import com.example.speprove.data.audio.VoiceRoomAudioStatus
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Topic
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.voiceRoom.PinnedQuestion
import com.example.speprove.domain.models.voiceRoom.VoiceRoomChatMessage
import com.example.speprove.domain.models.voiceRoom.VoiceRoomConnection
import com.example.speprove.domain.models.voiceRoom.VoiceRoomHost
import com.example.speprove.domain.models.voiceRoom.VoiceRoomRealtimeEvent
import com.example.speprove.domain.params.question.GetQuestionsParams
import com.example.speprove.domain.params.voiceRoom.PinVoiceRoomQuestionParams
import com.example.speprove.domain.params.voiceRoom.UpdateVoiceRoomParams
import com.example.speprove.domain.params.voiceRoom.VoiceRoomParticipantParams
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.ForecastUseCase
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.domain.useCases.VocabularySuggestionsUseCase
import com.example.speprove.domain.useCases.VoiceRoomUseCase
import com.example.speprove.presentation.common.navigation.VoiceRoomNavigationState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailScreen
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailVM
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomMemberAction
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomQuestionsVM
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomStudyVM
import com.example.speprove.testing.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.mockito.kotlin.*
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

class RoomDetailTest : ComposeCase() {
    private var current = room()
    private val rooms = mock<VoiceRoomUseCase>()
    private val audio = mock<VoiceRoomAudioClient>()
    private val sound = MutableStateFlow(VoiceRoomAudioState())
    private val events = MutableSharedFlow<VoiceRoomRealtimeEvent>(extraBufferCapacity = 10)
    private val first = question("q1", 1)
    private val second = question("q2", 2)
    private val children = listOf(question("child1", 1, 3, "Why fly?"), question("child2", 2, 3, "How far?"))
    private val cue = question("cue", 1, 2, "A trip").copy(category = "event", childPart3 = children)
    private lateinit var vm: VoiceRoomDetailVM
    private var exited = false

    private fun open(id: String = "minh") {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.RECORD_AUDIO)
        val navigation = VoiceRoomNavigationState()
        navigation.saveConnection(VoiceRoomConnection(current, "token", "url", null))
        val members = current.members.map {
            VoiceRoomAudioParticipant(it.id, it.name, it.id == id, it.id == id, false, true)
        }
        val profile = mock<AccountUseCase>()
        val forecasts = mock<ForecastUseCase>()
        val questions = mock<QuestionUseCase>()
        val vocabulary = mock<VocabularySuggestionsUseCase>()
        whenever(audio.state).thenReturn(sound)
        whenever(rooms.observeRoom("room")).thenReturn(events)
        whenever(audio.setRoomAudioMuted(any())).thenAnswer {
            sound.value = sound.value.copy(roomAudioMuted = it.getArgument(0))
        }
        runBlocking {
            whenever(profile.getProfile()).thenReturn(user(id, members.single { it.isLocal }.name).copy(avatarUrl = ""))
            whenever(rooms.getRoom("room")).thenAnswer { current }
            whenever(audio.connect(any(), any(), any())).thenAnswer {
                sound.value = VoiceRoomAudioState(VoiceRoomAudioStatus.CONNECTED, members, true, true)
            }
            whenever(audio.setMicrophoneEnabled(any())).thenAnswer {
                sound.value = sound.value.copy(microphoneEnabled = it.getArgument(0))
                true
            }
            whenever(vocabulary.getSuggestions(any())).thenReturn(emptyList())
            whenever(forecasts.getListForecast(1, 10, "")).thenReturn(pageOf(Forecast("winter", "Q1", null, isActive = true)))
            whenever(forecasts.getListForecastTopic(eq("winter"), any(), any(), any())).thenReturn(
                pageOf(ForecastTopic("travel", 1, Topic("t", "Travel", "travel"))))
            whenever(questions.getQuestionPage(any())).thenAnswer {
                val query = it.getArgument<GetQuestionsParams>(0)
                when {
                    query.part == 1 && query.topicId == "travel" -> pageOf(first, second)
                    query.part == 2 && query.category == "event" -> pageOf(cue)
                    else -> pageOf<Question>()
                }
            }
        }
        vm = track(VoiceRoomDetailVM(rooms, navigation, audio, profile))
        val bank = track(VoiceRoomQuestionsVM(forecasts, questions))
        val study = track(VoiceRoomStudyVM(questions, vocabulary, mock(), AudioPlayer()))
        render { VoiceRoomDetailScreen("room", { exited = true }, vm, bank, study) }
        settle()
        emit(VoiceRoomRealtimeEvent.Connected)
        assertEquals(VoiceRoomAudioStatus.CONNECTED, vm.uiState.value.audio.status)
    }

    private fun listener(id: String): VoiceRoomDetailVM {
        val listenerAudio = mock<VoiceRoomAudioClient>()
        val state = MutableStateFlow(VoiceRoomAudioState())
        whenever(listenerAudio.state).thenReturn(state)
        val profile = mock<AccountUseCase>()
        runBlocking {
            whenever(profile.getProfile()).thenReturn(user(id))
            whenever(listenerAudio.connect(any(), any(), any())).thenAnswer {
                state.value = VoiceRoomAudioState(status = VoiceRoomAudioStatus.CONNECTED, canPublish = true)
            }
            whenever(listenerAudio.setMicrophoneEnabled(any())).thenAnswer {
                state.value = state.value.copy(microphoneEnabled = it.getArgument(0))
                true
            }
        }
        val navigation = VoiceRoomNavigationState()
        navigation.saveConnection(VoiceRoomConnection(current, "token-$id", "url", null))
        val client = track(VoiceRoomDetailVM(rooms, navigation, listenerAudio, profile))
        ui.runOnIdle {
            client.setMicrophonePermission(true)
            client.load("room")
            client.onScreenStarted()
        }
        settle()
        return client
    }

    private fun emit(event: VoiceRoomRealtimeEvent) {
        ui.runOnIdle { check(events.tryEmit(event)) }
        settle()
    }

    private fun memberAction(index: Int, name: String, command: VoiceRoomMemberAction) {
        ui.onAllNodesWithContentDescription(label(R.string.voice_room_manage_member))[index].performClick()
        click(command.labelRes)
        text(label(command.confirmationRes, name)).assertExists()
        action(command.labelRes).performClick()
        settle()
    }

    @Test
    fun `TC-AND-UI-032 speaker and microphone controls are independent`() {
        open("an")
        icon(R.string.voice_room_audio_off).performClick()
        settle()
        assertTrue(sound.value.roomAudioMuted)
        assertTrue(sound.value.microphoneEnabled)
        icon(R.string.voice_room_audio_on).performClick()
        icon(R.string.voice_room_mic_off).performClick()
        settle()
        assertFalse(sound.value.roomAudioMuted)
        assertFalse(sound.value.microphoneEnabled)
        runBlocking { verify(audio).setMicrophoneEnabled(false) }
    }

    @Test
    fun `TC-AND-UI-033 local echo and remote chat preserve order and authors`() {
        open("an")
        click(R.string.voice_room_chat_tab)
        field().performTextInput("Hi Minh")
        icon(R.string.voice_room_chat_send).performClick()
        settle()
        assertEquals("", vm.uiState.value.messageDraft)
        runBlocking { verify(rooms).sendMessage(eq("room"), argThat { text == "Hi Minh" }) }
        emit(VoiceRoomRealtimeEvent.ChatMessageReceived(
            VoiceRoomChatMessage("reply", "minh", "Minh", null, "Hi An", System.currentTimeMillis())))
        icon(R.string.close).performClick()
        settle()
        click(R.string.voice_room_chat_tab)
        text("Hi Minh").assertExists()
        text("Hi An").assertExists()
        assertEquals(listOf("An", "Minh"), vm.uiState.value.chatMessages.map { it.senderName })
    }

    private fun travel() {
        click(R.string.voice_room_questions_tab)
        field().performTextInput("Travel")
        advanceMainLooper()
        ui.onNode(hasText("Travel") and !hasSetTextAction()).performClick()
        settle()
    }

    @Test
    fun `TC-AND-UI-034 topic and Part 2 picker open the right questions`() {
        open()
        travel()
        text(first.content).performClick()
        node(R.string.voice_room_question_detail).assertExists()
        icon(R.string.voice_room_question_close).performClick()
        icon(R.string.voice_room_question_back_topics).performClick()
        click(R.string.forecast_topics_part23)
        text("Event").performClick()
        text(cue.content).performClick()
        children.forEach { text(it.content).assertExists() }
    }

    @Test
    fun `TC-AND-UI-035 pin replace and unpin use original question IDs`() {
        runBlocking {
            whenever(rooms.pinQuestion(eq("room"), any())).thenAnswer { call ->
                val id = call.getArgument<PinVoiceRoomQuestionParams>(1).questionId
                val target = listOf(first, second).single { it.questionId == id }
                PinnedQuestion(id, target.content, 1).also { current = current.copy(pinnedQuestion = it) }
            }
            whenever(rooms.unpinQuestion("room")).thenAnswer { current = current.copy(pinnedQuestion = null) }
        }
        open()
        travel()
        listOf(first, second).forEach { target ->
            text(target.content).performClick()
            click(R.string.voice_room_question_pin)
            settle()
            assertEquals(target.questionId, vm.uiState.value.room?.pinnedQuestion?.questionId)
            if (target == first) icon(R.string.voice_room_question_close).performClick()
        }
        click(R.string.voice_room_question_unpin)
        settle()
        assertNull(vm.uiState.value.room?.pinnedQuestion)
        icon(R.string.voice_room_question_close).performClick()
        icon(R.string.close).performClick()
        settle()
        text(second.content).assertDoesNotExist()
    }

    @Test
    fun `TC-AND-UI-036 edited name and pin policy survive reopening settings`() {
        runBlocking {
            whenever(rooms.updateRoom(eq("room"), any())).thenAnswer {
                val edit = it.getArgument<UpdateVoiceRoomParams>(1)
                current = current.copy(title = requireNotNull(edit.title), questionPinPolicy = requireNotNull(edit.questionPinPolicy))
                current
            }
        }
        open()
        icon(R.string.voice_room_settings).performClick()
        field().performTextReplacement("Travel D")
        val policy = isToggleable() and hasAnySibling(hasText(label(R.string.voice_room_allow_question_pin)))
        ui.onAllNodes(policy).onLast().performScrollTo().performClick()
        click(R.string.voice_room_save_settings)
        advanceMainLooper()
        assertTrue(vm.uiState.value.copy(localParticipantId = "an").canPinQuestions)
        icon(R.string.voice_room_settings).performClick()
        field().assertTextContains("Travel D")
        ui.onAllNodes(policy).onLast().assertIsOn()
    }

    @Test
    fun `TC-AND-UI-037 host can revoke then restore the same member speaking permission`() {
        open()
        val member = listener("an")
        val target = VoiceRoomParticipantParams("an")
        memberAction(0, "An", VoiceRoomMemberAction.MUTE)
        runBlocking { verify(rooms).muteParticipant("room", target) }
        emit(VoiceRoomRealtimeEvent.SpeakingPermissionChanged("an", false))
        assertFalse(member.uiState.value.canUseMicrophone)
        ui.runOnIdle { member.toggleMicrophone() }
        settle()
        assertFalse(member.uiState.value.audio.microphoneEnabled)
        memberAction(0, "An", VoiceRoomMemberAction.UNMUTE)
        runBlocking { verify(rooms).unmuteParticipant("room", target) }
        emit(VoiceRoomRealtimeEvent.SpeakingPermissionChanged("an", true))
        assertTrue(member.uiState.value.canUseMicrophone)
        ui.runOnIdle { member.toggleMicrophone() }
        settle()
        assertTrue(member.uiState.value.audio.microphoneEnabled)
    }

    @Test
    fun `TC-AND-UI-038 transfer removes the previous host controls`() {
        runBlocking {
            whenever(rooms.transferHost("room", VoiceRoomParticipantParams("an"))).thenAnswer {
                current = current.copy(host = VoiceRoomHost("an", "An", null))
                current
            }
        }
        open()
        memberAction(0, "An", VoiceRoomMemberAction.TRANSFER)
        assertEquals("an", vm.uiState.value.room?.host?.id)
        assertFalse(vm.uiState.value.canManageRoom)
        icon(R.string.voice_room_settings).assertDoesNotExist()
    }

    @Test
    fun `TC-AND-UI-039 kick disconnects only the confirmed member`() {
        open()
        val member = listener("binh")
        memberAction(1, "Bình", VoiceRoomMemberAction.KICK)
        runBlocking { verify(rooms).kickParticipant("room", VoiceRoomParticipantParams("binh")) }
        current = current.copy(currentParticipants = 2, members = current.members.filterNot { it.id == "binh" })
        sound.value = sound.value.copy(participants = sound.value.participants.filterNot { it.id == "binh" })
        emit(VoiceRoomRealtimeEvent.MemberKicked("binh"))
        assertNull(member.uiState.value.room)
        assertTrue(member.uiState.value.isLeaving)
        text("Bình").assertDoesNotExist()
        assertEquals(listOf("minh", "an"), vm.uiState.value.audio.participants.map { it.id })
        assertFalse(exited)
    }

    @Test
    fun `TC-AND-UI-040 cancel then leave without closing the room for other users`() {
        open("an")
        clearInvocations(audio)
        icon(R.string.voice_room_exit_title).performClick()
        click(R.string.cancel)
        settle()
        assertFalse(exited)
        runBlocking { verify(rooms, never()).leaveRoom(any()) }
        icon(R.string.voice_room_exit_title).performClick()
        click(R.string.voice_room_leave)
        settle()
        assertTrue(exited)
        verify(audio).disconnect()
        runBlocking {
            verify(rooms).leaveRoom("room")
            verify(rooms, never()).closeRoom(any())
        }
    }
}
