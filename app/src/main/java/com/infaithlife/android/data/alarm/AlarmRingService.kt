package com.infaithlife.android.data.alarm

import android.app.NotificationChannel
import android.app.KeyguardManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.infaithlife.android.R
import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.data.remote.dto.AlarmEventRequestDto
import com.infaithlife.android.domain.repository.AlarmRepository
import com.infaithlife.android.presentation.alarm.AlarmRingActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

/**
 * Foreground service: plays cached (or fallback) alarm audio, then POSTs alarm event and reschedules.
 * Snooze schedules a one-shot without completing the session.
 */
@AndroidEntryPoint
class AlarmRingService : Service() {

    @Inject lateinit var api: InFaithApiService
    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var alarmRingSessionStore: AlarmRingSessionStore

    private var player: ExoPlayer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var sessionBundle: android.os.Bundle? = null
    private val sessionCompleted = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                intent.extras?.takeIf { it.keySet().isNotEmpty() }?.let { extras ->
                    sessionBundle = Bundle(extras)
                }
                completeSessionFromRing()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                snoozeAndStop(intent)
                return START_NOT_STICKY
            }
        }

        val b = intent?.extras ?: return START_NOT_STICKY
        sessionBundle = Bundle(b)
        sessionCompleted.set(false)

        val snap = AlarmRingSessionSnapshot.fromBundle(b)
        if (snap.alarmId.isNotBlank()) {
            alarmRingSessionStore.setActive(snap)
        }

        val title = b.getString(AlarmReceiver.EXTRA_ALARM_TITLE) ?: getString(R.string.blessed_moments_title)
        val localPath = b.getString(AlarmReceiver.EXTRA_TRACK_LOCAL_PATH)
        val trackUrl = b.getString(AlarmReceiver.EXTRA_TRACK_URL)

        createNotificationChannel()
        startForeground(AlarmRingNotificationIds.NOTIFICATION_ID, buildNotification(title, b))

        val keyguard = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
        val isLocked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            keyguard.isDeviceLocked
        } else {
            @Suppress("DEPRECATION")
            keyguard.isKeyguardLocked
        }
        if (isLocked) {
            val ringUiIntent = Intent(this, AlarmRingActivity::class.java)
            ringUiIntent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP,
            )
            ringUiIntent.addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or Intent.FLAG_ACTIVITY_NO_HISTORY)
            ringUiIntent.putExtras(Bundle(b))
            startActivity(ringUiIntent)
        }

        val mediaUri = resolveAlarmMediaUri(localPath, trackUrl)
        if (mediaUri != null) {
            val exo = ExoPlayer.Builder(this).build().also { player = it }
            exo.setMediaItem(MediaItem.fromUri(mediaUri))
            exo.prepare()
            exo.playWhenReady = true
            exo.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_ENDED) {
                        completeSessionFromRing()
                    }
                }
            })
        }

        return START_NOT_STICKY
    }

    private fun snoozeAndStop(intent: Intent?) {
        intent?.extras?.let { sessionBundle = Bundle(it) }
        val b = sessionBundle
        val alarmId = b?.getString(AlarmReceiver.EXTRA_ALARM_ID)
        val repeatLabel = b?.getString(AlarmReceiver.EXTRA_REPEAT_INTERVAL) ?: "5 min"
        val delayMs = parseRepeatIntervalToMillis(repeatLabel)

        player?.stop()
        player?.release()
        player = null

        if (alarmId.isNullOrBlank()) {
            alarmRingSessionStore.clear()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        scope.launch {
            try {
                val alarm = alarmRepository.getAll().find { it.id == alarmId }
                alarm?.let {
                    alarmScheduler.scheduleSnooze(it, delayMs)
                    // Original exact alarm was consumed; re-arm the next recurring occurrence.
                    alarmScheduler.schedule(it)
                }
            } finally {
                alarmRingSessionStore.clear()
                sendBroadcast(Intent(ACTION_RING_SESSION_ENDED))
                withContext(Dispatchers.Main) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
    }

    private fun completeSessionFromRing() {
        if (!sessionCompleted.compareAndSet(false, true)) return
        val b = sessionBundle

        player?.stop()
        player?.release()
        player = null

        if (b == null) {
            alarmRingSessionStore.clear()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        scope.launch {
            try {
                postAlarmEvent(b)
                val alarmId = b.getString(AlarmReceiver.EXTRA_ALARM_ID)
                val alarm = alarmId?.let { id -> alarmRepository.getAll().find { it.id == id } }
                alarm?.let { alarmScheduler.schedule(it) }
            } finally {
                alarmRingSessionStore.clear()
                sendBroadcast(Intent(ACTION_RING_SESSION_ENDED))
                withContext(Dispatchers.Main) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
    }

    private suspend fun postAlarmEvent(b: android.os.Bundle) {
        val hour24 = hour24FromExtras(b)
        val minute = b.getInt(AlarmReceiver.EXTRA_MINUTE, 0)
        val alarmTime = "%02d:%02d".format(hour24, minute)
        val messageType = b.getString(AlarmReceiver.EXTRA_MESSAGE_TYPE).orEmpty()
        val contentType = messageTypeToApiContentType(messageType)
        val trackId = b.getString(AlarmReceiver.EXTRA_TRACK_ID)
        runCatching {
            api.postAlarmEvent(
                AlarmEventRequestDto(
                    alarmTime = alarmTime,
                    contentType = contentType,
                    contentId = trackId?.takeIf { it.isNotBlank() },
                ),
            )
        }
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }

    private fun buildNotification(title: String, extras: Bundle) = run {
        val extrasCopy = Bundle(extras)
        val activityIntent = Intent(this, AlarmRingActivity::class.java)
        activityIntent.setFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP,
        )
        activityIntent.putExtras(extrasCopy)
        val contentPi = PendingIntent.getActivity(
            this,
            0,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val fullScreenPi = PendingIntent.getActivity(
            this,
            1,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = Intent(this, AlarmRingService::class.java).apply {
            action = ACTION_STOP
            putExtras(Bundle(extras))
        }
        val stopPi = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val snoozeIntent = Intent(this, AlarmRingService::class.java).apply {
            action = ACTION_SNOOZE
            putExtras(Bundle(extras))
        }
        val snoozePi = PendingIntent.getService(
            this,
            3,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        NotificationCompat.Builder(this, AlarmRingNotificationIds.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(title)
            .setContentText(getString(R.string.alarm_notification_text))
            .setContentIntent(contentPi)
            .addAction(R.drawable.ic_alarm, getString(R.string.alarm_action_snooze), snoozePi)
            .addAction(R.drawable.ic_alarm, getString(R.string.alarm_action_dismiss), stopPi)
            .setOngoing(true)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPi, true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                AlarmRingNotificationIds.CHANNEL_ID,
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
        const val ACTION_STOP = "com.infaithlife.ALARM_STOP"
        const val ACTION_SNOOZE = "com.infaithlife.ALARM_SNOOZE"
        const val ACTION_RING_SESSION_ENDED = "com.infaithlife.ALARM_RING_SESSION_ENDED"
    }
}

private object AlarmRingNotificationIds {
    const val CHANNEL_ID = "infaith_alarm_channel"
    const val NOTIFICATION_ID = 7001
}

internal fun hour24FromExtras(b: android.os.Bundle): Int {
    val hour12 = b.getInt(AlarmReceiver.EXTRA_HOUR12, 12).coerceIn(1, 12)
    val isAm = b.getBoolean(AlarmReceiver.EXTRA_IS_AM, true)
    return when {
        hour12 == 12 && isAm -> 0
        hour12 == 12 && !isAm -> 12
        isAm -> hour12
        else -> hour12 + 12
    }
}

internal fun messageTypeToApiContentType(messageType: String): String = when (messageType) {
    "Daily verse" -> "daily_verse"
    "Custom message" -> "custom_message"
    "Infaith" -> "infaith"
    else -> "infaith"
}

/** Parses labels like "5 min", "10 min" into milliseconds for snooze. */
internal fun parseRepeatIntervalToMillis(label: String): Long {
    val minutes = Regex("(\\d+)").find(label)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 120) ?: 5
    return minutes * 60_000L
}

private fun resolveAlarmMediaUri(localPath: String?, trackUrl: String?): Uri? {
    if (!localPath.isNullOrBlank() && File(localPath).exists()) {
        return Uri.fromFile(File(localPath))
    }
    if (!trackUrl.isNullOrBlank()) {
        return Uri.parse(trackUrl)
    }
    return android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
        ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
}
