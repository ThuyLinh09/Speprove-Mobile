package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.mapper.voice.VoiceMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.domain.params.voice.UpdateSelectedVoiceParams
import com.example.speprove.domain.repository.AccountRepository
import com.example.speprove.domain.repository.VoiceRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

class VoiceRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface,
    private val tokenStorage: TokenStorage,
    private val accountRepository: AccountRepository
) : VoiceRepository {
    private val preferenceLock = Mutex()
    private var guestVoiceId: String? = null

    override suspend fun getPreferredVoiceId(): String = preferenceLock.withLock {
        val generation = tokenStorage.accountSessionGeneration()
        if (generation == null) {
            return@withLock guestVoiceId ?: defaultVoiceId().also { guestVoiceId = it }
        }
        guestVoiceId = null
        tokenStorage.getSelectedVoiceId()?.let { return@withLock it }
        val preferred = accountRepository.getProfile().selectedVoiceId?.takeIf { it.isNotBlank() }
            ?: defaultVoiceId()
        currentCoroutineContext().ensureActive()
        if (generation != tokenStorage.accountSessionGeneration()) throw AppException.TokenMissing
        tokenStorage.getSelectedVoiceId() ?: preferred.also {
            tokenStorage.saveSelectedVoiceId(it, generation)
        }
    }

    private suspend fun defaultVoiceId(): String =
        ApiRequest.requireData { apiInterface.getDefaultVoice() }.id.takeUnless { it.isNullOrBlank() }
            ?: throw AppException.InvalidServerResponse

    override suspend fun getListVoice(): List<Voice> {
        val data = ApiRequest.requireData { apiInterface.getListVoice() }
        return VoiceMapper.mapList(data)
    }

    override suspend fun getSampleAudioUrl(voiceId: String): String {
        return ApiRequest.requireAudioUrl { apiInterface.getVoiceSample(voiceId) }
    }

    override suspend fun updateSelectedVoice(params: UpdateSelectedVoiceParams) {
        ApiRequest.requireSuccess {
            apiInterface.updateSelectedVoice(params)
        }
    }
}
