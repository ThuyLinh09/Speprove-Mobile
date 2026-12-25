package com.example.speprove.presentation.screens.voiceRoomDetail

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.account.Introduction
import com.example.speprove.domain.useCases.VoiceRoomUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VoiceRoomMemberUiState(
    val memberId: String = "",
    val requestState: UiRequestState = UiRequestState.Loading,
    val introduction: Introduction = Introduction()
)

@HiltViewModel
class VoiceRoomMemberVM @Inject constructor(private val rooms: VoiceRoomUseCase) : ViewModel() {
    private val _uiState = MutableStateFlow(VoiceRoomMemberUiState())
    val uiState = _uiState.asStateFlow()
    private var request: Job? = null

    fun load(roomId: String, memberId: String) {
        request?.cancel()
        _uiState.value = VoiceRoomMemberUiState(memberId)
        request = viewModelScope.launch {
            _uiState.value = try {
                val introduction = rooms.getIntroduction(roomId, memberId)
                VoiceRoomMemberUiState(memberId, UiRequestState.Success, introduction)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                if (error !is AppException) Log.w("VoiceRoomMemberVM", "Could not load the introduction", error)
                VoiceRoomMemberUiState(memberId, UiRequestState.Error(error as? AppException ?: AppException.Unknow))
            }
        }
    }
}
