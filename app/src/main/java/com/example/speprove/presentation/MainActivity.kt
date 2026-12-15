package com.example.speprove.presentation

import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.presentation.common.navigation.AppNavController
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var tokenStorage: TokenStorage

    internal val supportsVoiceRoomPictureInPicture by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }
    private var voiceRoomPictureInPictureEnabled = false
    private var voiceRoomPictureInPictureActions = emptyList<RemoteAction>()
    internal var voiceRoomInPictureInPicture by mutableStateOf(false)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            voiceRoomInPictureInPicture = isInPictureInPictureMode
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val controller = WindowCompat.getInsetsController(
            window,
            window.decorView
        )

        controller.hide(
            WindowInsetsCompat.Type.navigationBars()
        )

        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            SpeproveTheme {
                AppNavController(tokenStorage)
            }
        }
    }

    internal fun setVoiceRoomPictureInPictureEnabled(enabled: Boolean) {
        if (!supportsVoiceRoomPictureInPicture || voiceRoomPictureInPictureEnabled == enabled) return
        voiceRoomPictureInPictureEnabled = enabled
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setPictureInPictureParams(voiceRoomPictureInPictureParams())
        }
    }

    internal fun updateVoiceRoomPictureInPictureActions(actions: List<RemoteAction>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !supportsVoiceRoomPictureInPicture) return
        voiceRoomPictureInPictureActions = actions
        setPictureInPictureParams(voiceRoomPictureInPictureParams())
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.O until Build.VERSION_CODES.S &&
            voiceRoomPictureInPictureEnabled && !isInPictureInPictureMode
        ) {
            enterPictureInPictureMode(voiceRoomPictureInPictureParams())
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        voiceRoomInPictureInPicture = isInPictureInPictureMode
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun voiceRoomPictureInPictureParams(): PictureInPictureParams =
        PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).apply {
            setActions(voiceRoomPictureInPictureActions)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setAutoEnterEnabled(voiceRoomPictureInPictureEnabled)
                setSeamlessResizeEnabled(false)
            }
        }.build()
}
