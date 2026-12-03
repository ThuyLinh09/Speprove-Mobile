package com.example.speprove.presentation.screens.voiceRoomDetail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomDetailBody

@Composable
fun VoiceRoomDetailScreen(
    roomId: String,
    onBack: () -> Unit,
    voiceRoomDetailVM: VoiceRoomDetailVM = hiltViewModel()
) {
    val state by voiceRoomDetailVM.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(roomId) {
        voiceRoomDetailVM.load(roomId)
    }
    LaunchedEffect(state.leaveState) {
        if (state.leaveState == UiRequestState.Success) onBack()
    }
    val onLeave = voiceRoomDetailVM::leaveRoom
    BackHandler(onBack = onLeave)
    Scaffold(
        topBar = {
            ToolBarComponent(
                showBackButton = true,
                title = stringResource(R.string.voice_room_title),
                onBackPress = onLeave
            )
        }
    ) { padding ->
        VoiceRoomDetailBody(
            room = state.room,
            leaving = state.leaveState == UiRequestState.Loading,
            onLeave = onLeave,
            modifier = Modifier.padding(padding)
        )
    }
}
