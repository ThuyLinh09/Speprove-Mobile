package com.example.speprove.data.remote.socket

import com.example.speprove.data.remote.ApiInterface
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

class AttemptSocketClient @Inject constructor(private val api: ApiInterface) {
    sealed interface Update {
        data object Connected : Update
        data object Disconnected : Update
        data class Attempt(val id: String, val status: String) : Update
    }

    fun updates(questionId: String): Flow<Update> = api.socketUpdates<Update>(
        event = "attempt:updated",
        connected = Update.Connected,
        retrySignal = Update.Disconnected
    ) { event ->
        val id = event.optString("attemptId")
        if (event.optString("questionId") == questionId && event.isNull("mockTestId") && id.isNotBlank()) {
            Update.Attempt(id, event.optString("status"))
        } else null
    }.catch { error ->
        if (error is CancellationException) throw error
    }
}
