package com.example.speprove.presentation.screens.voiceRoomDetail

import android.app.PendingIntent
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.content.ContextCompat
import com.example.speprove.R
import com.example.speprove.data.audio.VoiceRoomAudioStatus
import com.example.speprove.presentation.MainActivity
import com.example.speprove.presentation.common.UiRequestState
import java.util.UUID

@Composable
internal fun VoiceRoomPictureInPictureControls(
    activity: MainActivity?,
    roomId: String,
    state: VoiceRoomDetailUiState,
    onSetMicrophone: (Boolean) -> Unit,
    onRequestExit: () -> Unit
) {
    if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
        !activity.supportsVoiceRoomPictureInPicture
    ) return

    val setMicrophone by rememberUpdatedState(onSetMicrophone)
    val requestExit by rememberUpdatedState(onRequestExit)
    val sessionAction = remember(activity, roomId) { "${activity.packageName}.pip.${UUID.randomUUID()}" }
    DisposableEffect(activity, sessionAction) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != sessionAction || !activity.isInPictureInPictureMode) return
                when (intent.getIntExtra("command", 0)) {
                    ENABLE_MIC -> setMicrophone(true)
                    DISABLE_MIC -> setMicrophone(false)
                    SHOW_EXIT_OPTIONS -> {
                        requestExit()
                        activity.startActivity(
                            Intent(activity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                        )
                    }
                }
            }
        }
        ContextCompat.registerReceiver(activity, receiver, IntentFilter(sessionAction), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            activity.updateVoiceRoomPictureInPictureActions(emptyList())
            activity.unregisterReceiver(receiver)
        }
    }

    val canLeave = state.room != null && state.leaveState == UiRequestState.Idle && !state.closingRoom
    val microphoneEnabled = state.audio.microphoneEnabled
    val canChangeMicrophone = canLeave && state.audio.status == VoiceRoomAudioStatus.CONNECTED &&
        state.microphoneState != UiRequestState.Loading &&
        (microphoneEnabled || (state.canUseMicrophone && state.microphonePermissionGranted))

    LaunchedEffect(activity, sessionAction, canLeave, canChangeMicrophone, microphoneEnabled) {
        val actions = if (canLeave) listOf(
            createAction(
                activity, sessionAction,
                command = if (microphoneEnabled) DISABLE_MIC else ENABLE_MIC,
                iconRes = if (microphoneEnabled) R.drawable.ic_voice_room_pip_mic else R.drawable.ic_voice_room_pip_mic_off,
                labelRes = if (microphoneEnabled) R.string.voice_room_mic_off else R.string.voice_room_mic_on,
                enabled = canChangeMicrophone
            ),
            createAction(activity, sessionAction, SHOW_EXIT_OPTIONS, R.drawable.ic_voice_room_pip_hang_up,
                R.string.voice_room_exit_title)
        ) else emptyList()
        activity.updateVoiceRoomPictureInPictureActions(actions)
    }
}

@RequiresApi(Build.VERSION_CODES.O)
private fun createAction(
    context: Context,
    action: String,
    command: Int,
    @DrawableRes iconRes: Int,
    @StringRes labelRes: Int,
    enabled: Boolean = true
): RemoteAction {
    val intent = Intent(action).setPackage(context.packageName).putExtra("command", command)
    val pendingIntent = PendingIntent.getBroadcast(context, command, intent, PendingIntent.FLAG_IMMUTABLE)
    val label = context.getString(labelRes)
    return RemoteAction(Icon.createWithResource(context, iconRes), label, label, pendingIntent).apply {
        isEnabled = enabled
    }
}

private const val ENABLE_MIC = 1
private const val DISABLE_MIC = 2
private const val SHOW_EXIT_OPTIONS = 3
