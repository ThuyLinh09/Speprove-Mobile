package com.example.speprove.cases

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import com.example.speprove.R
import com.example.speprove.data.audio.VoiceRoomAudioParticipant
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.account.Introduction
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.useCases.VoiceRoomUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.vocabulary.CefrGuidePopup
import com.example.speprove.presentation.common.components.vocabulary.CefrLevel
import com.example.speprove.presentation.screens.practice.components.Part3Section
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomMemberVM
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomMemberDialog
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomPictureInPictureContent
import com.example.speprove.testing.question
import com.example.speprove.testing.room
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.mockito.kotlin.*

class SmallViewsTest : ComposeCase() {
    @Test
    fun `the floating room shows the speaker then a connection problem`() {
        var issue by mutableStateOf(false)
        render {
            VoiceRoomPictureInPictureContent(
                "Travel room", "Minh An", null, !issue, if (issue) "Mất kết nối" else "Đang nói", !issue, issue
            )
        }
        text("Travel room").assertExists()
        text("Minh An").assertExists()
        text("M").assertExists()
        icon(R.string.voice_room_mic_enabled).assertExists()
        issue = true
        settle()
        text("Mất kết nối").assertExists()
        text("Minh An").assertDoesNotExist()
        icon(R.string.voice_room_mic_disabled).assertExists()
    }

    @Test
    fun `the vocabulary guide marks the level of the word`() {
        render { CefrGuidePopup(CefrLevel.B2) {} }
        settle()
        CefrLevel.entries.forEach { text(it.name).assertExists() }
        text("B2").assertIsSelected()
        text("A1").assertIsNotSelected()
    }

    @Test
    fun `follow up questions can be opened retried and selected`() {
        val children = listOf(question("c1", 1, 3, "Why travel?"), question("c2", 2, 3, "How far?"))
        val card = question("cue", 1, 2, "A trip").copy(childPart3 = children)
        var request by mutableStateOf<UiRequestState?>(null)
        val changes = mutableListOf<Boolean>()
        val selected = mutableListOf<Question>()
        render { Column { Part3Section(card, request, { changes += it }, { selected += it }) } }
        text(label(R.string.practice_part3_count, 2)).performClick()
        request = UiRequestState.Loading
        settle()
        text("Why travel?").assertDoesNotExist()
        request = UiRequestState.Error(AppException.NetworkUnavailable)
        settle()
        node(R.string.error_network_unavailable).assertExists()
        click(R.string.retry)
        request = UiRequestState.Success
        settle()
        text("How far?").performClick()
        text(label(R.string.practice_part3_count, 2)).performClick()
        assertEquals(listOf(true, true, false), changes)
        assertEquals(listOf(children[1]), selected)
    }

    @Test
    fun `a member introduction can be loaded again`() {
        val rooms = mock<VoiceRoomUseCase>()
        runBlocking {
            whenever(rooms.getIntroduction("room", "minh"))
                .thenAnswer { throw AppException.NetworkUnavailable }.thenReturn(Introduction())
        }
        var closed = false
        val member = VoiceRoomAudioParticipant("minh", "Minh", false, false, false)
        val vm = track(VoiceRoomMemberVM(rooms))
        render { VoiceRoomMemberDialog(room(), member, { closed = true }, vm) }
        settle()
        node(R.string.voice_room_host).assertExists()
        text(label(R.string.voice_room_introduction_failed, "Minh")).assertExists()
        click(R.string.retry)
        settle()
        text(label(R.string.voice_room_no_introduction, "Minh")).assertExists()
        click(R.string.close)
        assertTrue(closed)
    }
}
