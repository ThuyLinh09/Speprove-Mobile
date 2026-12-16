package com.example.speprove.presentation.screens.mockTest

import android.util.Log
import com.example.speprove.data.local.PendingMockTestAnswers
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion
import com.example.speprove.domain.useCases.MockTestUseCase
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException

internal class MockTestPendingAnswerController(
    private val store: PendingMockTestAnswers,
    private val mockTests: MockTestUseCase,
    private val onUploaded: (MockTestRecordingStatus) -> Unit,
    private val onSubmitted: (SpeakingSessionQuestion?) -> Unit
) {
    private data class AnswerKey(val sessionId: String, val questionId: String)

    private class Recording(
        val key: AnswerKey?,
        val file: File,
        var uploadedId: String? = null
    ) {
        var uploadedIdSaved = uploadedId != null
    }

    private var pending: Recording? = null

    val hasPending: Boolean get() = pending != null
    val hasTarget: Boolean get() = pending?.key != null

    val status: MockTestRecordingStatus
        get() {
            val answer = pending ?: return MockTestRecordingStatus.UNAVAILABLE
            val hasFile = answer.file.isUsable()
            val hasId = !answer.uploadedId.isNullOrBlank()
            return when {
                hasFile && answer.key != null && store.isStored(answer.key.sessionId, answer.file) ->
                    MockTestRecordingStatus.SAVED
                hasId && answer.uploadedIdSaved -> MockTestRecordingStatus.UPLOADED_AND_SAVED
                hasFile -> MockTestRecordingStatus.TEMPORARY
                hasId -> MockTestRecordingStatus.UPLOADED
                else -> MockTestRecordingStatus.UNAVAILABLE
            }
        }

    fun restore(sessionId: String): Boolean {
        pending = store.load(sessionId)?.let {
            Recording(AnswerKey(sessionId, it.questionId), it.audioFile, it.uploadedAudioFileId)
        }
        return hasPending
    }

    fun save(sessionId: String?, questionId: String?, audio: File): Boolean {
        if (!audio.isUsable()) {
            audio.delete()
            return false
        }
        val key = if (sessionId != null && questionId != null) AnswerKey(sessionId, questionId) else null
        val saved = key?.let { saveRecording(it, audio) }
        if (saved == null && status.canSubmit) {
            audio.delete()
            return false
        }
        val previous = pending
        val file = saved ?: audio
        pending = Recording(key, file)
        if (previous != null && previous.file != file) store.discard(previous.key?.sessionId, previous.file)
        if (key != null && saved != null) {
            store.discardQuestions(key.sessionId, setOf(key.questionId), keepAudio = saved)
        }
        return true
    }

    private fun saveRecording(key: AnswerKey, audio: File): File? = try {
        store.save(key.sessionId, key.questionId, audio)
    } catch (error: IOException) {
        Log.w(TAG, "Could not keep the recording for a later session", error)
        null
    }

    suspend fun submit(verifyBeforeSend: Boolean): Boolean {
        val answer = pending ?: return false
        val key = answer.key ?: return false
        if (verifyBeforeSend && recoverSubmittedAnswer()) return true
        val audioId = answer.uploadedId ?: run {
            if (!answer.file.isUsable()) return false
            mockTests.uploadAnswerAudio(answer.file)
                .takeIf { it.isNotBlank() } ?: throw AppException.InvalidServerResponse
        }
        if (!answer.uploadedIdSaved) {
            try {
                store.saveUploadedId(key.sessionId, key.questionId, answer.file, audioId)
                answer.uploadedIdSaved = true
            } catch (error: IOException) {
                Log.w(TAG, "Could not keep the uploaded audio ID", error)
            }
        }
        answer.uploadedId = audioId
        currentCoroutineContext().ensureActive()
        onUploaded(status)
        try {
            mockTests.submitAnswer(key.sessionId, key.questionId, audioId)
        } catch (conflict: AppException.Conflict) {
            if (!hasSubmittedAnswer(key)) throw conflict
        }
        currentCoroutineContext().ensureActive()
        complete(key, answer.file)
        return true
    }

    suspend fun recoverSubmittedAnswer(): Boolean {
        val answer = pending ?: return false
        val key = answer.key ?: return false
        if (hasSubmittedAnswer(key)) {
            complete(key, answer.file)
            return true
        }
        val response = mockTests.getCurrentQuestion(key.sessionId)
        currentCoroutineContext().ensureActive()
        if (!response.isFinished) {
            val currentId = response.question?.id?.takeIf { it.isNotBlank() }
                ?: throw AppException.InvalidServerResponse
            if (currentId == key.questionId) return false
        }
        complete(key, answer.file, response)
        return true
    }

    private suspend fun hasSubmittedAnswer(key: AnswerKey): Boolean {
        val session = mockTests.getSpeakingSession(key.sessionId)
        currentCoroutineContext().ensureActive()
        return session.id == key.sessionId && session.attempts.any { it.forecastQuestionId == key.questionId }
    }

    private fun complete(key: AnswerKey, file: File, response: SpeakingSessionQuestion? = null) {
        store.discard(key.sessionId, file)
        store.discardQuestions(key.sessionId, setOf(key.questionId))
        pending = null
        onSubmitted(response)
    }

    private fun File.isUsable(): Boolean = isFile && canRead() && length() > 0L

    private companion object {
        const val TAG = "MockTestPendingAnswer"
    }
}
