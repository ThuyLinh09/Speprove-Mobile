package com.example.speprove.presentation.screens.account.components

import android.content.res.Configuration
import android.media.AudioDeviceInfo
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.data.audio.MicrophoneInput
import com.example.speprove.presentation.common.components.audio.MicrophoneCheck
import com.example.speprove.presentation.common.utils.hasMicrophonePermission
import com.example.speprove.presentation.common.utils.isMicrophoneBlockedAfterDenial
import com.example.speprove.presentation.common.utils.openMicrophoneSettings
import com.example.speprove.presentation.common.utils.rememberMicrophonePermissionLauncher
import com.example.speprove.presentation.screens.account.MicrophoneSettingsState
import com.example.speprove.presentation.screens.account.MicrophoneSettingsVM
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import java.io.File

@Composable
internal fun MicrophoneSettingsDialog(onDismiss: () -> Unit, vm: MicrophoneSettingsVM = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val playback by vm.playback.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    var denied by rememberSaveable { mutableStateOf(false) }
    var blocked by rememberSaveable { mutableStateOf(false) }
    val requestPermission = rememberMicrophonePermissionLauncher { granted ->
        denied = !granted
        blocked = !granted && activity.isMicrophoneBlockedAfterDenial()
        if (granted) vm.test()
    }
    LaunchedEffect(vm) { vm.observeDevices() }
    LifecycleResumeEffect(vm) {
        if (context.hasMicrophonePermission()) {
            denied = false
            blocked = false
        }
        onPauseOrDispose { vm.stop() }
    }
    DisposableEffect(vm) { onDispose { vm.discardSample() } }
    AccountFormDialog(saving = false, onDismiss = onDismiss) {
        MicrophoneSettingsBody(
            state, playback, onSelect = vm::select,
            onTest = {
                when {
                    context.hasMicrophonePermission() -> vm.test()
                    blocked -> context.openMicrophoneSettings()
                    else -> requestPermission()
                }
            },
            onPlay = vm::togglePlayback, onSeek = vm::seek,
            onDismiss = onDismiss,
            onSave = {
                vm.save()
                onDismiss()
            }
        ) {
            if (denied) Text(stringResource(R.string.microphone_test_permission), color = MaterialTheme.colorScheme.error)
            if (blocked) {
                TextButton(onClick = { context.openMicrophoneSettings() }) {
                    Text(stringResource(R.string.mock_test_microphone_open_settings))
                }
            }
        }
    }
}

@Composable
private fun MicrophoneSettingsBody(
    state: MicrophoneSettingsState,
    playback: AudioPlayerState,
    onSelect: (String?) -> Unit,
    onTest: () -> Unit,
    onPlay: () -> Unit,
    onSeek: (Int) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    permissionMessage: @Composable () -> Unit = {}
) {
    AccountFormBody(
        title = stringResource(R.string.settings_microphone),
        saving = false, canSave = !state.testing && !state.missing, error = null,
        onDismiss = onDismiss, onSave = onSave
    ) {
        Column(Modifier.selectableGroup()) {
            InputOption(stringResource(R.string.microphone_default), state.selectedKey == null, !state.testing) {
                onSelect(null)
            }
            state.devices.forEach { device ->
                InputOption(inputLabel(device), state.selectedKey == device.key, !state.testing) {
                    onSelect(device.key)
                }
            }
            if (state.missing) {
                Text(stringResource(R.string.microphone_missing), style = MaterialTheme.typography.bodySmall)
            }
        }
        HorizontalDivider()
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MicrophoneCheck(
                audioPlayerState = playback,
                enabled = true,
                isMicTesting = state.testing,
                micLevel = state.level,
                onTestMicrophone = onTest,
                recordingPath = state.sample?.absolutePath,
                onMyAudioClick = onPlay,
                onSeekTo = onSeek
            )
            state.routed?.let {
                Text(stringResource(R.string.microphone_routed, inputLabel(it)),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val error = if (playback.error) R.string.mock_test_microphone_playback_failed else state.error
            if (error != null) Text(stringResource(error), color = MaterialTheme.colorScheme.error)
            permissionMessage()
        }
    }
}

@Composable
private fun InputOption(label: String, selected: Boolean, enabled: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RadioButton(selected, onClick = null, enabled = enabled)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun inputLabel(device: MicrophoneInput): String {
    val label = stringResource(when (device.type) {
        AudioDeviceInfo.TYPE_BUILTIN_MIC -> R.string.microphone_builtin
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> R.string.microphone_wired
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLE_HEADSET -> R.string.microphone_bluetooth
        AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> R.string.microphone_usb
        else -> R.string.microphone_external
    })
    val name = if (device.type == AudioDeviceInfo.TYPE_BUILTIN_MIC) {
        when (device.name) {
            "bottom" -> stringResource(R.string.microphone_bottom)
            "back" -> stringResource(R.string.microphone_back)
            "top" -> stringResource(R.string.microphone_top)
            else -> device.name
        }
    } else device.name
    return if (name.isBlank()) label else "$label · $name"
}

@Preview(name = "Microphone settings · Light", widthDp = 393, heightDp = 720)
@Preview(name = "Microphone settings · Dark", widthDp = 393, heightDp = 720, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MicrophoneSettingsPreview() = MicrophonePreview(testing = true)

@Preview(name = "Microphone playback", widthDp = 360, heightDp = 640)
@Composable
private fun MicrophonePlaybackPreview() = MicrophonePreview(testing = false)

@Composable
private fun MicrophonePreview(testing: Boolean) {
    val builtIn = MicrophoneInput("phone", AudioDeviceInfo.TYPE_BUILTIN_MIC, "")
    val headset = MicrophoneInput("usb", AudioDeviceInfo.TYPE_USB_HEADSET, "Headset")
    val sample = if (testing) null else File("/preview.wav")
    SpeproveTheme {
        MicrophoneSettingsBody(
            state = MicrophoneSettingsState(
                devices = listOf(builtIn, headset), selectedKey = headset.key, routed = headset,
                testing = testing, level = 0.6f, sample = sample
            ),
            playback = AudioPlayerState(url = sample?.absolutePath, duration = 5_000),
            onSelect = {}, onTest = {}, onPlay = {}, onSeek = {}, onDismiss = {}, onSave = {}
        )
    }
}
