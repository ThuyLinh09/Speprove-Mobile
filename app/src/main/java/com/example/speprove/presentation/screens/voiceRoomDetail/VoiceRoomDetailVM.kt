package com.example.speprove.presentation.screens.voiceRoomDetail

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.audio.VoiceRoomAudioClient
import com.example.speprove.data.audio.VoiceRoomAudioStatus
import com.example.speprove.data.audio.VoiceRoomDisconnectReason
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.models.voiceRoom.PinnedQuestion
import com.example.speprove.domain.models.voiceRoom.VoiceRoomChatMessage
import com.example.speprove.domain.models.voiceRoom.VoiceRoomConnection
import com.example.speprove.domain.models.voiceRoom.VoiceRoomRealtimeEvent
import com.example.speprove.domain.models.voiceRoom.VoiceRoomHost
import com.example.speprove.domain.params.voiceRoom.UpdateVoiceRoomParams
import com.example.speprove.domain.params.voiceRoom.VoiceRoomParticipantParams
import com.example.speprove.domain.params.voiceRoom.PinVoiceRoomQuestionParams
import com.example.speprove.domain.params.voiceRoom.SendVoiceRoomMessageParams
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.VoiceRoomUseCase
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.navigation.VoiceRoomNavigationState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

@HiltViewModel
class VoiceRoomDetailVM @Inject constructor(
    private val voiceRoomUseCase: VoiceRoomUseCase,
    private val navigationState: VoiceRoomNavigationState,
    private val audioClient: VoiceRoomAudioClient,
    private val accountUseCase: AccountUseCase
) : ViewModel() {
    private var hostJob: Job? = null
    private var hostRevision = 0L
    private var pinJob: Job? = null
    private var accountJob: Job? = null
    private var pinRevision = 0L
    private var chatSendJob: Job? = null
    private var currentAccount: Account? = null
    private var realtimeJob: Job? = null
    private var roomRefreshJob: Job? = null
    private var roomDirty = false
    private var roomRequestVersion = 0L
    private var appliedRoomVersion = 0L
    private val speakingPermissions = mutableMapOf<String, Boolean>()
    private val kickedMembers = mutableSetOf<String>()
    private var roomId: String? = null
    private var connection: VoiceRoomConnection? = null
    private var connectJob: Job? = null
    private var microphoneJob: Job? = null
    private var screenActive = false
    private var inPictureInPicture = false
    private var resumeConnection = false
    private var roomAudioMuted = false
    private val _uiState = MutableStateFlow(VoiceRoomDetailUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            audioClient.state.collect { audio ->
                val previous = _uiState.value
                val localId = audio.participants.firstOrNull { it.isLocal }?.id?.takeIf { it.isNotBlank() } ?: previous.localParticipantId
                if (localId != null && previous.audio.status == VoiceRoomAudioStatus.CONNECTED &&
                    audio.status == VoiceRoomAudioStatus.CONNECTED && previous.audio.canPublish != audio.canPublish
                ) speakingPermissions[localId] = audio.canPublish
                _uiState.update { state ->
                    val microphoneRecovered = audio.status == VoiceRoomAudioStatus.CONNECTED &&
                        audio.microphoneEnabled != state.audio.microphoneEnabled &&
                        state.microphoneErrorRes == R.string.voice_room_microphone_failed
                    state.copy(audio = audio, localParticipantId = localId,
                        microphoneState = if (microphoneRecovered) UiRequestState.Success else state.microphoneState,
                        microphoneErrorRes = if (microphoneRecovered) null else state.microphoneErrorRes,
                        memberCanPublish = localId?.let { speakingPermissions[it] },
                        room = state.room?.let { room ->
                            if (audio.status == VoiceRoomAudioStatus.CONNECTED) {
                                room.copy(currentParticipants = audio.participants.size)
                            } else room
                        })
                }
                val message = when (audio.disconnectReason) {
                    VoiceRoomDisconnectReason.ROOM_CLOSED -> R.string.voice_room_closed
                    VoiceRoomDisconnectReason.REMOVED -> R.string.voice_room_removed
                    VoiceRoomDisconnectReason.DUPLICATE_IDENTITY -> R.string.voice_room_duplicate_connection
                    else -> if (localId != null && localId in kickedMembers) R.string.voice_room_removed else null
                }
                if (message != null) exitFromServer(message)
                else enforceSpeakingPermission()
            }
        }
    }

    fun load(roomId: String) {
        if (this.roomId == roomId) return
        this.roomId = roomId
        connection = navigationState.takeConnection(roomId)
        _uiState.update { VoiceRoomDetailUiState(room = connection?.room,
            microphonePermissionGranted = it.microphonePermissionGranted) }
        if (screenActive) {
            startRealtime()
            connect()
        }
    }

    fun connect() {
        val credentials = connection ?: return
        if (!screenActive || isLeaving() || connectJob?.isActive == true ||
            _uiState.value.audio.status in listOf(VoiceRoomAudioStatus.CONNECTED, VoiceRoomAudioStatus.RECONNECTING)
        ) return
        if (_uiState.value.audio.disconnectReason in listOf(VoiceRoomDisconnectReason.ROOM_CLOSED,
                VoiceRoomDisconnectReason.REMOVED, VoiceRoomDisconnectReason.DUPLICATE_IDENTITY)
        ) return
        microphoneJob?.cancel()
        _uiState.update { it.copy(microphoneState = UiRequestState.Idle, microphoneErrorRes = null) }
        audioClient.disconnect()
        connectJob = viewModelScope.launch {
            try {
                withTimeout(30_000) {
                    // Check the backend before reusing credentials so a closed room is not recreated.
                    fetchRoomDetails()
                    ensureActive()
                    audioClient.connect(credentials.serverUrl, credentials.token, roomAudioMuted)
                }
            } catch (error: TimeoutCancellationException) {
                ensureActive()
                audioClient.disconnect(VoiceRoomDisconnectReason.CONNECTION_FAILED)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                val reason = if (error == AppException.NotFound || error == AppException.ResourceGone)
                    VoiceRoomDisconnectReason.ROOM_CLOSED else VoiceRoomDisconnectReason.CONNECTION_FAILED
                if (_uiState.value.audio.status != VoiceRoomAudioStatus.DISCONNECTED) audioClient.disconnect(reason)
            }
        }
    }

    fun setMicrophonePermission(granted: Boolean) {
        _uiState.update { it.copy(microphonePermissionGranted = granted,
            microphoneErrorRes = if (granted) null else R.string.voice_room_microphone_permission) }
        if (!granted) {
            microphoneJob?.cancel()
            audioClient.stopMicrophone()
            _uiState.update { it.copy(microphoneState = UiRequestState.Idle) }
        }
    }

    fun toggleMicrophone() {
        setMicrophoneEnabled(!_uiState.value.audio.microphoneEnabled)
    }

    fun setMicrophoneEnabled(enabled: Boolean) {
        val state = _uiState.value
        if (!screenActive || isLeaving() || microphoneJob?.isActive == true ||
            state.audio.status != VoiceRoomAudioStatus.CONNECTED || state.audio.microphoneEnabled == enabled
        ) return
        if (enabled && !state.microphonePermissionGranted) {
            setMicrophonePermission(false)
            return
        }
        if (enabled && !state.canUseMicrophone) {
            _uiState.update { it.copy(microphoneErrorRes = R.string.voice_room_microphone_restricted) }
            return
        }
        _uiState.update { it.copy(microphoneState = UiRequestState.Loading, microphoneErrorRes = null) }
        microphoneJob = viewModelScope.launch {
            try {
                val success = withTimeout(15_000) { audioClient.setMicrophoneEnabled(enabled) }
                ensureActive()
                if (!screenActive || isLeaving()) {
                    audioClient.stopMicrophone()
                    return@launch
                }
                _uiState.update { it.copy(microphoneState = if (success) UiRequestState.Success
                    else UiRequestState.Error(AppException.ExternalService),
                    microphoneErrorRes = if (success) null else R.string.voice_room_microphone_failed) }
            } catch (error: TimeoutCancellationException) {
                ensureActive()
                audioClient.stopMicrophone()
                microphoneFailed(R.string.voice_room_microphone_failed)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                audioClient.stopMicrophone()
                if (error is SecurityException) setMicrophonePermission(false)
                microphoneFailed(if (error is SecurityException) R.string.voice_room_microphone_permission
                    else R.string.voice_room_microphone_failed)
            }
        }
    }

    fun toggleRoomAudio() {
        if (!isLeaving() && _uiState.value.audio.status == VoiceRoomAudioStatus.CONNECTED) {
            roomAudioMuted = !_uiState.value.audio.roomAudioMuted
            audioClient.setRoomAudioMuted(roomAudioMuted)
        }
    }

    fun onScreenStarted() {
        screenActive = true
        if (!inPictureInPicture && _uiState.value.selectedTab == VoiceRoomDetailTab.CHAT) {
            _uiState.update { it.copy(unreadChatCount = 0) }
        }
        loadCurrentAccount()
        startRealtime()
        if (resumeConnection || _uiState.value.audio.status == VoiceRoomAudioStatus.IDLE) {
            resumeConnection = false
            connect()
        }
    }

    fun onPictureInPictureChanged(isInPictureInPicture: Boolean) {
        if (inPictureInPicture == isInPictureInPicture) return
        inPictureInPicture = isInPictureInPicture
        if (screenActive && !inPictureInPicture && _uiState.value.selectedTab == VoiceRoomDetailTab.CHAT) {
            _uiState.update { it.copy(unreadChatCount = 0) }
        }
    }

    fun onScreenStopped() {
        screenActive = false
        stopRealtime()
        resumeConnection = connection != null && !isLeaving() &&
            _uiState.value.audio.status in listOf(VoiceRoomAudioStatus.CONNECTED,
                VoiceRoomAudioStatus.CONNECTING, VoiceRoomAudioStatus.RECONNECTING)
        val reason = _uiState.value.audio.disconnectReason
        connectJob?.cancel()
        microphoneJob?.cancel()
        audioClient.disconnect(reason)
        _uiState.update { it.copy(microphoneState = UiRequestState.Idle) }
    }

    fun leaveRoom() {
        if (isLeaving() || _uiState.value.closingRoom) return
        val id = roomId ?: return
        val alreadyRemoved = _uiState.value.audio.disconnectReason in listOf(
            VoiceRoomDisconnectReason.ROOM_CLOSED, VoiceRoomDisconnectReason.REMOVED,
            VoiceRoomDisconnectReason.DUPLICATE_IDENTITY
        )
        _uiState.update { it.copy(leaveState = UiRequestState.Loading, microphoneState = UiRequestState.Idle) }
        stopRealtime()
        connectJob?.cancel()
        microphoneJob?.cancel()
        audioClient.disconnect()
        resumeConnection = false
        if (connection == null || alreadyRemoved) {
            // Leaving an old session must not remove the same account on another device.
            connection = null
            _uiState.update { it.copy(leaveState = UiRequestState.Success) }
            return
        }
        viewModelScope.launch {
            val synced = try {
                withTimeoutOrNull(8_000) { voiceRoomUseCase.leaveRoom(id); true } ?: false
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                val roomUnavailable = error == AppException.NotFound ||
                    error == AppException.ResourceGone || error == AppException.BadRequest
                if (!roomUnavailable) Log.w("VoiceRoomDetailVM", "Could not notify the server when leaving a room")
                roomUnavailable
            }
            ensureActive()
            connection = null
            val messageRes = if (synced) null else R.string.voice_room_leave_sync_error
            navigationState.setExitMessage(messageRes)
            _uiState.update { it.copy(room = null, leaveState = UiRequestState.Success, exitMessageRes = messageRes) }
        }
    }

    private fun loadCurrentAccount() {
        if (currentAccount != null || accountJob?.isActive == true || isLeaving()) return
        accountJob = viewModelScope.launch {
            try {
                val account = withTimeout(15_000) { accountUseCase.getProfile() }
                ensureActive()
                currentAccount = account
                if (!isLeaving()) _uiState.update {
                    it.copy(localParticipantId = it.localParticipantId ?: account.id)
                }
            } catch (error: CancellationException) {
                if (error !is TimeoutCancellationException) throw error
            } catch (error: Exception) {
                // LiveKit also provides the local identity; retry the profile on the next visit.
            }
        }
    }

    fun showRoomSettings() {
        if (_uiState.value.canManageRoom) _uiState.update {
            it.copy(showRoomSettings = true, hostActionState = UiRequestState.Idle, hostMessageRes = null)
        }
    }

    fun dismissRoomSettings() {
        if (!_uiState.value.hostBusy) _uiState.update { it.copy(showRoomSettings = false) }
    }

    fun requestHostAction(action: VoiceRoomHostAction, participantId: String? = null) {
        val state = _uiState.value
        if (!state.canManageRoom || action == VoiceRoomHostAction.UPDATE) return
        val participant = state.audio.participants.firstOrNull { it.id == participantId && !it.isLocal }
        if (action != VoiceRoomHostAction.CLOSE && (participant == null || participant.id == state.room?.host?.id)) return
        _uiState.update { it.copy(hostConfirmation = VoiceRoomHostConfirmation(action, participantId,
            participant?.name.orEmpty()), hostActionState = UiRequestState.Idle, hostMessageRes = null) }
    }

    fun dismissHostConfirmation() {
        if (!_uiState.value.hostBusy) _uiState.update { it.copy(hostConfirmation = null) }
    }

    fun saveRoomSettings(params: UpdateVoiceRoomParams) {
        val state = _uiState.value
        if (!state.canManageRoom || !state.showRoomSettings) return
        val title = params.title?.trim().orEmpty()
        val max = params.maxParticipants ?: 0
        val pin = params.pinCode.orEmpty()
        val welcome = params.welcomeMessage?.trim().orEmpty()
        if (title.isBlank() || title.length > 100 || max !in 2..10 ||
            max < (state.room?.currentParticipants ?: 0) ||
            (params.isPrivate == true && !pin.matches(Regex("[0-9]{6}"))) || welcome.length > 300) {
            _uiState.update { it.copy(hostActionState = UiRequestState.Error(AppException.Validation),
                hostMessageRes = R.string.voice_room_settings_invalid) }
            return
        }
        runHostAction(VoiceRoomHostAction.UPDATE) { id ->
            voiceRoomUseCase.updateRoom(id, params.copy(title = title, welcomeMessage = welcome,
                pinCode = pin.takeIf { params.isPrivate == true }))
            _uiState.update { it.copy(showRoomSettings = false) }
        }
    }

    fun confirmHostAction() {
        val state = _uiState.value
        val confirmation = state.hostConfirmation ?: return
        if (!state.canManageRoom) return
        val target = confirmation.participantId
        if (confirmation.action != VoiceRoomHostAction.CLOSE &&
            (target == null || target == state.localParticipantId || target == state.room?.host?.id ||
                state.audio.participants.none { it.id == target && !it.isLocal })) {
            _uiState.update { it.copy(hostActionState = UiRequestState.Error(AppException.BadRequest),
                hostMessageRes = R.string.voice_room_member_unavailable) }
            return
        }
        val revision = hostRevision
        runHostAction(confirmation.action) { id ->
            val params = target?.let { VoiceRoomParticipantParams(it) }
            when (confirmation.action) {
                VoiceRoomHostAction.CLOSE -> {
                    voiceRoomUseCase.closeRoom(id)
                    exitFromServer(R.string.voice_room_closed_by_you)
                }
                VoiceRoomHostAction.TRANSFER -> {
                    val room = voiceRoomUseCase.transferHost(id, requireNotNull(params))
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    if (!isLeaving() && hostRevision == revision) applyHostTransfer(room.host)
                }
                VoiceRoomHostAction.MUTE -> voiceRoomUseCase.muteParticipant(id, requireNotNull(params))
                VoiceRoomHostAction.UNMUTE -> voiceRoomUseCase.unmuteParticipant(id, requireNotNull(params))
                VoiceRoomHostAction.KICK -> voiceRoomUseCase.kickParticipant(id, requireNotNull(params))
                VoiceRoomHostAction.UPDATE -> Unit
            }
        }
    }

    private fun runHostAction(action: VoiceRoomHostAction, operation: suspend (String) -> Unit) {
        val id = roomId ?: return
        if (!screenActive || !_uiState.value.canManageRoom || hostJob?.isActive == true) return
        _uiState.update { it.copy(hostAction = action, hostActionState = UiRequestState.Loading, hostMessageRes = null) }
        hostJob = viewModelScope.launch {
            try {
                withTimeout(20_000) { operation(id) }
                ensureActive()
                if (isLeaving()) return@launch
                appliedRoomVersion = ++roomRequestVersion
                _uiState.update { it.copy(hostConfirmation = null, hostActionState = UiRequestState.Success,
                    hostMessageRes = when (action) {
                        VoiceRoomHostAction.UPDATE -> R.string.voice_room_settings_saved
                        VoiceRoomHostAction.TRANSFER -> R.string.voice_room_host_transferred
                        VoiceRoomHostAction.MUTE -> R.string.voice_room_member_muted
                        VoiceRoomHostAction.UNMUTE -> R.string.voice_room_member_unmuted
                        VoiceRoomHostAction.KICK -> R.string.voice_room_member_kicked
                        VoiceRoomHostAction.CLOSE -> R.string.voice_room_closed_by_you
                    }) }
                requestRoomRefresh()
            } catch (error: TimeoutCancellationException) {
                ensureActive()
                hostActionFailed(AppException.ServiceTimeout, action)
            } catch (error: CancellationException) {
                _uiState.update { it.copy(hostActionState = UiRequestState.Idle) }
                throw error
            } catch (error: Exception) {
                ensureActive()
                hostActionFailed(error as? AppException ?: AppException.Unknow, action)
            }
        }
    }

    private fun hostActionFailed(error: AppException, action: VoiceRoomHostAction) {
        if (isLeaving()) return
        _uiState.update { it.copy(hostActionState = UiRequestState.Error(error), hostMessageRes = when (error) {
            AppException.Forbidden, AppException.PermissionDenied -> R.string.voice_room_host_permission_lost
            AppException.BadRequest -> if (action == VoiceRoomHostAction.UPDATE) R.string.voice_room_settings_rejected
                else R.string.voice_room_member_action_rejected
            else -> ErrorMessageProvider.get(error)
        }) }
        requestRoomRefresh()
    }

    private fun applyHostTransfer(host: VoiceRoomHost) {
        hostRevision++
        appliedRoomVersion = ++roomRequestVersion
        _uiState.update { state -> state.copy(room = state.room?.let { room ->
            room.copy(host = host, pinCode = if (state.localParticipantId == host.id) room.pinCode else null)
        }, showRoomSettings = false, hostConfirmation = null) }
        enforceSpeakingPermission()
        requestRoomRefresh()
    }

    fun pinQuestion(questionId: String) = updatePinnedQuestion(questionId)

    fun unpinQuestion() {
        if (_uiState.value.room?.pinnedQuestion != null) updatePinnedQuestion(null)
    }

    private fun updatePinnedQuestion(questionId: String?) {
        val id = roomId ?: return
        val state = _uiState.value
        if (!screenActive || isLeaving() || _uiState.value.closingRoom || pinJob?.isActive == true || questionId?.isBlank() == true) return
        if (!state.canPinQuestions) {
            _uiState.update { it.copy(pinErrorRes = R.string.voice_room_question_host_only) }
            loadCurrentAccount()
            return
        }
        _uiState.update { it.copy(pinState = UiRequestState.Loading, pinErrorRes = null) }
        val revision = pinRevision
        pinJob = viewModelScope.launch {
            try {
                val question = withTimeout(20_000) {
                    if (questionId == null) {
                        voiceRoomUseCase.unpinQuestion(id)
                        null
                    } else voiceRoomUseCase.pinQuestion(id,
                        PinVoiceRoomQuestionParams(questionId))
                }
                ensureActive()
                if (isLeaving()) return@launch
                // A newer socket event must win over a delayed HTTP response.
                if (pinRevision == revision) applyPinnedQuestion(question)
                _uiState.update { it.copy(pinState = UiRequestState.Success) }
                requestRoomRefresh()
            } catch (error: TimeoutCancellationException) {
                ensureActive()
                pinFailed(AppException.ServiceTimeout)
            } catch (error: CancellationException) {
                _uiState.update { it.copy(pinState = UiRequestState.Idle) }
                throw error
            } catch (error: Exception) {
                ensureActive()
                pinFailed(error as? AppException ?: AppException.Unknow)
            }
        }
    }

    private fun pinFailed(error: AppException) {
        _uiState.update { it.copy(pinState = UiRequestState.Error(error),
            pinErrorRes = when (error) {
                AppException.Forbidden, AppException.PermissionDenied -> R.string.voice_room_question_host_only
                AppException.NotFound -> R.string.voice_room_question_missing
                else -> R.string.voice_room_question_pin_failed
            }) }
        // Also recovers when the server applied a mutation but its response was lost.
        requestRoomRefresh()
    }

    private fun applyPinnedQuestion(question: PinnedQuestion?) {
        pinRevision++
        _uiState.update { it.copy(room = it.room?.copy(pinnedQuestion = question)) }
    }

    fun selectTab(tab: VoiceRoomDetailTab) {
        if (tab == VoiceRoomDetailTab.QUESTIONS) loadCurrentAccount()
        _uiState.update { it.copy(selectedTab = tab,
            unreadChatCount = if (tab == VoiceRoomDetailTab.CHAT && !inPictureInPicture) 0 else it.unreadChatCount) }
    }

    fun updateMessageDraft(value: String) {
        val draft = value.take(VoiceRoomChatMessage.MAX_TEXT_LENGTH).let {
            if (it.lastOrNull()?.isHighSurrogate() == true) it.dropLast(1) else it
        }
        _uiState.update { it.copy(messageDraft = draft, chatErrorRes = null,
            chatSendState = if (it.chatSendState == UiRequestState.Loading) it.chatSendState else UiRequestState.Idle) }
    }

    fun sendMessage() {
        val state = _uiState.value
        val id = roomId ?: return
        if (!screenActive || isLeaving() || chatSendJob?.isActive == true || state.messageDraft.isBlank()) return
        if (state.realtimeState != UiRequestState.Success) {
            _uiState.update { it.copy(chatErrorRes = R.string.voice_room_chat_offline) }
            return
        }
        val draft = state.messageDraft
        val text = draft.trim()
        _uiState.update { it.copy(chatSendState = UiRequestState.Loading, chatErrorRes = null) }
        chatSendJob = viewModelScope.launch {
            try {
                val account = currentAccount ?: withTimeout(15_000) { accountUseCase.getProfile() }.also { currentAccount = it }
                ensureActive()
                if (account.id.isBlank()) throw AppException.InvalidServerResponse
                if (account.id in kickedMembers) {
                    exitFromServer(R.string.voice_room_removed)
                    return@launch
                }
                if (!screenActive || isLeaving() || _uiState.value.realtimeState != UiRequestState.Success) {
                    throw AppException.NetworkUnavailable
                }
                val message = VoiceRoomChatMessage(
                    id = UUID.randomUUID().toString(), senderId = account.id,
                    senderName = account.fullName.ifBlank { account.username }.ifBlank { "User" },
                    senderAvatar = account.avatarUrl.takeIf { it.isNotBlank() }, text = text,
                    timestamp = System.currentTimeMillis()
                )
                // Keep the local echo and draft clearing together with handing the message to the socket.
                // The backend broadcasts to other participants and does not acknowledge delivery.
                withContext(NonCancellable) {
                    withTimeout(5_000) {
                        voiceRoomUseCase.sendMessage(id, SendVoiceRoomMessageParams(
                            message.id, message.text, message.senderName, message.senderAvatar))
                    }
                    _uiState.update { it.copy(localParticipantId = it.localParticipantId?.takeIf { id -> id.isNotBlank() } ?: account.id,
                        messageDraft = if (it.messageDraft == draft) "" else it.messageDraft,
                        chatSendState = UiRequestState.Success, chatErrorRes = null) }
                    addChatMessage(message)
                }
            } catch (error: TimeoutCancellationException) {
                _uiState.update { it.copy(chatSendState = UiRequestState.Error(AppException.ServiceTimeout),
                    chatErrorRes = R.string.voice_room_chat_send_failed) }
            } catch (error: CancellationException) {
                _uiState.update { it.copy(chatSendState = UiRequestState.Idle) }
                throw error
            } catch (error: Exception) {
                _uiState.update { it.copy(chatSendState = UiRequestState.Error(error as? AppException ?: AppException.Unknow),
                    chatErrorRes = if (error == AppException.NetworkUnavailable) R.string.voice_room_chat_offline
                        else R.string.voice_room_chat_send_failed) }
            }
        }
    }

    private fun addChatMessage(message: VoiceRoomChatMessage) {
        _uiState.update { state ->
            if (state.chatMessages.any { it.key == message.key }) state
            else state.copy(chatMessages = (state.chatMessages + message).takeLast(MAX_CHAT_MESSAGES),
                unreadChatCount = if (message.senderId == state.localParticipantId ||
                    (screenActive && !inPictureInPicture && state.selectedTab == VoiceRoomDetailTab.CHAT)) state.unreadChatCount
                    else (state.unreadChatCount + 1).coerceAtMost(999))
        }
    }

    private fun startRealtime() {
        val id = roomId ?: return
        if (!screenActive || connection == null || isLeaving() || realtimeJob?.isActive == true) return
        realtimeJob = viewModelScope.launch {
            voiceRoomUseCase.observeRoom(id).collect { event ->
                when (event) {
                    VoiceRoomRealtimeEvent.Connecting -> _uiState.update { it.copy(realtimeState = if (it.realtimeState is UiRequestState.Error) it.realtimeState else UiRequestState.Loading) }
                    VoiceRoomRealtimeEvent.Connected -> {
                        _uiState.update { it.copy(realtimeState = UiRequestState.Success) }
                        requestRoomRefresh()
                    }
                    is VoiceRoomRealtimeEvent.Disconnected -> {
                        val wasSending = _uiState.value.chatSendState == UiRequestState.Loading
                        chatSendJob?.cancel()
                        _uiState.update { it.copy(realtimeState = UiRequestState.Error(event.error),
                            chatErrorRes = if (wasSending) R.string.voice_room_chat_send_failed else it.chatErrorRes) }
                    }
                    is VoiceRoomRealtimeEvent.RoomChanged -> if (event.roomId == id) {
                        appliedRoomVersion = ++roomRequestVersion
                        requestRoomRefresh()
                    }
                    is VoiceRoomRealtimeEvent.HostTransferred -> if (event.roomId == id) applyHostTransfer(event.host)
                    is VoiceRoomRealtimeEvent.RoomClosed -> if (event.roomId == id) exitFromServer(R.string.voice_room_closed)
                    is VoiceRoomRealtimeEvent.SpeakingPermissionChanged -> {
                        speakingPermissions[event.userId] = event.canPublish
                        if (event.userId == _uiState.value.localParticipantId) {
                            _uiState.update { it.copy(memberCanPublish = event.canPublish) }
                            enforceSpeakingPermission()
                        }
                    }
                    is VoiceRoomRealtimeEvent.QuestionPinned -> if (event.roomId == id) applyPinnedQuestion(event.question)
                    is VoiceRoomRealtimeEvent.QuestionUnpinned -> if (event.roomId == id) applyPinnedQuestion(null)
                    is VoiceRoomRealtimeEvent.ChatMessageReceived -> addChatMessage(event.message)
                    is VoiceRoomRealtimeEvent.MemberKicked -> {
                        kickedMembers += event.userId
                        if (event.userId == _uiState.value.localParticipantId) exitFromServer(R.string.voice_room_removed)
                        else requestRoomRefresh()
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun stopRealtime() {
        hostJob?.cancel()
        pinJob?.cancel()
        chatSendJob?.cancel()
        realtimeJob?.cancel()
        realtimeJob = null
        roomRefreshJob?.cancel()
        roomRefreshJob = null
        roomDirty = false
        _uiState.update { it.copy(realtimeState = UiRequestState.Idle,
            roomUpdateState = if (it.roomUpdateState == UiRequestState.Loading) UiRequestState.Idle else it.roomUpdateState) }
    }

    fun retryRoomSync() {
        if (!screenActive || isLeaving()) return
        if (_uiState.value.realtimeState is UiRequestState.Error) {
            realtimeJob?.cancel()
            realtimeJob = null
            startRealtime()
        }
        requestRoomRefresh()
    }

    private fun requestRoomRefresh() {
        if (!screenActive || connection == null || isLeaving()) return
        roomDirty = true
        if (roomRefreshJob?.isActive == true) return
        roomRefreshJob = viewModelScope.launch {
            delay(250)
            while (screenActive && roomDirty && !isLeaving()) {
                roomDirty = false
                _uiState.update { it.copy(roomUpdateState = UiRequestState.Loading) }
                try {
                    withTimeout(20_000) { fetchRoomDetails() }
                    ensureActive()
                    _uiState.update { it.copy(roomUpdateState = UiRequestState.Success) }
                } catch (error: TimeoutCancellationException) {
                    ensureActive()
                    _uiState.update { it.copy(roomUpdateState = UiRequestState.Error(AppException.ServiceTimeout)) }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    ensureActive()
                    if (error == AppException.NotFound || error == AppException.ResourceGone) {
                        exitFromServer(R.string.voice_room_closed)
                        return@launch
                    }
                    _uiState.update { it.copy(roomUpdateState = UiRequestState.Error(error as? AppException ?: AppException.Unknow)) }
                }
                if (roomDirty) delay(250)
            }
        }
    }

    private suspend fun fetchRoomDetails() {
        val id = roomId ?: return
        val version = ++roomRequestVersion
        val questionRevision = pinRevision
        val latest = voiceRoomUseCase.getRoom(id)
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        if (version < appliedRoomVersion || isLeaving()) return
        appliedRoomVersion = version
        val previous = _uiState.value.room
        if (previous?.host?.id != latest.host.id) hostRevision++
        if (previous == null || previous.speakingPolicy != latest.speakingPolicy || previous.host.id != latest.host.id) {
            speakingPermissions.clear()
        }
        _uiState.update { state ->
            val synced = if (questionRevision == pinRevision) latest
                else latest.copy(pinnedQuestion = state.room?.pinnedQuestion)
            state.copy(room = if (state.audio.status == VoiceRoomAudioStatus.CONNECTED)
                synced.copy(currentParticipants = state.audio.participants.size) else synced,
                memberCanPublish = state.localParticipantId?.let { speakingPermissions[it] },
                showRoomSettings = state.showRoomSettings && state.localParticipantId == synced.host.id,
                hostConfirmation = state.hostConfirmation.takeIf { state.localParticipantId == synced.host.id })
        }
        enforceSpeakingPermission()
    }

    private fun enforceSpeakingPermission() {
        val state = _uiState.value
        if (state.canUseMicrophone) {
            if (state.microphoneErrorRes == R.string.voice_room_microphone_restricted) {
                _uiState.update { it.copy(microphoneErrorRes = null) }
            }
        } else if (state.audio.microphoneEnabled || microphoneJob?.isActive == true) {
            microphoneJob?.cancel()
            audioClient.stopMicrophone()
            _uiState.update { it.copy(microphoneState = UiRequestState.Idle,
                microphoneErrorRes = R.string.voice_room_microphone_restricted) }
        }
    }

    private fun exitFromServer(messageRes: Int) {
        if (connection == null || isLeaving()) return
        _uiState.update { it.copy(leaveState = UiRequestState.Loading) }
        stopRealtime()
        connectJob?.cancel()
        microphoneJob?.cancel()
        audioClient.disconnect()
        connection = null
        resumeConnection = false
        navigationState.setExitMessage(messageRes)
        _uiState.update { it.copy(room = null, leaveState = UiRequestState.Success, exitMessageRes = messageRes,
            microphoneState = UiRequestState.Idle) }
    }

    private fun microphoneFailed(messageRes: Int) {
        _uiState.update { it.copy(microphoneState = UiRequestState.Error(AppException.ExternalService),
            microphoneErrorRes = messageRes) }
    }

    private fun isLeaving(): Boolean = _uiState.value.leaveState == UiRequestState.Loading ||
        _uiState.value.leaveState == UiRequestState.Success

    private companion object {
        const val MAX_CHAT_MESSAGES = 500
    }

    override fun onCleared() {
        stopRealtime()
        audioClient.disconnect()
        connection = null
        super.onCleared()
    }
}
