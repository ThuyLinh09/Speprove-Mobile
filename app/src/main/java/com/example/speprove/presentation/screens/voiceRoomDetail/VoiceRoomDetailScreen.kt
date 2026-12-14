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
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.data.audio.VoiceRoomAudioStatus
import com.example.speprove.presentation.MainActivity
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomChatComposer
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomChatPanel
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomAudioControls
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomPinnedQuestion
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomPictureInPictureContent
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomQuestionsPanel
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomSettingsDialog
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomHostConfirmationDialog
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomDetailBody
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomExitDialog
import kotlinx.coroutines.delay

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
    var showExitOptions by rememberSaveable(roomId) { mutableStateOf(false) }
    val requestExit = { showExitOptions = true }
    val onBackClick: () -> Unit = {
        if (state.selectedTab != VoiceRoomDetailTab.QUESTIONS || !voiceRoomQuestionsVM.back()) {
            if (state.room == null) voiceRoomDetailVM.leaveRoom()
            else if (state.leaveState == UiRequestState.Idle && !state.closingRoom) requestExit()
        }
    }
    LaunchedEffect(state.selectedTab) {
        if (state.selectedTab == VoiceRoomDetailTab.QUESTIONS) voiceRoomQuestionsVM.load()
    }
    val context = LocalContext.current
    val activity = context.findActivity() as? MainActivity
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionBlocked by rememberSaveable { mutableStateOf(false) }
    var permissionPending by rememberSaveable { mutableStateOf(false) }
    var openingSettings by rememberSaveable { mutableStateOf(false) }
    val inPictureInPicture = activity?.voiceRoomInPictureInPicture == true
    DisposableEffect(activity, voiceRoomDetailVM) {
        val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
            voiceRoomDetailVM.onPictureInPictureChanged(info.isInPictureInPictureMode)
        }
        voiceRoomDetailVM.onPictureInPictureChanged(activity?.voiceRoomInPictureInPicture == true)
        activity?.addOnPictureInPictureModeChangedListener(listener)
        onDispose { activity?.removeOnPictureInPictureModeChangedListener(listener) }
    }
    val canEnterPictureInPicture = state.room != null && state.leaveState == UiRequestState.Idle &&
        !state.closingRoom && !permissionPending && !openingSettings &&
        (state.audio.status == VoiceRoomAudioStatus.CONNECTED || state.audio.status == VoiceRoomAudioStatus.RECONNECTING)
    DisposableEffect(activity, canEnterPictureInPicture) {
        activity?.setVoiceRoomPictureInPictureEnabled(canEnterPictureInPicture)
        onDispose { activity?.setVoiceRoomPictureInPictureEnabled(false) }
    }
    VoiceRoomPictureInPictureControls(
        activity = activity,
        roomId = roomId,
        state = state,
        onSetMicrophone = voiceRoomDetailVM::setMicrophoneEnabled,
        onRequestExit = requestExit
    )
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
        openingSettings = true
        activity?.setVoiceRoomPictureInPictureEnabled(false)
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
                activity?.setVoiceRoomPictureInPictureEnabled(false)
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
                Lifecycle.Event.ON_RESUME -> openingSettings = false
                Lifecycle.Event.ON_STOP -> {
                    // A visible PiP window keeps the room started. Stop audio when it is no longer visible.
                    if (context.findActivity()?.isChangingConfigurations != true) voiceRoomDetailVM.onScreenStopped()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(roomId) { voiceRoomDetailVM.load(roomId) }
    LaunchedEffect(state.leaveState, state.exitMessageRes, inPictureInPicture) {
        if (state.leaveState == UiRequestState.Success) {
            if (inPictureInPicture) {
                if (state.exitMessageRes != null) delay(PIP_EXIT_MESSAGE_DURATION_MS)
                if (activity.isInPictureInPictureMode) activity.finish() else onBack()
            } else {
                onBack()
            }
        }
    }
    if (inPictureInPicture) {
        val connected = state.audio.status == VoiceRoomAudioStatus.CONNECTED && state.leaveState == UiRequestState.Idle
        val microphoneActive = connected && state.audio.microphoneEnabled
        val speaker = if (connected) state.audio.participants.let { participants ->
            participants.firstOrNull { it.isSpeaking } ?: participants.firstOrNull { !it.isLocal }
                ?: participants.firstOrNull()
        } else null
        val avatar = speaker?.let { participant ->
            state.room?.members?.firstOrNull { it.id == participant.id }?.avatar
                ?: state.room?.host?.takeIf { it.id == participant.id }?.avatar
        }
        val issueRes = when {
            state.leaveState == UiRequestState.Success -> when (state.exitMessageRes) {
                R.string.voice_room_closed, R.string.voice_room_closed_by_you -> R.string.voice_room_pip_room_ended
                R.string.voice_room_duplicate_connection -> R.string.voice_room_pip_duplicate_connection
                R.string.voice_room_leave_sync_error -> R.string.voice_room_pip_leave_sync_error
                else -> state.exitMessageRes
            }
            state.leaveState == UiRequestState.Loading || state.closingRoom -> null
            state.audio.status == VoiceRoomAudioStatus.DISCONNECTED -> R.string.voice_room_disconnected
            connected -> when (state.microphoneErrorRes) {
                R.string.voice_room_microphone_permission -> R.string.voice_room_pip_microphone_permission
                    .takeIf { state.microphoneState is UiRequestState.Error }
                R.string.voice_room_microphone_failed -> R.string.voice_room_pip_microphone_failed
                else -> state.microphoneErrorRes
            }
            else -> null
        }
        val statusRes = issueRes ?: when {
            state.leaveState == UiRequestState.Loading -> R.string.voice_room_leaving
            state.leaveState == UiRequestState.Success -> R.string.voice_room_disconnected
            state.closingRoom -> R.string.voice_room_host_updating
            state.audio.status == VoiceRoomAudioStatus.RECONNECTING -> R.string.voice_room_pip_reconnecting
            !connected -> R.string.voice_room_disconnected
            speaker?.isSpeaking == true -> R.string.voice_room_speaking
            else -> R.string.voice_room_pip_in_call
        }
        VoiceRoomPictureInPictureContent(
            roomTitle = state.room?.title ?: stringResource(R.string.voice_room_title),
            participantName = speaker?.name,
            participantAvatar = avatar,
            participantSpeaking = speaker?.isSpeaking == true,
            status = stringResource(statusRes),
            microphoneActive = microphoneActive,
            showIssue = issueRes != null
        )
        return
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
                        onLeave = requestExit,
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
    if (showExitOptions && state.room != null) {
        VoiceRoomExitDialog(
            state = state,
            onLeave = {
                showExitOptions = false
                voiceRoomDetailVM.dismissHostConfirmation()
                voiceRoomDetailVM.leaveRoom()
            },
            onCloseRoom = {
                voiceRoomDetailVM.requestHostAction(VoiceRoomHostAction.CLOSE)
                voiceRoomDetailVM.confirmHostAction()
            },
            onDismiss = {
                showExitOptions = false
                voiceRoomDetailVM.dismissHostConfirmation()
            }
        )
    } else if (state.isHost && state.hostConfirmation != null) {
        VoiceRoomHostConfirmationDialog(state,
            voiceRoomDetailVM::confirmHostAction, voiceRoomDetailVM::dismissHostConfirmation)
    }
}

private const val PIP_EXIT_MESSAGE_DURATION_MS = 4_000L

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}
