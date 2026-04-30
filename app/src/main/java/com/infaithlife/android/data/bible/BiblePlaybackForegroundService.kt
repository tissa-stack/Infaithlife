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
            buildNotification(
                timerText = intent?.getStringExtra(EXTRA_TIMER_TEXT).orEmpty(),
                bookName = intent?.getStringExtra(EXTRA_BOOK_NAME).orEmpty(),
                chapterNumber = intent?.getIntExtra(EXTRA_CHAPTER_NUMBER, -1) ?: -1,
                resumePositionMs = intent?.getLongExtra(EXTRA_RESUME_POSITION_MS, 0L) ?: 0L,
            ),
        )
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep the foreground timer notification alive even if the app task is removed.
        // Timer lifecycle is controlled explicitly via ACTION_STOP from app logic.
        super.onTaskRemoved(rootIntent)
    }

    private fun buildNotification(
        timerText: String,
        bookName: String,
        chapterNumber: Int,
        resumePositionMs: Long,
    ): Notification {
        val openBibleIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_LISTEN_FROM_NOTIFICATION, true)
            if (bookName.isNotBlank()) {
                putExtra(EXTRA_BOOK_NAME, bookName)
            }
            if (chapterNumber > 0) {
                putExtra(EXTRA_CHAPTER_NUMBER, chapterNumber)
            }
            putExtra(EXTRA_RESUME_POSITION_MS, resumePositionMs.coerceAtLeast(0L))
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
        const val EXTRA_OPEN_LISTEN_FROM_NOTIFICATION = "open_listen_from_notification"
        const val EXTRA_BOOK_NAME = "book_name"
        const val EXTRA_CHAPTER_NUMBER = "chapter_number"
        const val EXTRA_RESUME_POSITION_MS = "resume_position_ms"

        fun start(
            context: Context,
            timerText: String = "",
            bookName: String = "",
            chapterNumber: Int = -1,
            resumePositionMs: Long = 0L,
        ) {
            val i = Intent(context, BiblePlaybackForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TIMER_TEXT, timerText)
                putExtra(EXTRA_BOOK_NAME, bookName)
                putExtra(EXTRA_CHAPTER_NUMBER, chapterNumber)
                putExtra(EXTRA_RESUME_POSITION_MS, resumePositionMs.coerceAtLeast(0L))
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

