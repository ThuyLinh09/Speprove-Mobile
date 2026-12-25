package com.example.speprove.data.mapper.voiceRoom

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.voiceRoom.VoiceRoomResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomHost
import com.example.speprove.domain.models.voiceRoom.VoiceRoomMember

object VoiceRoomMapper : BaseMapper<VoiceRoomResponse, VoiceRoom> {
    override fun toDomain(response: VoiceRoomResponse): VoiceRoom = VoiceRoom(
        id = response.id,
        title = response.title,
        topicType = response.topicType ?: throw AppException.InvalidServerResponse,
        level = response.level ?: throw AppException.InvalidServerResponse,
        maxParticipants = response.maxParticipants,
        isPrivate = response.isPrivate,
        host = VoiceRoomHost(response.host.id, response.host.name, response.host.avatar),
        status = response.status ?: throw AppException.InvalidServerResponse,
        currentParticipants = response.currentParticipants,
        members = response.members.orEmpty().map { VoiceRoomMember(it.id, it.name, it.avatar) },
        speakingPolicy = response.speakingPolicy ?: throw AppException.InvalidServerResponse,
        questionPinPolicy = response.questionPinPolicy ?: throw AppException.InvalidServerResponse,
        createdAt = response.createdAt,
        inviteCode = response.inviteCode,
        welcomeMessage = response.welcomeMessage,
        pinnedQuestion = response.pinnedQuestion?.let(PinnedQuestionMapper::toDomainOrNull)
    )
}
