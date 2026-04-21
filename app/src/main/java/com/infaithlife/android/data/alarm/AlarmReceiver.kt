package com.infaithlife.android.data.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receives the OS alarm broadcast and delegates to [AlarmRingService].
 * All extras are forwarded so the service can show the notification and play audio.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_ALARM_FIRE) return
        val serviceIntent = Intent(context, AlarmRingService::class.java).apply {
            putExtras(intent)
        }
        context.startForegroundService(serviceIntent)
    }

    companion object {
        const val ACTION_ALARM_FIRE = "com.infaithlife.ALARM_FIRE"
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_ALARM_TITLE = "alarm_title"
        const val EXTRA_TRACK_ID = "track_id"
        const val EXTRA_TRACK_URL = "track_url"
        const val EXTRA_TRACK_LOCAL_PATH = "track_local_path"
        const val EXTRA_HOUR12 = "hour12"
        const val EXTRA_MINUTE = "minute"
        const val EXTRA_IS_AM = "is_am"
        const val EXTRA_MESSAGE_TYPE = "message_type"
        const val EXTRA_REPEAT_INTERVAL = "repeat_interval"
    }
}
