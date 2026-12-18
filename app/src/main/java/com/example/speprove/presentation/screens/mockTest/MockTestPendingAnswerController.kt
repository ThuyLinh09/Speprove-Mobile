package com.example.speprove.presentation.screens.mockTest

import android.util.Log
import com.example.speprove.data.audio.isUsableRecording
import com.example.speprove.data.local.PendingMockTestAnswers
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion
import com.example.speprove.domain.useCases.MockTestUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

internal class MockTestPendingAnswerController(
    private val store: PendingMockTestAnswers,
    private val mockTests: MockTestUseCase,
    private val onUploaded: (MockTestRecordingStatus) -> Unit,
    private val onSubmitted: (SpeakingSessionQuestion?) -> Unit
) {
    private data class AnswerKey(val sessionId: String, val questionId: String)

    private data class Recording(
        val key: AnswerKey?,
        val file: File,
        val uploadedId: String? = null,
        val uploadedIdSaved: Boolean = uploadedId != null
    )

    private var pending: Recording? = null

    val hasPending: Boolean get() = pending != null
    val hasTarget: Boolean get() = pending?.key != null

    suspend fun status(): MockTestRecordingStatus {
        val answer = pending ?: return MockTestRecordingStatus.UNAVAILABLE
        return withContext(Dispatchers.IO) { answer.recordingStatus() }
    }

    private fun Recording.recordingStatus(): MockTestRecordingStatus {
        val hasFile = file.isUsableRecording()
        val hasId = !uploadedId.isNullOrBlank()
        return when {
            hasFile && key != null && store.isStored(key.sessionId, file) -> MockTestRecordingStatus.SAVED
            hasId && uploadedIdSaved -> MockTestRecordingStatus.UPLOADED_AND_SAVED
            hasFile -> MockTestRecordingStatus.TEMPORARY
            hasId -> MockTestRecordingStatus.UPLOADED
            else -> MockTestRecordingStatus.UNAVAILABLE
        }
    }

    suspend fun restore(sessionId: String): Boolean {
        pending = withContext(Dispatchers.IO) { store.load(sessionId) }?.let {
            Recording(AnswerKey(sessionId, it.questionId), it.audioFile, it.uploadedAudioFileId)
        }
        return hasPending
    }

    suspend fun save(sessionId: String?, questionId: String?, audio: File): Boolean {
        val key = if (sessionId != null && questionId != null) AnswerKey(sessionId, questionId) else null
        val previous = pending
        pending = withContext(NonCancellable + Dispatchers.IO) {
            if (!audio.isUsableRecording()) {
                audio.delete()
                return@withContext null
            }
            val saved = key?.let { saveRecording(it, audio) }
            if (saved == null && previous?.recordingStatus()?.canSubmit == true) {
                audio.delete()
                return@withContext null
            }
            val file = saved ?: audio
            if (previous != null && previous.file != file) store.discard(previous.key?.sessionId, previous.file)
            if (key != null && saved != null) {
                store.discardQuestions(key.sessionId, setOf(key.questionId), keepAudio = saved)
            }
            Recording(key, file)
        } ?: return false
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
            if (!withContext(Dispatchers.IO) { answer.file.isUsableRecording() }) return false
            mockTests.uploadAnswerAudio(answer.file)
                .takeIf { it.isNotBlank() } ?: throw AppException.InvalidServerResponse
        }
        if (!answer.uploadedIdSaved) {
            val saved = try {
                withContext(NonCancellable + Dispatchers.IO) {
                    store.saveUploadedId(key.sessionId, key.questionId, answer.file, audioId)
                }
                true
            } catch (error: IOException) {
                Log.w(TAG, "Could not keep the uploaded audio ID", error)
                false
            }
            pending = answer.copy(uploadedId = audioId, uploadedIdSaved = saved)
        }
        currentCoroutineContext().ensureActive()
        onUploaded(status())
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

    private suspend fun complete(key: AnswerKey, file: File, response: SpeakingSessionQuestion? = null) {
        withContext(Dispatchers.IO) {
            store.discard(key.sessionId, file)
            store.discardQuestions(key.sessionId, setOf(key.questionId))
        }
        pending = null
        onSubmitted(response)
    }

    private companion object {
        const val TAG = "MockTestPendingAnswer"
    }
}
