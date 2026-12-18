package com.example.speprove.presentation

import android.app.Application
import com.example.speprove.data.remote.NotificationDevice
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MainApplication : Application() {
    @Inject lateinit var notificationDevice: NotificationDevice

    override fun onCreate() {
        super.onCreate()
        notificationDevice.start()
    }
}
