package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.voice.VoiceMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.voice.UpdateSelectedVoiceParams
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.domain.repository.VoiceRepository
import javax.inject.Inject

class VoiceRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
) : VoiceRepository {
    override suspend fun getListVoice(): List<Voice> {
        val data = ApiRequest.requireData { apiInterface.getListVoice() }
        return VoiceMapper.mapList(data)
    }

    override suspend fun getSampleAudioUrl(voiceId: String): String {
        val url = ApiRequest.requireData { apiInterface.getVoiceSample(voiceId) }.audioUrl
        if (url.isNullOrBlank()) throw AppException.InvalidServerResponse
        return url
    }

    override suspend fun updateSelectedVoice(params: UpdateSelectedVoiceParams) {
        ApiRequest.requireSuccess {
            apiInterface.updateSelectedVoice(params)
        }
    }
}
