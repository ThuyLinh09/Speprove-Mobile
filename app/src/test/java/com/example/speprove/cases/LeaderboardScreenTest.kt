package com.example.speprove.cases

import androidx.compose.ui.test.*
import androidx.lifecycle.SavedStateHandle
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.AttemptSummary
import com.example.speprove.domain.models.attempt.LeaderboardEntry
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.presentation.screens.leaderboard.LeaderboardScreen
import com.example.speprove.presentation.screens.leaderboard.LeaderboardVM
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*

class LeaderboardScreenTest : ComposeCase() {
    private val attempts = mock<AttemptUseCase>()
    private val player = mock<AudioPlayer>()
    private val playback = MutableStateFlow(AudioPlayerState())
    private lateinit var vm: LeaderboardVM

    private fun entry(id: String, name: String?, band: Double) = LeaderboardEntry(
        id, name, null, AttemptSummary(band, band, band, band, band), "audio-$id", "Answer of $id", "2026-01-01T10:00:00Z"
    )

    @Before
    fun setup() {
        whenever(player.state).thenReturn(playback)
        runBlocking {
            whenever(attempts.getLeaderboard("q1", 6))
                .thenReturn(listOf(entry("first", "Minh", 6.5), entry("second", null, 6.0)))
            whenever(attempts.getLeaderboard("q1", 7)).thenReturn(emptyList())
        }
    }

    private fun open() {
        vm = track(LeaderboardVM(SavedStateHandle(mapOf("questionId" to "q1")), attempts, player))
        render { LeaderboardScreen({}, vm) }
        settle()
    }

    @Test
    fun `ranked answers can be opened and played`() {
        open()
        ui.onNodeWithContentDescription(label(R.string.leaderboard_rank, 1)).assertExists()
        node(R.string.leaderboard_anonymous).assertExists()
        text("Minh").performClick()
        settle()
        text("Answer of first").assertExists()
        ui.runOnIdle { vm.togglePlayback() }
        verify(player).play("audio-first")
        playback.value = AudioPlayerState("audio-first", isPlaying = true, currentPosition = 1_000, duration = 9_000)
        ui.runOnIdle { vm.togglePlayback() }
        verify(player).pause()
        playback.value = AudioPlayerState("audio-first", currentPosition = 1_000, duration = 9_000)
        ui.runOnIdle { vm.togglePlayback() }
        verify(player).resume()
        ui.runOnIdle { vm.seekTo(3_000) }
        verify(player).seekTo(3_000)
        node(R.string.leaderboard_anonymous).performClick()
        settle()
        text("Answer of first").assertDoesNotExist()
        text("Answer of second").assertExists()
    }

    @Test
    fun `each band has its own ranking`() {
        open()
        text(label(R.string.leaderboard_band, 7)).performClick()
        settle()
        node(R.string.leaderboard_empty).assertExists()
        text(label(R.string.leaderboard_top_band, 7)).assertExists()
        text("Minh").assertDoesNotExist()
        ui.runOnIdle { vm.selectBand(9) }
        assertEquals(7, vm.uiState.value.band)
    }

    @Test
    fun `loading and playback failures can be retried`() {
        val entries = listOf(entry("first", "Minh", 6.5))
        runBlocking {
            whenever(attempts.getLeaderboard("q1", 6)).thenAnswer { throw AppException.NetworkUnavailable }.thenReturn(entries)
        }
        whenever(player.play(any())).thenThrow(IllegalStateException("broken")).then { }
        open()
        click(R.string.retry)
        settle()
        text("Minh").performClick()
        settle()
        ui.runOnIdle { vm.togglePlayback() }
        settle()
        node(R.string.practice_history_recording_error).assertExists()
        click(R.string.retry)
        settle()
        node(R.string.practice_history_recording_error).assertDoesNotExist()
        verify(player, times(2)).play("audio-first")
    }
}
