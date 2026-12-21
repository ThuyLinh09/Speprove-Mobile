package com.example.speprove.presentation.screens.voiceRoom

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.navigation.MainTabBottomPadding
import com.example.speprove.presentation.screens.voiceRoom.components.CreateVoiceRoomDialog
import com.example.speprove.presentation.screens.voiceRoom.components.ExistingVoiceRoomDialog
import com.example.speprove.presentation.screens.voiceRoom.components.JoinVoiceRoomDialog
import com.example.speprove.presentation.screens.voiceRoom.components.VoiceRoomBody

@Composable
fun VoiceRoomScreen(
    voiceRoomVM: VoiceRoomVM = hiltViewModel(),
    onGuestLogin: (() -> Unit)? = null,
    onNavigateToRoom: (String) -> Unit
) {
    val state by voiceRoomVM.uiState.collectAsStateWithLifecycle()
    if (onGuestLogin == null) {
        LifecycleStartEffect(voiceRoomVM) {
            voiceRoomVM.onResume()
            onStopOrDispose { voiceRoomVM.onScreenStopped() }
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val message = state.messageRes?.let { stringResource(it) }
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            voiceRoomVM.clearMessage()
        }
    }
    LaunchedEffect(state.joinedRoomId) {
        state.joinedRoomId?.let { roomId ->
            onNavigateToRoom(roomId)
            voiceRoomVM.onRoomNavigationHandled(roomId)
        }
    }
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.padding(bottom = MainTabBottomPadding)) }
    ) { innerPadding ->
        VoiceRoomBody(
            state = state,
            modifier = Modifier.padding(innerPadding),
            onSearch = voiceRoomVM::search,
            onTopicTypeChange = voiceRoomVM::setTopicType,
            onLevelChange = voiceRoomVM::setLevel,
            onClearFilters = voiceRoomVM::clearFilters,
            onRefresh = voiceRoomVM::refresh,
            onLoadMore = voiceRoomVM::loadMore,
            onCreateRoom = onGuestLogin ?: voiceRoomVM::openCreateDialog,
            onJoinRoom = { room ->
                if (onGuestLogin != null) onGuestLogin() else voiceRoomVM.selectRoom(room)
            }
        )
    }
    if (state.showCreateDialog) {
        CreateVoiceRoomDialog(
            createdRoom = state.createdRoom,
            creationUncertain = state.creationUncertain,
            checkingCreatedRoom = state.checkingCreatedRoom,
            creationCheckMessageRes = state.creationCheckMessageRes,
            createState = state.createState,
            joinState = state.joinState,
            joinErrorRes = state.joinErrorRes,
            onDismiss = voiceRoomVM::dismissCreateDialog,
            onConfirm = voiceRoomVM::createAndJoin,
            onCheckCreatedRoom = voiceRoomVM::checkCreatedRoom,
            onRetryCreation = voiceRoomVM::retryRoomCreation
        )
    } else if (state.showExistingRoomDialog) {
        ExistingVoiceRoomDialog(
            joining = state.joinState == UiRequestState.Loading,
            errorRes = state.joinErrorRes,
            onDismiss = voiceRoomVM::dismissExistingRoomDialog,
            onJoin = voiceRoomVM::joinExistingRoom
        )
    }
    state.pinRoom?.let { room ->
        JoinVoiceRoomDialog(
            roomId = room.id,
            roomTitle = room.title,
            requestState = state.joinState,
            errorRes = state.joinErrorRes,
            onDismiss = voiceRoomVM::dismissPinDialog,
            onConfirm = voiceRoomVM::submitPin
        )
    }
}
