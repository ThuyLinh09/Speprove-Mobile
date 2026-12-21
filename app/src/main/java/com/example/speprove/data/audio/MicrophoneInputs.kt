package com.example.speprove.data.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject
import javax.inject.Singleton

data class MicrophoneInput(val key: String, val type: Int, val name: String)

@Singleton
class MicrophoneInputs @Inject constructor(@ApplicationContext context: Context) {
    private val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val preferences = context.getSharedPreferences("audio_input", Context.MODE_PRIVATE)

    var selectedKey: String?
        get() = preferences.getString("microphone", null)
        set(value) { preferences.edit().putString("microphone", value).apply() }

    val available = callbackFlow {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                trySend(inputs().keys.toList())
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                trySend(inputs().keys.toList())
            }
        }
        manager.registerAudioDeviceCallback(callback, null)
        trySend(inputs().keys.toList())
        awaitClose { manager.unregisterAudioDeviceCallback(callback) }
    }.distinctUntilChanged()

    fun resolve(key: String? = selectedKey): AudioDeviceInfo? {
        if (key == null) return null
        return inputs().entries.firstOrNull { it.key.key == key }?.value
    }

    fun describe(device: AudioDeviceInfo): MicrophoneInput {
        val name = device.productName.toString()
        val address = if (Build.VERSION.SDK_INT >= 28) device.address else ""
        val key = "${device.type}:${address.ifBlank { name }}"
        val label = if (device.type == AudioDeviceInfo.TYPE_BUILTIN_MIC) address else name
        return MicrophoneInput(key, device.type, label)
    }

    @Suppress("DEPRECATION")
    fun requestBluetoothRoute(input: AudioDeviceInfo?): (() -> Unit)? {
        if (input == null || input.type != AudioDeviceInfo.TYPE_BLUETOOTH_SCO &&
            input.type != AudioDeviceInfo.TYPE_BLE_HEADSET
        ) return null

        return try {
            if (Build.VERSION.SDK_INT >= 31) {
                val output = manager.availableCommunicationDevices.firstOrNull {
                    it.type == input.type && (input.address.isBlank() || it.address == input.address)
                } ?: return null
                if (manager.communicationDevice?.id == output.id || !manager.setCommunicationDevice(output)) return null
                manager::clearCommunicationDevice
            } else {
                if (!manager.isBluetoothScoAvailableOffCall || manager.isBluetoothScoOn) return null
                manager.startBluetoothSco()
                manager::stopBluetoothSco
            }
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun inputs(): Map<MicrophoneInput, AudioDeviceInfo> =
        manager.getDevices(AudioManager.GET_DEVICES_INPUTS)
            .filter { it.type in inputTypes }
            .associateBy(::describe)

    private companion object {
        val inputTypes = buildSet {
            add(AudioDeviceInfo.TYPE_BUILTIN_MIC)
            add(AudioDeviceInfo.TYPE_WIRED_HEADSET)
            add(AudioDeviceInfo.TYPE_USB_DEVICE)
            add(AudioDeviceInfo.TYPE_BLUETOOTH_SCO)
            add(AudioDeviceInfo.TYPE_LINE_ANALOG)
            add(AudioDeviceInfo.TYPE_LINE_DIGITAL)
            if (Build.VERSION.SDK_INT >= 26) add(AudioDeviceInfo.TYPE_USB_HEADSET)
            if (Build.VERSION.SDK_INT >= 31) add(AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
    }
}
