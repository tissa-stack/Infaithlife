package com.infaithlife.android.data.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.infaithlife.android.MainActivity
import com.infaithlife.android.R
import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.data.remote.dto.AlarmEventRequestDto
import com.infaithlife.android.domain.repository.AlarmRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/**
 * Foreground service that plays the alarm track and POSTs an alarm event.
 * Stopped by dismissing the notification or calling stopSelf().
 */
@AndroidEntryPoint
class AlarmRingService : Service() {

    @Inject lateinit var api: InFaithApiService
    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler

    private var player: ExoPlayer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val alarmId = intent?.getStringExtra(AlarmReceiver.EXTRA_ALARM_ID) ?: ""
        val title = intent?.getStringExtra(AlarmReceiver.EXTRA_ALARM_TITLE) ?: "Blessed Moment"
        val trackId = intent?.getStringExtra(AlarmReceiver.EXTRA_TRACK_ID)
        val trackUrl = intent?.getStringExtra(AlarmReceiver.EXTRA_TRACK_URL)
        val hour12 = intent?.getIntExtra(AlarmReceiver.EXTRA_HOUR12, 0) ?: 0
        val minute = intent?.getIntExtra(AlarmReceiver.EXTRA_MINUTE, 0) ?: 0
        val isAm = intent?.getBooleanExtra(AlarmReceiver.EXTRA_IS_AM, true) ?: true

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(title))

        // Play track if URL is available
        if (!trackUrl.isNullOrBlank()) {
            val exo = ExoPlayer.Builder(this).build().also { player = it }
            exo.setMediaItem(MediaItem.fromUri(trackUrl))
            exo.prepare()
            exo.playWhenReady = true
        }

        // POST alarm event and reschedule for the next occurrence
        scope.launch {
            val alarmTime = "%02d:%02d %s".format(hour12, minute, if (isAm) "AM" else "PM")
            val isoTime = SimpleDateFormat("HH:mm:ss.SSS'Z'", Locale.US).format(Date())
            if (!trackId.isNullOrBlank()) {
                runCatching {
                    api.postAlarmEvent(
                        AlarmEventRequestDto(
                            alarmTime = isoTime,
                            contentType = "music",
                            contentId = trackId,
                        )
                    )
                }
            }
            // Reschedule for the next day/occurrence
            val alarm = alarmRepository.getAll().find { it.id == alarmId }
            alarm?.let { alarmScheduler.schedule(it) }
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        player?.stop()
        player?.release()
        player = null
        super.onDestroy()
    }

    private fun buildNotification(title: String) = run {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, AlarmRingService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(title)
            .setContentText("Tap to open · Dismiss to stop")
            .setContentIntent(openPi)
            .addAction(R.drawable.ic_alarm, "Dismiss", stopPi)
            .setOngoing(true)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(openPi, true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Alarm",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Blessed Moment alarm notifications"
                setBypassDnd(true)
            }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "infaith_alarm_channel"
        private const val NOTIFICATION_ID = 7001
        const val ACTION_STOP = "com.infaithlife.ALARM_STOP"
    }
}
