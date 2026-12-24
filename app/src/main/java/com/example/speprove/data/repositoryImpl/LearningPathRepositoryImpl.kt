package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.local.LearningPathStore
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.mapper.learningPath.LearningPathMapper
import com.example.speprove.data.mapper.learningPath.LearningProgressMapper
import com.example.speprove.data.mapper.learningPath.PaceOptionMapper
import com.example.speprove.data.mapper.learningPath.PathHistoryMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.data.remote.dto.learningPath.LearningPathResponse
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.learningPath.LearningPath
import com.example.speprove.domain.models.learningPath.LearningProgress
import com.example.speprove.domain.models.learningPath.PaceOption
import com.example.speprove.domain.params.learningPath.SaveGoalParams
import com.example.speprove.domain.repository.LearningPathRepository
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import javax.inject.Inject

class LearningPathRepositoryImpl @Inject constructor(
    private val api: ApiInterface,
    private val store: LearningPathStore,
    private val tokens: TokenStorage
) : LearningPathRepository {
    override suspend fun getLearningPath(): LearningPath = requestPath { api.getLearningPath() }

    override suspend fun saveGoal(params: SaveGoalParams): LearningPath {
        // The API needs an explicit null for an open exam date, which Gson leaves out
        val body = JSONObject()
            .put("targetBand", params.targetBand)
            .put("examDate", params.examDate ?: JSONObject.NULL)
            .put("studyDays", JSONArray(params.studyDays))
            .put("pace", params.pace.name)
        params.speakingBand?.let { body.put("speakingBand", it) }
        val request = body.toString().toRequestBody("application/json".toMediaType())
        return requestPath { api.saveLearningGoal(request) }
    }

    override suspend fun getPaceOptions(speakingBand: Double?, targetBand: Double): List<PaceOption> =
        PaceOptionMapper.mapList(ApiRequest.requireData { api.getPaceOptions(speakingBand, targetBand) })

    override suspend fun startLevelTest(): String =
        ApiRequest.requireData { api.startLevelTest() }.mockTestId?.takeIf { it.isNotBlank() }
            ?: throw AppException.InvalidServerResponse

    override suspend fun completeTask(taskId: String): LearningPath = requestPath { api.completePathTask(taskId) }

    override suspend fun getProgress(): LearningProgress =
        LearningProgressMapper.toDomain(ApiRequest.requireData { api.getLearningProgress() })

    override suspend fun getWeeks(page: Int, limit: Int) = ApiRequest.requirePage(PathHistoryMapper) {
        api.getLearningWeeks(ListQuery(page = page, limit = limit, sortBy = null).toQueryMap())
    }

    private suspend fun requestPath(
        request: suspend () -> Response<ApiResponse<LearningPathResponse>>
    ): LearningPath {
        val generation = tokens.accountSessionGeneration()
        val path = LearningPathMapper.toDomain(ApiRequest.requireData(request = request))
        store.save(path, generation)
        return path
    }
}
