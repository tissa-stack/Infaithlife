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
import android.support.v4.media.session.MediaSessionCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.IntentCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.infaithlife.android.MainActivity
import com.infaithlife.android.R

class BiblePlaybackForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val i = intent
        if (i?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (i == null) return START_STICKY
        createNotificationChannel()
        val token = IntentCompat.getParcelableExtra(
            i,
            EXTRA_SESSION_TOKEN,
            MediaSessionCompat.Token::class.java,
        )
        startForeground(
            NOTIFICATION_ID,
            buildNotification(
                timerText = i.getStringExtra(EXTRA_TIMER_TEXT).orEmpty(),
                bookName = i.getStringExtra(EXTRA_BOOK_NAME).orEmpty(),
                chapterNumber = i.getIntExtra(EXTRA_CHAPTER_NUMBER, -1),
                isPlaying = i.getBooleanExtra(EXTRA_IS_PLAYING, false),
                sessionToken = token,
            ),
        )
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep the foreground notification alive even if the app task is removed.
        // Playback lifecycle is controlled explicitly via ACTION_STOP from app logic.
        super.onTaskRemoved(rootIntent)
    }

    private fun buildNotification(
        timerText: String,
        bookName: String,
        chapterNumber: Int,
        isPlaying: Boolean,
        sessionToken: MediaSessionCompat.Token?,
    ): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_CONTENT_REQUEST_CODE,
            createResumeMainActivityIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = if (bookName.isNotBlank() && chapterNumber > 0) {
            getString(R.string.bible_notification_chapter_title, bookName, chapterNumber)
        } else {
            getString(R.string.bible_home_title)
        }

        val contentText = when {
            timerText.isNotBlank() && isPlaying -> {
                getString(R.string.bible_notification_timer_playing, timerText)
            }
            timerText.isNotBlank() -> {
                getString(R.string.bible_notification_timer_paused, timerText)
            }
            isPlaying -> getString(R.string.bible_notification_now_playing)
            else -> getString(R.string.bible_notification_paused)
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bible)
            .setContentTitle(title)
            .setContentText(contentText)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (sessionToken != null) {
            builder.setStyle(MediaStyle().setMediaSession(sessionToken))
        }

        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.bible_notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = getString(R.string.bible_notification_channel_description)
                setShowBadge(false)
            }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    companion object {
        private const val EXTRA_TIMER_TEXT = "timer_text"
        private const val EXTRA_IS_PLAYING = "is_playing"
        private const val ACTION_START = "com.infaithlife.BIBLE_PLAYBACK_START"
        private const val ACTION_STOP = "com.infaithlife.BIBLE_PLAYBACK_STOP"
        private const val CHANNEL_ID = "infaith_bible_playback_channel"
        private const val NOTIFICATION_ID = 7002
        private const val NOTIFICATION_CONTENT_REQUEST_CODE = 7002

        /** Tap notification / media: bring task to foreground without changing tab or opening Listen. */
        fun createResumeMainActivityIntent(context: Context): Intent =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

        private const val EXTRA_BOOK_NAME = "book_name"
        private const val EXTRA_CHAPTER_NUMBER = "chapter_number"
        private const val EXTRA_SESSION_TOKEN = "session_token"

        fun start(
            context: Context,
            timerText: String = "",
            bookName: String = "",
            chapterNumber: Int = -1,
            isPlaying: Boolean = false,
            sessionToken: MediaSessionCompat.Token?,
        ) {
            val i = Intent(context, BiblePlaybackForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TIMER_TEXT, timerText)
                putExtra(EXTRA_BOOK_NAME, bookName)
                putExtra(EXTRA_CHAPTER_NUMBER, chapterNumber)
                putExtra(EXTRA_IS_PLAYING, isPlaying)
                putExtra(EXTRA_SESSION_TOKEN, sessionToken)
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
