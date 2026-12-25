package com.example.speprove.data.local

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.remote.SessionCalls
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionCleanup @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val tokens: TokenStorage,
    private val calls: SessionCalls,
    private val recorder: AudioRecorder,
    private val learningPath: LearningPathStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun start() {
        scope.launch {
            var previous: Long? = null
            tokens.sessionChanges.collectLatest { version ->
                val ended = previous
                previous = tokens.accountSessionGeneration()
                if (ended == null || ended == previous) return@collectLatest

                calls.cancel(ended)
                learningPath.notifyChanged()
                if (previous != null) return@collectLatest
                val cutoff = System.currentTimeMillis()
                recorder.cancelRecording()
                scope.launch(Dispatchers.IO) { removeTemporaryFiles(cutoff, version) }
                try {
                    withTimeoutOrNull(3_000L) {
                        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Log.w("SessionCleanup", "Credential cleanup failed: ${error.javaClass.simpleName}")
                }
            }
        }
    }

    private fun removeTemporaryFiles(cutoff: Long, version: Long) {
        for (file in context.cacheDir.listFiles().orEmpty()) {
            if (tokens.sessionChanges.value != version) return
            val recording = file.name.startsWith("recording_") && file.extension == "wav"
            if (!recording && !file.name.startsWith("profile-avatar-")) continue
            if (file.isFile && file.lastModified() <= cutoff && !file.delete()) {
                Log.w("SessionCleanup", "Could not delete a temporary file")
            }
        }
    }
}
