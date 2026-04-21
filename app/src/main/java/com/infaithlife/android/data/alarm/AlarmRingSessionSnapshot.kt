package com.infaithlife.android.data.alarm

import android.os.Bundle

/** Serializable mirror of [AlarmReceiver] extras for restoring the ring UI after process death. */
data class AlarmRingSessionSnapshot(
    val alarmId: String = "",
    val alarmTitle: String = "",
    val trackId: String? = null,
    val trackUrl: String? = null,
    val trackLocalPath: String? = null,
    val hour12: Int = 12,
    val minute: Int = 0,
    val isAm: Boolean = true,
    val messageType: String? = null,
    val repeatInterval: String? = null,
) {
    fun toBundle(): Bundle =
        Bundle().apply {
            putString(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putString(AlarmReceiver.EXTRA_ALARM_TITLE, alarmTitle)
            trackId?.let { putString(AlarmReceiver.EXTRA_TRACK_ID, it) }
            trackUrl?.let { putString(AlarmReceiver.EXTRA_TRACK_URL, it) }
            trackLocalPath?.let { putString(AlarmReceiver.EXTRA_TRACK_LOCAL_PATH, it) }
            putInt(AlarmReceiver.EXTRA_HOUR12, hour12)
            putInt(AlarmReceiver.EXTRA_MINUTE, minute)
            putBoolean(AlarmReceiver.EXTRA_IS_AM, isAm)
            messageType?.let { putString(AlarmReceiver.EXTRA_MESSAGE_TYPE, it) }
            repeatInterval?.let { putString(AlarmReceiver.EXTRA_REPEAT_INTERVAL, it) }
        }

    companion object {
        fun fromBundle(b: Bundle): AlarmRingSessionSnapshot =
            AlarmRingSessionSnapshot(
                alarmId = b.getString(AlarmReceiver.EXTRA_ALARM_ID).orEmpty(),
                alarmTitle = b.getString(AlarmReceiver.EXTRA_ALARM_TITLE).orEmpty(),
                trackId = b.getString(AlarmReceiver.EXTRA_TRACK_ID),
                trackUrl = b.getString(AlarmReceiver.EXTRA_TRACK_URL),
                trackLocalPath = b.getString(AlarmReceiver.EXTRA_TRACK_LOCAL_PATH),
                hour12 = b.getInt(AlarmReceiver.EXTRA_HOUR12, 12),
                minute = b.getInt(AlarmReceiver.EXTRA_MINUTE, 0),
                isAm = b.getBoolean(AlarmReceiver.EXTRA_IS_AM, true),
                messageType = b.getString(AlarmReceiver.EXTRA_MESSAGE_TYPE),
                repeatInterval = b.getString(AlarmReceiver.EXTRA_REPEAT_INTERVAL),
            )
    }
}
