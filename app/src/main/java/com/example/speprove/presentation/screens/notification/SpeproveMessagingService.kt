package com.example.speprove.presentation.screens.notification

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.speprove.R
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.NotificationDevice
import com.example.speprove.data.remote.notificationsAllowed
import com.example.speprove.presentation.MainActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

internal const val NOTIFICATION_ID = "notificationId"
internal val notificationIdPattern = Regex("[0-9a-fA-F]{24}")

@AndroidEntryPoint
class SpeproveMessagingService : FirebaseMessagingService() {
    @Inject lateinit var device: NotificationDevice
    @Inject lateinit var tokens: TokenStorage

    override fun onRegistered(installationId: String) {
        device.sync(installationId)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        if (tokens.accountSessionGeneration() == null || !notificationsAllowed()) return
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val id = message.data[NOTIFICATION_ID]?.takeIf(notificationIdPattern::matches) ?: return
        val content = message.notification ?: return
        val intent = Intent(this, MainActivity::class.java).apply {
            action = "$packageName.notification.$id"
            putExtra(NOTIFICATION_ID, id)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val open = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, getString(R.string.notification_channel_id))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(content.title ?: getString(R.string.app_name))
            .setContentText(content.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        NotificationManagerCompat.from(this).notify(id, 0, notification)
    }
}
