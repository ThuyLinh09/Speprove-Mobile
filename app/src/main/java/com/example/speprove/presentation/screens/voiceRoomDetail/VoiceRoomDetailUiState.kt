package com.example.speprove.presentation.screens.voiceRoomDetail

import androidx.annotation.StringRes
import com.example.speprove.R
import com.example.speprove.data.audio.VoiceRoomAudioState
import com.example.speprove.domain.models.voiceRoom.VoiceRoomChatMessage
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPolicy
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.params.voiceRoom.UpdateVoiceRoomParams
import com.example.speprove.presentation.common.UiRequestState

enum class VoiceRoomDetailTab { ROOM, QUESTIONS, CHAT }

sealed interface VoiceRoomHostAction {
    data object Update : VoiceRoomHostAction
    data object Close : VoiceRoomHostAction
    data object RenewInvite : VoiceRoomHostAction
}

enum class VoiceRoomMemberAction(
    @get:StringRes val labelRes: Int,
    @get:StringRes val confirmationRes: Int,
    @get:StringRes val successRes: Int
) : VoiceRoomHostAction {
    UNMUTE(R.string.voice_room_unmute_member, R.string.voice_room_unmute_confirm, R.string.voice_room_member_unmuted),
    MUTE(R.string.voice_room_mute_member, R.string.voice_room_mute_confirm, R.string.voice_room_member_muted),
    TRANSFER(R.string.voice_room_transfer_host, R.string.voice_room_transfer_confirm, R.string.voice_room_host_transferred),
    KICK(R.string.voice_room_kick_member, R.string.voice_room_kick_confirm, R.string.voice_room_member_kicked)
}

data class VoiceRoomHostConfirmation(
    val action: VoiceRoomMemberAction,
    val participantId: String,
    val participantName: String
)

internal fun VoiceRoom.avatarOf(memberId: String): String? =
    members.firstOrNull { it.id == memberId }?.avatar ?: host.avatar.takeIf { memberId == host.id }

data class VoiceRoomDetailUiState(
    val room: VoiceRoom? = null,
    val selectedTab: VoiceRoomDetailTab = VoiceRoomDetailTab.ROOM,
    val showRoomSettings: Boolean = false,
    val hostConfirmation: VoiceRoomHostConfirmation? = null,
    val hostAction: VoiceRoomHostAction? = null,
    val hostActionState: UiRequestState = UiRequestState.Idle,
    val hostMessageRes: Int? = null,
    val pinState: UiRequestState = UiRequestState.Idle,
    val pinErrorRes: Int? = null,
    val pinNoticeId: Long? = null,
    val chatMessages: List<VoiceRoomChatMessage> = emptyList(),
    val messageDraft: String = "",
    val chatSendState: UiRequestState = UiRequestState.Idle,
    val chatErrorRes: Int? = null,
    val unreadChatCount: Int = 0,
    val audio: VoiceRoomAudioState = VoiceRoomAudioState(),
    val realtimeState: UiRequestState = UiRequestState.Idle,
    val roomUpdateState: UiRequestState = UiRequestState.Idle,
    val requiresRejoin: Boolean = false,
    val localParticipantId: String? = null,
    val memberCanPublish: Boolean? = null,
    val microphoneState: UiRequestState = UiRequestState.Idle,
    val microphonePermissionGranted: Boolean = false,
    val microphoneErrorRes: Int? = null,
    val leaveState: UiRequestState = UiRequestState.Idle,
    val exitMessageRes: Int? = null
) {
    val isHost: Boolean get() = room != null && localParticipantId != null && localParticipantId == room.host.id
    val hostBusy: Boolean get() = hostActionState == UiRequestState.Loading
    val closingRoom: Boolean get() = hostBusy && hostAction == VoiceRoomHostAction.Close
    val isLeaving: Boolean get() = leaveState == UiRequestState.Loading || leaveState == UiRequestState.Success
    val canInteract: Boolean get() = room != null && !requiresRejoin && !isLeaving && !closingRoom
    val canManageRoom: Boolean get() = canInteract && isHost && !hostBusy

    val canPinQuestions: Boolean
        get() = canInteract && (isHost || room?.questionPinPolicy == VoiceRoomPolicy.ALL)

    val canSendMessage: Boolean
        get() = canInteract && realtimeState == UiRequestState.Success &&
            chatSendState != UiRequestState.Loading && messageDraft.isNotBlank()

    val canUseMicrophone: Boolean
        get() = audio.canPublish && (isHost ||
            (memberCanPublish ?: (room?.speakingPolicy == VoiceRoomPolicy.ALL)))
}

internal fun UpdateVoiceRoomParams.isValidFor(currentParticipants: Int): Boolean {
    val maximum = maxParticipants ?: return false
    return title.orEmpty().trim().length in 1..100 && maximum in 2..10 &&
        maximum >= currentParticipants && welcomeMessage.orEmpty().length <= 300
}
