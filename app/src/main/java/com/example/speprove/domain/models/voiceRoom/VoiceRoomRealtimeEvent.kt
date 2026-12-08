package com.example.speprove.domain.models.voiceRoom

import com.example.speprove.domain.exception.AppException

sealed interface VoiceRoomRealtimeEvent {
    data object Connecting : VoiceRoomRealtimeEvent
    data object Connected : VoiceRoomRealtimeEvent
    data class Disconnected(val error: AppException) : VoiceRoomRealtimeEvent
    data class ChatMessageReceived(val message: VoiceRoomChatMessage) : VoiceRoomRealtimeEvent
    data class QuestionPinned(val roomId: String, val question: PinnedQuestion) : VoiceRoomRealtimeEvent
    data class QuestionUnpinned(val roomId: String) : VoiceRoomRealtimeEvent
    data class HostTransferred(val roomId: String, val host: VoiceRoomHost) : VoiceRoomRealtimeEvent
    data class RoomChanged(val roomId: String) : VoiceRoomRealtimeEvent
    data class ParticipantCountChanged(val roomId: String, val count: Int) : VoiceRoomRealtimeEvent
    data class RoomClosed(val roomId: String) : VoiceRoomRealtimeEvent
    data class SpeakingPermissionChanged(val userId: String, val canPublish: Boolean) : VoiceRoomRealtimeEvent
    data class MemberKicked(val userId: String) : VoiceRoomRealtimeEvent
}
