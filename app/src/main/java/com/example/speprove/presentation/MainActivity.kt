package com.example.speprove.presentation

import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Intent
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
import androidx.lifecycle.lifecycleScope
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.NotificationDevice
import com.example.speprove.data.remote.socket.SessionSocketClient
import com.example.speprove.domain.models.voiceRoom.VoiceRoomInvite
import com.example.speprove.presentation.screens.notification.NOTIFICATION_ID
import com.example.speprove.presentation.screens.notification.notificationIdPattern
import com.example.speprove.presentation.common.navigation.AppNavController
import com.example.speprove.presentation.common.navigation.VoiceRoomNavigationState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.widget.EXTRA_LEARNING_PATH_REQUEST
import com.example.speprove.presentation.widget.LearningPathRequest
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val INVITE_LINK = "voiceRoomInvite"

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var tokenStorage: TokenStorage
    @Inject lateinit var notificationDevice: NotificationDevice
    @Inject lateinit var sessionSocket: SessionSocketClient
    @Inject lateinit var voiceRoomNavigation: VoiceRoomNavigationState
    private var pendingNotification by mutableStateOf<String?>(null)
    private var learningPathRequest by mutableStateOf<LearningPathRequest?>(null)
    private var pendingInvite by mutableStateOf<String?>(null)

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
        pendingNotification = if (savedInstanceState == null) intent.notificationId()
            else savedInstanceState.getString(NOTIFICATION_ID)
        pendingInvite = if (savedInstanceState == null) intent.inviteLink() else savedInstanceState.getString(INVITE_LINK)
        if (savedInstanceState == null) learningPathRequest = intent.learningPathRequest()
        lifecycleScope.launch {
            tokenStorage.sessionChanges.drop(1).collect {
                pendingNotification = null
                learningPathRequest = null
                voiceRoomNavigation.clear()
                updateVoiceRoomPictureInPictureActions(emptyList())
                setVoiceRoomPictureInPictureEnabled(false)
            }
        }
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
                AppNavController(
                    tokenStorage = tokenStorage,
                    sessionSocket = sessionSocket,
                    pendingNotification = pendingNotification,
                    consumeNotification = { pendingNotification = null },
                    learningPathRequest = learningPathRequest,
                    consumeLearningPathRequest = { learningPathRequest = null },
                    pendingInvite = pendingInvite,
                    consumeInvite = { pendingInvite = null }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        notificationDevice.sync()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.notificationId()?.let { pendingNotification = it }
        intent.inviteLink()?.let { pendingInvite = it }
        intent.learningPathRequest()?.let { learningPathRequest = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(NOTIFICATION_ID, pendingNotification)
        outState.putString(INVITE_LINK, pendingInvite)
        super.onSaveInstanceState(outState)
    }

    private fun Intent.inviteLink(): String? =
        dataString?.takeIf { action == Intent.ACTION_VIEW && VoiceRoomInvite.parse(it) != null }

    private fun Intent.learningPathRequest(): LearningPathRequest? =
        if (flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) null
        else getStringExtra(EXTRA_LEARNING_PATH_REQUEST)
            ?.let { name -> LearningPathRequest.entries.firstOrNull { it.name == name } }

    private fun Intent.notificationId(): String? =
        getStringExtra(NOTIFICATION_ID)?.takeIf(notificationIdPattern::matches)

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
