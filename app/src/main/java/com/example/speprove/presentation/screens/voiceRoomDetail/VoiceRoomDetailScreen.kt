package com.example.speprove.presentation.screens.voiceRoomDetail

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.data.audio.VoiceRoomAudioStatus
import com.example.speprove.domain.models.voiceRoom.VoiceRoomInvite
import com.example.speprove.presentation.MainActivity
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.utils.hasMicrophonePermission
import com.example.speprove.presentation.common.utils.isMicrophoneBlockedAfterDenial
import com.example.speprove.presentation.common.utils.openMicrophoneSettings
import com.example.speprove.presentation.common.utils.rememberMicrophonePermissionLauncher
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomInviteDialog
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomPictureInPictureContent
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomQuestionsPanel
import com.example.speprove.presentation.screens.voiceRoomDetail.components.RoomStudyQuestion
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomQuestionDialog
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomSettingsDialog
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomHostConfirmationDialog
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomLayout
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomExitDialog
import com.example.speprove.presentation.screens.voiceRoomDetail.components.VoiceRoomMemberDialog
import kotlinx.coroutines.delay

@Composable
fun VoiceRoomDetailScreen(
    roomId: String,
    onBack: () -> Unit,
    voiceRoomDetailVM: VoiceRoomDetailVM = hiltViewModel(),
    voiceRoomQuestionsVM: VoiceRoomQuestionsVM = hiltViewModel(),
    studyVM: VoiceRoomStudyVM = hiltViewModel()
) {
    val state by voiceRoomDetailVM.uiState.collectAsStateWithLifecycle()
    val questionsState by voiceRoomQuestionsVM.uiState.collectAsStateWithLifecycle()
    var showExitOptions by rememberSaveable(roomId) { mutableStateOf(false) }
    val requestExit = { showExitOptions = true }
    val onBackClick: () -> Unit = {
        when {
            state.room == null -> voiceRoomDetailVM.leaveRoom()
            state.selectedTab != VoiceRoomDetailTab.ROOM -> voiceRoomDetailVM.selectTab(VoiceRoomDetailTab.ROOM)
            state.leaveState == UiRequestState.Idle && !state.closingRoom -> requestExit()
        }
    }
    LaunchedEffect(state.selectedTab) {
        if (state.selectedTab == VoiceRoomDetailTab.QUESTIONS) voiceRoomQuestionsVM.load()
    }
    val context = LocalContext.current
    val currentActivity = LocalActivity.current
    val activity = currentActivity as? MainActivity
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
    val launchMicrophonePermission = rememberMicrophonePermissionLauncher { granted ->
        permissionPending = false
        permissionBlocked = !granted && currentActivity.isMicrophoneBlockedAfterDenial()
        voiceRoomDetailVM.setMicrophonePermission(granted)
        if (granted && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            voiceRoomDetailVM.toggleMicrophone()
        }
    }
    val openSettings = {
        openingSettings = true
        activity?.setVoiceRoomPictureInPictureEnabled(false)
        context.openMicrophoneSettings(newTask = true)
    }
    val onMicrophoneClick = {
        when {
            permissionPending -> Unit
            state.audio.microphoneEnabled -> voiceRoomDetailVM.toggleMicrophone()
            context.hasMicrophonePermission() -> {
                permissionBlocked = false
                voiceRoomDetailVM.setMicrophonePermission(true)
                voiceRoomDetailVM.toggleMicrophone()
            }
            permissionBlocked -> openSettings()
            else -> {
                permissionPending = true
                activity?.setVoiceRoomPictureInPictureEnabled(false)
                launchMicrophonePermission()
            }
        }
    }
    DisposableEffect(voiceRoomDetailVM, studyVM, lifecycleOwner, context, currentActivity) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    val granted = context.hasMicrophonePermission()
                    if (granted) permissionBlocked = false
                    voiceRoomDetailVM.setMicrophonePermission(granted)
                    voiceRoomDetailVM.onScreenStarted()
                }
                Lifecycle.Event.ON_RESUME -> openingSettings = false
                Lifecycle.Event.ON_STOP -> {
                    studyVM.stopAudio()
                    // A visible PiP window keeps the room started. Stop audio when it is no longer visible.
                    if (currentActivity?.isChangingConfigurations != true) voiceRoomDetailVM.onScreenStopped()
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
        val avatar = speaker?.let { state.room?.avatarOf(it.id) }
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
    val study by studyVM.state.collectAsStateWithLifecycle()
    var selectedQuestion by remember(roomId, state.selectedTab, state.canInteract) {
        mutableStateOf<RoomStudyQuestion?>(null)
    }
    val pinned = state.room?.pinnedQuestion
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(state.pinNoticeId) {
        val id = state.pinNoticeId ?: return@LaunchedEffect
        val duration = accessibility?.calculateRecommendedTimeoutMillis(
            originalTimeoutMillis = 3_000L, containsText = true, containsControls = false
        ) ?: 3_000L
        delay(duration)
        voiceRoomDetailVM.dismissPinNotice(id)
    }
    val openPinnedQuestion = {
        state.pinNoticeId?.let(voiceRoomDetailVM::dismissPinNotice)
        focusManager.clearFocus()
        keyboardController?.hide()
        if (pinned != null) selectedQuestion = RoomStudyQuestion(pinned)
    }
    LaunchedEffect(pinned?.questionId) {
        val selected = selectedQuestion
        if (selected?.pinned != null && selected.questionId != pinned?.questionId) selectedQuestion = null
    }
    DisposableEffect(studyVM, roomId, state.selectedTab, state.canInteract, selectedQuestion) {
        selectedQuestion?.let { studyVM.showVocabulary(it.questionId) }
        onDispose { studyVM.clearStudy() }
    }
    val inviteLink = state.room?.let(VoiceRoomInvite::linkTo)
    var showInvite by rememberSaveable { mutableStateOf(false) }
    var selectedMember by rememberSaveable(roomId) { mutableStateOf<String?>(null) }
    VoiceRoomLayout(
        state = state,
        onBack = onBackClick,
        onSelectTab = { tab ->
            focusManager.clearFocus()
            keyboardController?.hide()
            voiceRoomDetailVM.selectTab(tab)
        },
        onInvite = if (inviteLink != null) ({ showInvite = true }) else null,
        onRoomSettings = voiceRoomDetailVM::showRoomSettings,
        onOpenSettings = if (permissionBlocked) openSettings else null,
        onOpenPinnedQuestion = openPinnedQuestion,
        onDraftChange = voiceRoomDetailVM::updateMessageDraft,
        onSend = voiceRoomDetailVM::sendMessage,
        onRetryRoomSync = voiceRoomDetailVM::retryRoomSync,
        onRetry = { voiceRoomDetailVM.connect() },
        onHostAction = voiceRoomDetailVM::requestHostAction,
        onMicrophoneClick = onMicrophoneClick,
        onAudioClick = voiceRoomDetailVM::toggleRoomAudio,
        permissionPending = permissionPending,
        onLeave = requestExit,
        onMemberClick = { selectedMember = it }
    ) {
        VoiceRoomQuestionsPanel(
            state = questionsState, roomState = state,
            onSearch = {
                studyVM.stopAudio()
                voiceRoomQuestionsVM.search(it)
            },
            onSelectPart = voiceRoomQuestionsVM::selectPart,
            onSelectTopic = voiceRoomQuestionsVM::selectTopic,
            onSelectCategory = voiceRoomQuestionsVM::selectCategory,
            onBack = {
                studyVM.stopAudio()
                voiceRoomQuestionsVM.back()
            },
            onRetry = voiceRoomQuestionsVM::refresh,
            onLoadMore = voiceRoomQuestionsVM::loadMore,
            study = study,
            onAudio = studyVM::toggleAudio,
            onOpenQuestion = { selectedQuestion = RoomStudyQuestion(it) },
            onOpenPinnedQuestion = openPinnedQuestion,
            onRetryRoomSync = voiceRoomDetailVM::retryRoomSync,
        )
    }
    selectedQuestion?.let { question ->
        VoiceRoomQuestionDialog(
            question = question,
            questions = questionsState.questions,
            onSelectQuestion = { selectedQuestion = RoomStudyQuestion(it) },
            onLoadMore = voiceRoomQuestionsVM::loadMore,
            room = state,
            study = study,
            onAudio = studyVM::toggleAudio,
            onVocabulary = studyVM::showVocabulary,
            onLoadFollowUps = voiceRoomQuestionsVM::loadFollowUps,
            onLoadPinnedQuestions = voiceRoomQuestionsVM::loadPinnedQuestions,
            onPin = voiceRoomDetailVM::pinQuestion,
            onUnpin = voiceRoomDetailVM::unpinQuestion,
            onDismiss = { selectedQuestion = null }
        )
    }
    val member = state.audio.participants.firstOrNull { it.id == selectedMember }
    val room = state.room
    if (room != null && member != null && state.canInteract) {
        VoiceRoomMemberDialog(room, member, onDismiss = { selectedMember = null })
    }
    if (showInvite && inviteLink != null) {
        VoiceRoomInviteDialog(state, inviteLink, voiceRoomDetailVM::renewInvite) { showInvite = false }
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
            onCloseRoom = voiceRoomDetailVM::closeRoom,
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
