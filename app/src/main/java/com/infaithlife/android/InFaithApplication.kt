package com.infaithlife.android

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.infaithlife.android.data.fcm.InFaithFirebaseMessagingService
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class InFaithApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                InFaithFirebaseMessagingService.CHANNEL_ID,
                "InFaith Notifications",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Push notifications from InFaith"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}
