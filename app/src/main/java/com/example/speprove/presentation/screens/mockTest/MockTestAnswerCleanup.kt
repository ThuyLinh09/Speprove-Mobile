package com.example.speprove.presentation.screens.mockTest

import android.util.Log
import com.example.speprove.data.local.PendingMockTestAnswers
import com.example.speprove.domain.useCases.MockTestUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import javax.inject.Inject

class MockTestAnswerCleanup @Inject constructor(
    private val pendingAnswers: PendingMockTestAnswers,
    private val mockTests: MockTestUseCase
) {
    suspend fun discardConfirmedAnswers() = withContext(Dispatchers.IO) {
        for (sessionId in pendingAnswers.pendingSessionIds()) {
            ensureActive()
            try {
                val session = mockTests.getSpeakingSession(sessionId)
                ensureActive()
                if (session.id != sessionId || session.status !in PROCESSING..FAILED) continue

                val submittedQuestionIds = session.attempts.mapNotNull { it.forecastQuestionId }.toSet()
                pendingAnswers.discardSubmitted(sessionId, session.userId, submittedQuestionIds)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Log.w("MockTestAnswerCleanup", "Could not confirm pending mock test answers", error)
            }
        }
    }

    private companion object {
        const val PROCESSING = 2
        const val FAILED = 4
    }
}
