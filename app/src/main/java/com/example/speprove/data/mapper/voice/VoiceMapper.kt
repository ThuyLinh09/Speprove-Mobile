package com.example.speprove.data.mapper.voice

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.voice.VoiceResponse
import com.example.speprove.domain.models.voice.Voice

object VoiceMapper: BaseMapper<VoiceResponse, Voice> {
    override fun toDomain(response: VoiceResponse): Voice {
        return Voice(
            id = response.id,
            name = response.name,
            voiceCode = response.voiceCode,
            gender = if (response.gender == "FEMALE" || response.gender == "1") 1 else 0,
            locale = response.locale,
            sampleAudioUrl = response.sampleAudioUrl.orEmpty(),
            isDefault = response.isDefault
        )
    }
}
