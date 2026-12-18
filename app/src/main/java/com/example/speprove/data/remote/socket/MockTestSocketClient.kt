package com.example.speprove.data.remote.socket

import com.example.speprove.data.remote.ApiInterface
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

class MockTestSocketClient @Inject constructor(private val api: ApiInterface) {
    sealed interface Update {
        data object Connected : Update
        data class Session(val id: String) : Update
    }

    fun updates(): Flow<Update> = api.socketUpdates<Update>(
        event = "mock-test:updated",
        connected = Update.Connected
    ) { event ->
        val id = event.optString("speakingSessionId")
        if (id.isNullOrBlank()) null else Update.Session(id)
    }.catch { error ->
        if (error is CancellationException) throw error
    }
}
