package com.example.speprove.data.mapper.voiceRoom

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.voiceRoom.VoiceRoomResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomHost
import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomMember
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPolicy
import com.example.speprove.domain.models.voiceRoom.VoiceRoomStatus
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType

object VoiceRoomMapper : BaseMapper<VoiceRoomResponse, VoiceRoom> {
    override fun toDomain(response: VoiceRoomResponse): VoiceRoom = VoiceRoom(
        id = response.id,
        title = response.title,
        topicType = VoiceRoomTopicType.entries.firstOrNull { it.value == response.topicType }
            ?: throw AppException.InvalidServerResponse,
        level = VoiceRoomLevel.entries.firstOrNull { it.value == response.level }
            ?: throw AppException.InvalidServerResponse,
        maxParticipants = response.maxParticipants,
        isPrivate = response.isPrivate,
        host = VoiceRoomHost(response.host.id, response.host.name, response.host.avatar),
        status = VoiceRoomStatus.entries.firstOrNull { it.value == response.status }
            ?: throw AppException.InvalidServerResponse,
        currentParticipants = response.currentParticipants,
        members = response.members.orEmpty().map { VoiceRoomMember(it.id, it.name, it.avatar) },
        speakingPolicy = VoiceRoomPolicy.entries.firstOrNull { it.value == response.speakingPolicy }
            ?: throw AppException.InvalidServerResponse,
        questionPinPolicy = VoiceRoomPolicy.entries.firstOrNull { it.value == response.questionPinPolicy }
            ?: throw AppException.InvalidServerResponse,
        createdAt = response.createdAt,
        pinCode = response.pinCode,
        welcomeMessage = response.welcomeMessage,
        pinnedQuestion = response.pinnedQuestion?.let(PinnedQuestionMapper::toDomainOrNull)
    )
}
