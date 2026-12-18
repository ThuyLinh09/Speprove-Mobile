package com.example.speprove.data.remote

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.speprove.R
import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.dto.notification.RegisterNotificationDevice
import com.example.speprove.data.remote.dto.notification.RemoveNotificationDevice
import com.google.android.gms.tasks.Tasks
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal fun Context.notificationsAllowed(): Boolean {
    if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return false
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
    val channel = getSystemService(NotificationManager::class.java)
        .getNotificationChannel(getString(R.string.notification_channel_id))
    return channel?.importance != NotificationManager.IMPORTANCE_NONE
}

@Singleton
class NotificationDevice @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val tokens: TokenStorage,
    private val prefs: SharedPreferences,
    private val api: ApiInterface
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val messaging get() = FirebaseMessaging.getInstance()
    private val deviceState = context.getSharedPreferences("notification_permission", Context.MODE_PRIVATE)
    private var syncedSession: Long? = null
    private var registeredFid: String? = null

    fun start() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    context.getString(R.string.notification_channel_id),
                    context.getString(R.string.notifications),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        scope.launch {
            tokens.sessionChanges.collect {
                if (tokens.accountSessionGeneration() == null) {
                    NotificationManagerCompat.from(context).cancelAll()
                }
                if (it != 0L || tokens.accountSessionGeneration() == null) sync()
            }
        }
    }

    fun sync(fid: String? = null) {
        val generation = tokens.accountSessionGeneration()
        scope.launch {
            repeat(2) { attempt ->
                try {
                    lock.withLock {
                        if (generation != tokens.accountSessionGeneration()) return@launch
                        if (generation == null || !context.notificationsAllowed()) {
                            disable(generation)
                        } else if (fid != null) {
                            save(generation, fid)
                        } else if (syncedSession != generation) {
                            Tasks.await(messaging.register(), 20, TimeUnit.SECONDS)
                            if (generation == tokens.accountSessionGeneration() && context.notificationsAllowed()) {
                                deviceState.edit().remove(UNREGISTER_PENDING).apply()
                                messaging.isAutoInitEnabled = true
                            } else {
                                deviceState.edit().putBoolean(UNREGISTER_PENDING, true).apply()
                                sync()
                            }
                        }
                    }
                    return@launch
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Log.w("NotificationDevice", "Device sync failed: ${error.javaClass.simpleName}")
                    if (attempt == 0) delay(5_000)
                }
            }
        }
    }

    private suspend fun save(generation: Long, fid: String) {
        if (fid.isBlank() || (syncedSession == generation && registeredFid == fid)) return
        val deviceId = synchronized(tokens) {
            if (generation != tokens.accountSessionGeneration()) return
            prefs.getString(DEVICE, null) ?: UUID.randomUUID().toString().also {
                prefs.edit().putString(DEVICE, it).apply()
            }
        }
        ApiRequest.requireSuccess {
            api.registerNotificationDevice(RegisterNotificationDevice(fid, deviceId), RequestSession(generation))
        }
        synchronized(tokens) {
            if (generation != tokens.accountSessionGeneration()) return
            prefs.edit().putString(FID, fid).apply()
            registeredFid = fid
            syncedSession = generation
        }
    }

    private suspend fun disable(generation: Long?) {
        syncedSession = null
        registeredFid = null
        val fid = prefs.getString(FID, null)
        val unregister = messaging.isAutoInitEnabled || deviceState.getBoolean(UNREGISTER_PENDING, false)
        if (unregister) {
            deviceState.edit().putBoolean(UNREGISTER_PENDING, true).apply()
            messaging.isAutoInitEnabled = false
        }
        try {
            if (generation != null && fid != null) {
                ApiRequest.requireSuccess {
                    api.removeNotificationDevice(RemoveNotificationDevice(fid), RequestSession(generation))
                }
                synchronized(tokens) {
                    if (generation == tokens.accountSessionGeneration()) prefs.edit().remove(FID).apply()
                }
            }
        } finally {
            if (unregister) {
                Tasks.await(messaging.unregister(), 20, TimeUnit.SECONDS)
                deviceState.edit().remove(UNREGISTER_PENDING).apply()
            }
        }
    }

    private companion object {
        const val DEVICE = "notification_device"
        const val FID = "notification_fid"
        const val UNREGISTER_PENDING = "unregister_pending"
    }
}
