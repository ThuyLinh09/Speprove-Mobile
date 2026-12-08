package com.example.speprove.presentation.screens.voiceRoomDetail

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomChatComposer
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomChatPanel
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomAudioControls
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomPinnedQuestion
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomQuestionsPanel
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomSettingsDialog
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomHostConfirmationDialog
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomDetailBody

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceRoomDetailScreen(
    roomId: String,
    onBack: () -> Unit,
    voiceRoomDetailVM: VoiceRoomDetailVM = hiltViewModel(),
    voiceRoomQuestionsVM: VoiceRoomQuestionsVM = hiltViewModel()
) {
    val state by voiceRoomDetailVM.uiState.collectAsStateWithLifecycle()
    val questionsState by voiceRoomQuestionsVM.uiState.collectAsStateWithLifecycle()
    val onBackClick: () -> Unit = {
        if (state.selectedTab != VoiceRoomDetailTab.QUESTIONS || !voiceRoomQuestionsVM.back())
            voiceRoomDetailVM.leaveRoom()
    }
    LaunchedEffect(state.selectedTab) {
        if (state.selectedTab == VoiceRoomDetailTab.QUESTIONS) voiceRoomQuestionsVM.load()
    }
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionBlocked by rememberSaveable { mutableStateOf(false) }
    var permissionPending by rememberSaveable { mutableStateOf(false) }
    val microphoneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionPending = false
        permissionBlocked = !granted && context.findActivity()?.let {
            !ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.RECORD_AUDIO)
        } == true
        voiceRoomDetailVM.setMicrophonePermission(granted)
        if (granted && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            voiceRoomDetailVM.toggleMicrophone()
        }
    }
    val openSettings = {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    val onMicrophoneClick = {
        when {
            permissionPending -> Unit
            state.audio.microphoneEnabled -> voiceRoomDetailVM.toggleMicrophone()
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> {
                permissionBlocked = false
                voiceRoomDetailVM.setMicrophonePermission(true)
                voiceRoomDetailVM.toggleMicrophone()
            }
            permissionBlocked -> openSettings()
            else -> {
                permissionPending = true
                microphoneLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
    DisposableEffect(voiceRoomDetailVM, lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (granted) permissionBlocked = false
                    voiceRoomDetailVM.setMicrophonePermission(granted)
                    voiceRoomDetailVM.onScreenStarted()
                }
                Lifecycle.Event.ON_STOP -> {
                    if (context.findActivity()?.isChangingConfigurations != true) voiceRoomDetailVM.onScreenStopped()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(roomId) { voiceRoomDetailVM.load(roomId) }
    LaunchedEffect(state.leaveState) {
        if (state.leaveState == UiRequestState.Success) onBack()
    }
    BackHandler(onBack = onBackClick)
    Scaffold(
        topBar = {
            ToolBarComponent(showBackButton = true, title = stringResource(R.string.voice_room_title),
                onBackPress = onBackClick)
        },
        bottomBar = {
            if (state.room != null) {
                val chatting = state.selectedTab == VoiceRoomDetailTab.CHAT
                Column(Modifier.fillMaxWidth().then(if (chatting) Modifier.imePadding() else Modifier)) {
                    VoiceRoomAudioControls(
                        state = state,
                        permissionPending = permissionPending,
                        onMicrophoneClick = onMicrophoneClick,
                        onAudioClick = voiceRoomDetailVM::toggleRoomAudio,
                        onLeave = voiceRoomDetailVM::leaveRoom,
                        compact = state.selectedTab != VoiceRoomDetailTab.ROOM
                    )
                    if (chatting) {
                        VoiceRoomChatComposer(state = state, onDraftChange = voiceRoomDetailVM::updateMessageDraft,
                            onSend = voiceRoomDetailVM::sendMessage)
                    }
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            if (state.room != null) {
                SecondaryTabRow(selectedTabIndex = state.selectedTab.ordinal) {
                    Tab(selected = state.selectedTab == VoiceRoomDetailTab.ROOM,
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            voiceRoomDetailVM.selectTab(VoiceRoomDetailTab.ROOM)
                        },
                        text = { Text(stringResource(R.string.voice_room_room_tab)) })
                    Tab(selected = state.selectedTab == VoiceRoomDetailTab.CHAT,
                        onClick = { voiceRoomDetailVM.selectTab(VoiceRoomDetailTab.CHAT) },
                        text = {
                            BadgedBox(badge = {
                                if (state.unreadChatCount > 0) Badge {
                                    Text(if (state.unreadChatCount > 99) "99+" else state.unreadChatCount.toString())
                                }
                            }) { Text(stringResource(R.string.voice_room_chat_tab)) }
                        })
                    Tab(selected = state.selectedTab == VoiceRoomDetailTab.QUESTIONS,
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            voiceRoomDetailVM.selectTab(VoiceRoomDetailTab.QUESTIONS)
                        }, text = { Text(stringResource(R.string.voice_room_questions_tab)) })
                }
                VoiceRoomPinnedQuestion(state, voiceRoomDetailVM::unpinQuestion)
            }
            if (state.selectedTab == VoiceRoomDetailTab.QUESTIONS && state.room != null) {
                VoiceRoomQuestionsPanel(
                    state = questionsState, roomState = state,
                    onSearch = voiceRoomQuestionsVM::search,
                    onSelectForecast = voiceRoomQuestionsVM::selectForecast,
                    onSelectPart = voiceRoomQuestionsVM::selectPart,
                    onSelectTopic = voiceRoomQuestionsVM::selectTopic,
                    onSelectCategory = voiceRoomQuestionsVM::selectCategory,
                    onBack = { voiceRoomQuestionsVM.back() },
                    onRetry = voiceRoomQuestionsVM::refresh,
                    onLoadMore = voiceRoomQuestionsVM::loadMore,
                    onPin = voiceRoomDetailVM::pinQuestion,
                    onUnpin = voiceRoomDetailVM::unpinQuestion,
                    onRetryRoomSync = voiceRoomDetailVM::retryRoomSync,
                    modifier = Modifier.weight(1f)
                )
            } else if (state.selectedTab == VoiceRoomDetailTab.CHAT && state.room != null) {
                VoiceRoomChatPanel(state = state, onRetry = voiceRoomDetailVM::retryRoomSync,
                    onOpenMicrophoneSettings = if (permissionBlocked) openSettings else null,
                    modifier = Modifier.weight(1f))
            } else {
                VoiceRoomDetailBody(
                    state = state,
                    onRetry = voiceRoomDetailVM::connect,
                    onRetryRoomSync = voiceRoomDetailVM::retryRoomSync,
                    onLeave = voiceRoomDetailVM::leaveRoom,
                    onOpenSettings = if (permissionBlocked) openSettings else null,
                    onRoomSettings = voiceRoomDetailVM::showRoomSettings,
                    onHostAction = voiceRoomDetailVM::requestHostAction,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    if (state.isHost && state.showRoomSettings) VoiceRoomSettingsDialog(state,
        voiceRoomDetailVM::dismissRoomSettings, voiceRoomDetailVM::saveRoomSettings)
    if (state.isHost && state.hostConfirmation != null) VoiceRoomHostConfirmationDialog(state,
        voiceRoomDetailVM::confirmHostAction, voiceRoomDetailVM::dismissHostConfirmation)
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}
