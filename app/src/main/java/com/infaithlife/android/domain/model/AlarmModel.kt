package com.infaithlife.android.domain.model

import java.util.UUID

/**
 * Persisted alarm model. Stored as JSON in DataStore and scheduled via AlarmManager.
 * [selectedDaysMask] bit 0 = Monday … bit 6 = Sunday.
 */
data class AlarmModel(
    val id: String = UUID.randomUUID().toString(),
    val hour12: Int,
    val minute: Int,
    val isAm: Boolean,
    val title: String,
    val enabled: Boolean = true,
    val selectedDaysMask: Int = 0b1111111,
    val messageType: String = "Infaith",
    val soundName: String = "",
    val trackId: String? = null,
    val trackFileUrl: String? = null,
    /** Absolute path to a cached copy of [trackFileUrl] for offline playback. */
    val trackLocalPath: String? = null,
    val repeatInterval: String = "5 min",
) {
    fun hour24(): Int = when {
        hour12 == 12 && isAm -> 0
        hour12 == 12 && !isAm -> 12
        isAm -> hour12
        else -> hour12 + 12
    }

    fun displayTime(): String =
        "${"%02d".format(hour12)}:${"%02d".format(minute)} ${if (isAm) "AM" else "PM"}"
}
