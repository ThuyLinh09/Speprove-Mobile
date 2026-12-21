package com.example.speprove.data.local

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import javax.inject.Inject

data class PendingMockTestAnswer(
    val questionId: String,
    val audioFile: File,
    val uploadedAudioFileId: String?
)

class PendingMockTestAnswers @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tokens: TokenStorage
) {
    private val generation = tokens.accountSessionGeneration()
    private val accountId: String? get() = tokens.getAccountIdForSession(generation)
    private val replays by lazy { context.getSharedPreferences("mock_test_replays", Context.MODE_PRIVATE) }

    fun wasReplayed(sessionId: String, questionId: String): Boolean {
        val account = accountId ?: return false
        return replays.getString("$account:$sessionId", null) == questionId
    }

    fun saveReplay(sessionId: String, questionId: String?) {
        val account = accountId ?: return
        replays.edit().putString("$account:$sessionId", questionId).apply()
    }

    fun pendingSessionIds(): List<String> = accountDirectory()?.listFiles().orEmpty().mapNotNull { directory ->
        if (!directory.isDirectory || !directory.name.startsWith(SESSION_PREFIX)) return@mapNotNull null
        if (answerNames(directory).none()) {
            deleteIfEmpty(directory)
            return@mapNotNull null
        }
        Uri.decode(directory.name.removePrefix(SESSION_PREFIX)).takeIf { it.isNotBlank() }
    }

    fun load(sessionId: String): PendingMockTestAnswer? {
        val directory = sessionDirectory(sessionId) ?: return null
        val audioName = answerNames(directory).maxByOrNull(::recordingVersion) ?: return null
        val audio = File(directory, audioName)
        val uploadedId = try {
            uploadMetadata(audio).readFully().toString(Charsets.UTF_8).takeIf { it.isNotBlank() }
        } catch (_: FileNotFoundException) {
            null
        } catch (error: IOException) {
            Log.w("PendingMockTestAnswers", "Could not read the uploaded audio ID", error)
            null
        }
        return PendingMockTestAnswer(questionIdFrom(audioName), audio, uploadedId)
    }

    fun save(sessionId: String, questionId: String, audio: File): File = synchronized(directoryLock) {
        val destination = nextRecordingFile(sessionId, questionId, audio.extension)
        // Renaming inside app storage publishes the completed recording without copying it.
        if (destination.exists() || !audio.renameTo(destination)) {
            throw IOException("Unable to move pending recording")
        }
        destination
    }

    fun saveUploadedId(
        sessionId: String,
        questionId: String,
        audio: File,
        uploadedId: String
    ) = synchronized(directoryLock) {
        val savedAudio = if (isStored(sessionId, audio) && questionIdFrom(audio.name) == questionId) audio
        else nextRecordingFile(sessionId, questionId, audio.extension)
        val metadata = uploadMetadata(savedAudio)
        val stream = metadata.startWrite()
        try {
            stream.write(uploadedId.toByteArray(Charsets.UTF_8))
            metadata.finishWrite(stream)
        } catch (error: IOException) {
            metadata.failWrite(stream)
            throw error
        }
        if (metadata.readFully().toString(Charsets.UTF_8) != uploadedId) {
            throw IOException("Uploaded audio ID was not saved")
        }
    }

    fun isStored(sessionId: String, audio: File): Boolean = sessionDirectory(sessionId)?.let {
        audio.parentFile == it
    } == true

    fun discard(sessionId: String?, audio: File) {
        if (audio.parentFile == context.cacheDir) {
            audio.delete()
        } else if (sessionId != null && isStored(sessionId, audio)) {
            deleteStoredAudio(audio)
        }
    }

    fun discardSubmitted(sessionId: String, ownerId: String, submittedQuestionIds: Set<String>) {
        if (ownerId != accountId || submittedQuestionIds.isEmpty()) return
        discardQuestions(sessionId, submittedQuestionIds)
    }

    fun discardQuestions(sessionId: String, questionIds: Set<String>, keepAudio: File? = null) {
        val directory = sessionDirectory(sessionId) ?: return
        for (audioName in answerNames(directory)) {
            val audio = File(directory, audioName)
            if (audio != keepAudio && questionIdFrom(audioName) in questionIds) {
                deleteStoredAudio(audio)
            }
        }
    }

    private fun deleteStoredAudio(audio: File) {
        uploadMetadata(audio).delete()
        audio.delete()
        audio.parentFile?.let(::deleteIfEmpty)
    }

    private fun deleteIfEmpty(directory: File) = synchronized(directoryLock) {
        if (directory.list()?.isEmpty() == true) directory.delete()
    }

    private fun nextRecordingFile(sessionId: String, questionId: String, extension: String): File {
        if (extension !in AUDIO_EXTENSIONS) throw IOException("Unsupported recording extension")
        val directory = sessionDirectory(sessionId) ?: throw IOException("Missing account for pending answer")
        if (!directory.mkdirs() && !directory.isDirectory) {
            throw IOException("Unable to create pending answer directory")
        }
        // A version may hold a local recording, an uploaded ID, or both.
        val version = (answerNames(directory).maxOfOrNull(::recordingVersion) ?: 0L) + 1L
        return File(directory, "$ANSWER_PREFIX${Uri.encode(questionId)}$VERSION_SEPARATOR$version.$extension")
    }

    private fun accountDirectory(): File? = accountId?.let {
        File(context.noBackupFilesDir, "mock-test-answers/account_${Uri.encode(it)}")
    }

    private fun sessionDirectory(sessionId: String): File? = accountDirectory()?.let {
        File(it, "$SESSION_PREFIX${Uri.encode(sessionId)}")
    }

    private fun answerNames(directory: File): Sequence<String> = directory.list().orEmpty().asSequence()
        .map { it.removeSuffix(UPLOAD_SUFFIX) }
        .filter { it.startsWith(ANSWER_PREFIX) && it.substringAfterLast('.') in AUDIO_EXTENSIONS }
        .distinct()

    private fun questionIdFrom(audioName: String): String =
        Uri.decode(audioName.removePrefix(ANSWER_PREFIX).substringBeforeLast('.').substringBefore(VERSION_SEPARATOR))

    private fun recordingVersion(audioName: String): Long =
        audioName.substringBeforeLast('.').substringAfterLast(VERSION_SEPARATOR, "").toLongOrNull() ?: 0L

    private fun uploadMetadata(audio: File) = AtomicFile(File(audio.path + UPLOAD_SUFFIX))

    private companion object {
        val directoryLock = Any()
        const val SESSION_PREFIX = "session_"
        const val ANSWER_PREFIX = "answer_"
        val AUDIO_EXTENSIONS = setOf("wav", "m4a")
        const val UPLOAD_SUFFIX = ".upload"
        const val VERSION_SEPARATOR = '@'
    }
}
