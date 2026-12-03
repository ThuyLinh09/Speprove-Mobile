package com.example.speprove.presentation.screens.voiceRoom

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.screens.voiceRoom.components.VoiceRoomBody

@Composable
fun VoiceRoomScreen(voiceRoomVM: VoiceRoomVM = hiltViewModel()) {
    val state by voiceRoomVM.uiState.collectAsStateWithLifecycle()
    VoiceRoomBody(
        state = state,
        onSearch = voiceRoomVM::search,
        onTopicTypeChange = voiceRoomVM::setTopicType,
        onLevelChange = voiceRoomVM::setLevel,
        onClearFilters = voiceRoomVM::clearFilters,
        onRefresh = voiceRoomVM::refresh,
        onLoadMore = voiceRoomVM::loadMore
    )
}
