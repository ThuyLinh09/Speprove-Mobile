package com.example.speprove.presentation.screens.voiceRoomDetail

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.VoiceRoomConnection
import com.example.speprove.domain.useCases.VoiceRoomUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.navigation.VoiceRoomNavigationState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@HiltViewModel
class VoiceRoomDetailVM @Inject constructor(
    private val voiceRoomUseCase: VoiceRoomUseCase,
    private val navigationState: VoiceRoomNavigationState
) : ViewModel() {
    private var roomId: String? = null
    private var connection: VoiceRoomConnection? = null
    private val _uiState = MutableStateFlow(VoiceRoomDetailUiState())
    val uiState = _uiState.asStateFlow()

    fun load(roomId: String) {
        if (this.roomId == roomId) return
        this.roomId = roomId
        connection = navigationState.takeConnection(roomId)
        _uiState.value = VoiceRoomDetailUiState(room = connection?.room)
    }

    fun leaveRoom() {
        if (_uiState.value.leaveState == UiRequestState.Loading ||
            _uiState.value.leaveState == UiRequestState.Success
        ) return
        val id = roomId ?: return
        if (connection == null) {
            _uiState.update { it.copy(leaveState = UiRequestState.Success) }
            return
        }
        _uiState.update { it.copy(leaveState = UiRequestState.Loading) }
        viewModelScope.launch {
            val synced = try {
                withTimeoutOrNull(8_000) { voiceRoomUseCase.leaveRoom(id); true } ?: false
            } catch (error: CancellationException) {
                _uiState.update { it.copy(leaveState = UiRequestState.Idle) }
                throw error
            } catch (error: Exception) {
                ensureActive()
                val roomUnavailable = error == AppException.NotFound ||
                    error == AppException.ResourceGone || error == AppException.BadRequest
                if (!roomUnavailable) Log.w("VoiceRoomDetailVM", "Could not notify the server when leaving a room", error)
                roomUnavailable
            }
            ensureActive()
            connection = null
            navigationState.setExitMessage(if (synced) null else R.string.voice_room_leave_sync_error)
            _uiState.update { it.copy(room = null, leaveState = UiRequestState.Success) }
        }
    }
}
