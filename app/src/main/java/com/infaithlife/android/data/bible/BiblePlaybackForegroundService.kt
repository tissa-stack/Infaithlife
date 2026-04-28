package com.infaithlife.android.data.bible

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.infaithlife.android.MainActivity
import com.infaithlife.android.R

class BiblePlaybackForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        createNotificationChannel()
        startForeground(
            NOTIFICATION_ID,
            buildNotification(intent?.getStringExtra(EXTRA_TIMER_TEXT).orEmpty()),
        )
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // If user removes the app task from recents, clear the playback notification too.
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    private fun buildNotification(timerText: String): Notification {
        val openBibleIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            7002,
            openBibleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bible)
            .setContentTitle(getString(R.string.bible_home_title))
            .setContentText(
                if (timerText.isNotBlank()) timerText else getString(R.string.bible_listen_timer)
            )
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Bible Playback",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Background Bible audio playback"
            }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    companion object {
        private const val EXTRA_TIMER_TEXT = "timer_text"
        private const val ACTION_START = "com.infaithlife.BIBLE_PLAYBACK_START"
        private const val ACTION_STOP = "com.infaithlife.BIBLE_PLAYBACK_STOP"
        private const val CHANNEL_ID = "infaith_bible_playback_channel"
        private const val NOTIFICATION_ID = 7002

        fun start(context: Context, timerText: String = "") {
            val i = Intent(context, BiblePlaybackForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TIMER_TEXT, timerText)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(i)
            } else {
                context.startService(i)
            }
        }

        fun stop(context: Context) {
            val i = Intent(context, BiblePlaybackForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(i)
        }
    }
}

