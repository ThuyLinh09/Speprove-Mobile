package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.mockTest.SpeakingSessionMapper
import com.example.speprove.data.mapper.mockTest.SpeakingSessionQuestionMapper
import com.example.speprove.data.mapper.pagination.PaginationMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionHistoryPage
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion
import com.example.speprove.domain.params.mockTest.CreateNewSessionParams
import com.example.speprove.domain.repository.MockTestRepository
import javax.inject.Inject

class MockTestRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
) : MockTestRepository {
    override suspend fun getActiveSpeakingSession(): SpeakingSession? =
        ApiRequest.requireBody { apiInterface.getActiveSpeakingSession() }.data?.let(SpeakingSessionMapper::toDomain)

    override suspend fun createNewSession(params: CreateNewSessionParams): SpeakingSession {
        val data = ApiRequest.requireData { apiInterface.createNewSession(params) }
        return SpeakingSessionMapper.toDomain(data)
    }

    override suspend fun getCurrentQuestion(id: String): SpeakingSessionQuestion {
        val data = ApiRequest.requireData { apiInterface.getCurrentQuestion(id) }
        return SpeakingSessionQuestionMapper.toDomain(data)
    }

    override suspend fun getSpeakingSessions(page: Int, limit: Int): SpeakingSessionHistoryPage =
        getSpeakingSessions(ListQuery(page = page, limit = limit))

    override suspend fun getSpeakingSessionsByFinishedAt(page: Int, limit: Int): SpeakingSessionHistoryPage =
        getSpeakingSessions(ListQuery(page = page, limit = limit, sortBy = "finishedAt"))

    private suspend fun getSpeakingSessions(query: ListQuery): SpeakingSessionHistoryPage {
        val body = ApiRequest.requireBody {
            apiInterface.getSpeakingSessions(query.toQueryMap())
        }
        val data = body.data ?: throw AppException.InvalidServerResponse
        val pagination = body.meta ?: throw AppException.InvalidServerResponse
        return SpeakingSessionHistoryPage(
            items = SpeakingSessionMapper.mapList(data),
            pagination = PaginationMapper.toDomain(pagination)
        )
    }

    override suspend fun getSpeakingSession(id: String): SpeakingSession {
        val data = ApiRequest.requireData { apiInterface.getSpeakingSession(id) }
        return SpeakingSessionMapper.toDomain(data)
    }

    override suspend fun retrySpeakingSession(id: String): SpeakingSession {
        val data = ApiRequest.requireData { apiInterface.retrySpeakingSession(id) }
        return SpeakingSessionMapper.toDomain(data)
    }
}
