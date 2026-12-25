package com.example.speprove.data.audio

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped
import io.livekit.android.ConnectOptions
import io.livekit.android.LiveKit
import io.livekit.android.events.DisconnectReason
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.room.Room
import io.livekit.android.room.track.Track
import livekit.org.webrtc.audio.JavaAudioDeviceModule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@ViewModelScoped
class VoiceRoomAudioClient @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val inputs: MicrophoneInputs
) {
    private var room: Room? = null
    private var eventScope: CoroutineScope? = null
    private val _state = MutableStateFlow(VoiceRoomAudioState())
    val state = _state.asStateFlow()

    suspend fun connect(serverUrl: String, token: String, roomAudioMuted: Boolean = false) {
        disconnect()
        _state.value = VoiceRoomAudioState(status = VoiceRoomAudioStatus.CONNECTING, roomAudioMuted = roomAudioMuted)
        var activeRoom: Room? = null
        try {
            val createdRoom = LiveKit.create(appContext = context)
            activeRoom = createdRoom
            room = createdRoom
            createdRoom.setSpeakerMute(roomAudioMuted)
            eventScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { scope ->
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    createdRoom.events.collect { event ->
                        if (room !== createdRoom) return@collect
                        when (event) {
                            is RoomEvent.Connected, is RoomEvent.Reconnected ->
                                _state.update { it.copy(status = VoiceRoomAudioStatus.CONNECTED, disconnectReason = null) }
                            is RoomEvent.Reconnecting ->
                                _state.update { it.copy(status = VoiceRoomAudioStatus.RECONNECTING) }
                            is RoomEvent.Disconnected -> {
                                val reason = when (event.reason) {
                                    DisconnectReason.ROOM_DELETED, DisconnectReason.ROOM_CLOSED -> VoiceRoomDisconnectReason.ROOM_CLOSED
                                    DisconnectReason.PARTICIPANT_REMOVED -> VoiceRoomDisconnectReason.REMOVED
                                    DisconnectReason.DUPLICATE_IDENTITY -> VoiceRoomDisconnectReason.DUPLICATE_IDENTITY
                                    DisconnectReason.JOIN_FAILURE -> VoiceRoomDisconnectReason.CONNECTION_FAILED
                                    else -> VoiceRoomDisconnectReason.CONNECTION_LOST
                                }
                                _state.update { it.copy(status = VoiceRoomAudioStatus.DISCONNECTED,
                                    microphoneEnabled = false, canPublish = false, participants = emptyList(), disconnectReason = reason) }
                                releaseRoom(createdRoom)
                                return@collect
                            }
                            is RoomEvent.TrackSubscriptionFailed -> _state.update { it.copy(playbackFailed = true) }
                            is RoomEvent.TrackSubscribed -> _state.update { it.copy(playbackFailed = false) }
                            else -> Unit
                        }
                        updateSnapshot(createdRoom)
                    }
                }
            }
            createdRoom.connect(serverUrl, token, ConnectOptions(autoSubscribe = true, audio = false, video = false))
            currentCoroutineContext().ensureActive()
            if (room === createdRoom) {
                _state.update { it.copy(status = VoiceRoomAudioStatus.CONNECTED, disconnectReason = null) }
                updateSnapshot(createdRoom)
            }
        } catch (error: CancellationException) {
            if (activeRoom != null && room === activeRoom) releaseRoom(activeRoom)
            throw error
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            // Avoid logging exceptions that may contain the connection URL or token.
            Log.w("VoiceRoomAudioClient", "Audio connection failed: ${error.javaClass.simpleName}")
            if (activeRoom == null || room === activeRoom) {
                activeRoom?.let(::releaseRoom)
                _state.update { it.copy(status = VoiceRoomAudioStatus.DISCONNECTED, microphoneEnabled = false,
                    canPublish = false, participants = emptyList(), disconnectReason = VoiceRoomDisconnectReason.CONNECTION_FAILED) }
            }
            throw error
        }
    }

    suspend fun setMicrophoneEnabled(enabled: Boolean): Boolean {
        val activeRoom = room ?: return false
        if (_state.value.status != VoiceRoomAudioStatus.CONNECTED) return false
        if (enabled && activeRoom.localParticipant.permissions?.canPublish != true) return false
        if (enabled) {
            inputs.resolve()?.let { input ->
                (activeRoom.lkObjects.audioDeviceModule as? JavaAudioDeviceModule)?.setPreferredInputDevice(input)
            }
        }
        val success = activeRoom.localParticipant.setMicrophoneEnabled(enabled)
        currentCoroutineContext().ensureActive()
        if (room !== activeRoom) return false
        if (!enabled) stopMicrophone()
        updateSnapshot(activeRoom)
        return success && _state.value.microphoneEnabled == enabled
    }

    // Unpublish and stop capture as well as mute, so the microphone is released in the background.
    fun stopMicrophone() {
        val activeRoom = room ?: return
        activeRoom.localParticipant.getTrackPublication(Track.Source.MICROPHONE)?.track?.let { track ->
            activeRoom.localParticipant.unpublishTrack(track, stopOnUnpublish = true)
        }
        updateSnapshot(activeRoom)
    }

    fun setRoomAudioMuted(muted: Boolean) {
        val activeRoom = room ?: return
        activeRoom.setSpeakerMute(muted)
        _state.update { it.copy(roomAudioMuted = muted) }
    }

    fun disconnect(reason: VoiceRoomDisconnectReason? = null) {
        room?.let(::releaseRoom)
        _state.value = VoiceRoomAudioState(
            status = if (reason == null) VoiceRoomAudioStatus.IDLE else VoiceRoomAudioStatus.DISCONNECTED,
            disconnectReason = reason
        )
    }

    private fun releaseRoom(activeRoom: Room) {
        if (room !== activeRoom) return
        room = null
        eventScope?.cancel()
        eventScope = null
        try {
            activeRoom.release()
        } catch (error: Exception) {
            Log.w("VoiceRoomAudioClient", "Audio cleanup failed: ${error.javaClass.simpleName}")
        }
    }

    private fun updateSnapshot(activeRoom: Room) {
        if (room !== activeRoom) return
        val local = activeRoom.localParticipant
        val localMicrophoneEnabled = local.getTrackPublication(Track.Source.MICROPHONE)?.let {
            it.track != null && !it.muted
        } == true
        val participants = (listOf(local) + activeRoom.remoteParticipants.values).map { participant ->
            VoiceRoomAudioParticipant(
                id = participant.identity?.value ?: participant.sid.value,
                name = participant.name.orEmpty(),
                isLocal = participant === local,
                microphoneEnabled = if (participant === local) localMicrophoneEnabled else participant.isMicrophoneEnabled,
                isSpeaking = participant.isSpeaking,
                canPublish = participant.permissions?.canPublish
            )
        }
        _state.update { it.copy(participants = participants,
            microphoneEnabled = localMicrophoneEnabled, canPublish = local.permissions?.canPublish == true) }
    }
}
