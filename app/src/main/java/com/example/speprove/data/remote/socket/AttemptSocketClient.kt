package com.example.speprove.data.remote.socket

import com.example.speprove.data.mapper.attempt.AttemptsMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.attempt.AttemptResponse
import com.example.speprove.domain.models.attempt.AssessmentStage
import com.example.speprove.domain.models.attempt.StageStatus
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

class AttemptSocketClient @Inject constructor(private val api: ApiInterface) {
    sealed interface Update {
        data object Connected : Update
        data object Disconnected : Update
        data class Attempt(
            val id: String,
            val status: String,
            val stages: Map<AssessmentStage, StageStatus>
        ) : Update
    }

    fun updates(questionId: String): Flow<Update> = api.socketUpdates<Update>(
        event = "attempt:updated",
        connected = Update.Connected,
        retrySignal = Update.Disconnected
    ) { event ->
        val id = event.optString("attemptId")
        if (event.optString("questionId") == questionId && event.isNull("mockTestId") && id.isNotBlank()) {
            val stages = event.optJSONArray("stages")
            val steps = if (stages == null) emptyList() else (0 until stages.length()).mapNotNull { index ->
                val step = stages.optJSONObject(index) ?: return@mapNotNull null
                AttemptResponse.Stage(step.optString("name"), step.optString("status"))
            }
            Update.Attempt(id, event.optString("status"), AttemptsMapper.mapStages(steps))
        } else null
    }.catch { error ->
        if (error is CancellationException) throw error
    }
}
