package com.example.speprove.data.remote.socket

import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

class MockTestSocketClient @Inject constructor(private val api: ApiInterface) {
    sealed interface Update {
        data object Connected : Update
        data object Disconnected : Update
        data class Session(val id: String, val status: SpeakingSessionStatus) : Update
    }

    fun updates(): Flow<Update> = api.socketUpdates<Update>(
        event = "mock-test:updated",
        connected = Update.Connected,
        retrySignal = Update.Disconnected
    ) { event ->
        val id = event.optString("mockTestId")
        val status = event.optString("status")
        if (id.isBlank() || event.isNull("mockTestId")) null
        else Update.Session(id, SpeakingSessionStatus.entries.firstOrNull { it.name == status } ?: SpeakingSessionStatus.UNKNOWN)
    }.catch { error ->
        if (error is CancellationException) throw error
    }
}
