@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.cases

import androidx.lifecycle.viewModelScope
import com.example.speprove.data.mapper.attempt.AttemptsMapper
import com.example.speprove.data.remote.createApiGson
import com.example.speprove.data.remote.dto.attempt.AttemptResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.AttemptSummary
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.domain.models.voiceRoom.VoiceRoomInvite
import com.example.speprove.domain.params.voiceRoom.CreateVoiceRoomParams
import com.example.speprove.domain.params.voiceRoom.UpdateVoiceRoomParams
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.mockTest.MockTestAnswerTimer
import com.example.speprove.presentation.screens.mockTestHistory.MockTestHistoryVM
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomVM
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailVM
import com.example.speprove.presentation.screens.voiceRoomDetail.isValidFor
import com.example.speprove.testing.*
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.*

class SpeakingRulesTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun `TC-AND-UNIT-009 scores keep criterion and decimal part`() {
        val json = """{"id":"attempt","createdAt":"","updatedAt":"","summary":{
            "fluency":6.0,"pronunciation":6.5,"lexical":7.0,"grammar":5.5}}"""
        val dto = createApiGson().fromJson(json, AttemptResponse::class.java)
        assertEquals(AttemptSummary(null, 6.0, 6.5, 7.0, 5.5), AttemptsMapper.toDomain(dto).summary)
    }

    @Test
    fun `TC-AND-UNIT-010 stop becomes available after ten recorded seconds`() = main.runClockTest {
        val timer = MockTestAnswerTimer(this, { true }, { _, _, _ -> }, {})
        timer.start(1, false)
        timer.onRecordingStarted()
        advanceTimeBy(9_000)
        assertFalse(timer.canSubmitEarly)
        advanceTimeBy(1_000)
        assertTrue(timer.canSubmitEarly)
        timer.stop()
    }

    @Test
    fun `TC-AND-UNIT-011 failed sessions retain their refund status`() = runTest {
        val failed = session("failed", SpeakingSessionStatus.FAILED)
        val refunded = failed.copy(id = "refunded", refundedAt = "2026-01-01T12:00:00Z")
        val useCase = mock<MockTestUseCase>()
        whenever(useCase.getSpeakingSessions(any(), any())).thenReturn(pageOf(failed, refunded))
        val vm = MockTestHistoryVM(useCase, mock(), mock())
        runCurrent()
        assertEquals(listOf(failed, refunded), vm.uiState.value.history.items)
        verify(useCase).getSpeakingSessions(any(), any())
        verifyNoMoreInteractions(useCase)
        vm.viewModelScope.cancel()
    }

    private fun accepted(params: CreateVoiceRoomParams): Boolean {
        val vm = VoiceRoomVM(mock(), mock(), mock(), mock(), mock())
        vm.openCreateDialog()
        vm.createAndJoin(params)
        val result = vm.uiState.value.createState
        vm.viewModelScope.cancel()
        if (result == UiRequestState.Loading) return true
        assertEquals(UiRequestState.Error(AppException.Validation), result)
        return false
    }

    @Test
    fun `TC-AND-UNIT-012 room title length after trimming`() {
        val titles = listOf("   ", " A ", "a".repeat(100), "a".repeat(101))
        assertEquals(listOf(" A ", titles[2]), titles.filter { accepted(CreateVoiceRoomParams(it)) })
    }

    @Test
    fun `TC-AND-UNIT-013 only a Speprove room link is read as an invite`() {
        val id = "6b2bc069e06d781144a6a98f"
        assertEquals(VoiceRoomInvite(id, "a-B_9"), VoiceRoomInvite.parse("Join https://speprove.app/voice-rooms/$id?invite=a-B_9"))
        assertEquals(VoiceRoomInvite(id), VoiceRoomInvite.parse("https://speprove.app/voice-rooms/$id"))
        assertEquals(null, VoiceRoomInvite.parse("https://example.com/voice-rooms/$id?invite=a"))
        assertEquals(null, VoiceRoomInvite.parse("https://speprove.app/voice-rooms/new"))
    }

    @Test
    fun `TC-AND-UNIT-014 message draft cannot send blanks or exceed 500 characters`() {
        val vm = VoiceRoomDetailVM(mock(), mock(), mock(), mock())
        fun draft(input: String): VoiceRoomDetailUiState {
            vm.updateMessageDraft(input)
            return vm.uiState.value.copy(room = room(), realtimeState = UiRequestState.Success)
        }
        assertFalse(draft("   ").canSendMessage)
        val limit = "a".repeat(500)
        assertTrue(draft(limit).canSendMessage)
        assertEquals(limit, draft(limit).messageDraft)
        assertEquals(limit, draft(limit + "z").messageDraft)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `TC-AND-UNIT-015 room capacity respects occupancy and welcome length`() {
        val settings = UpdateVoiceRoomParams(title = "Travel", maxParticipants = 3)
        assertEquals(listOf(3, 10), listOf(2, 3, 10, 11).filter {
            settings.copy(maxParticipants = it).isValidFor(3)
        })
        assertTrue(settings.copy(welcomeMessage = "a".repeat(300)).isValidFor(3))
        assertFalse(settings.copy(welcomeMessage = "a".repeat(301)).isValidFor(3))
    }
}
