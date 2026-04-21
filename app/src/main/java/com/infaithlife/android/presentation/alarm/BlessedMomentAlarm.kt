package com.infaithlife.android.presentation.alarm

import com.infaithlife.android.domain.model.AlarmModel
import java.util.UUID

/** Single blessed moment alarm shown on [BlessedMomentsScreen]. */
data class BlessedMomentAlarm(
    val id: String = UUID.randomUUID().toString(),
    /** Clock hour 1–12. */
    val hour12: Int,
    val minute: Int,
    val isAm: Boolean,
    val title: String,
    val enabled: Boolean = true,
    val selectedDaysMask: Int = 0b11111,
    val messageType: String = "Infaith",
    val soundName: String = "",
    /** UUID of the selected music track from the API; null if none selected. */
    val trackId: String? = null,
    /** Streaming URL of the selected track used by [AlarmRingService]. */
    val trackFileUrl: String? = null,
    val trackLocalPath: String? = null,
    val repeatInterval: String = "5 min"
)

enum class BlessedAlarmTimePhase {
    Morning,
    Afternoon,
    Night
}

fun BlessedMomentAlarm.hour24(): Int = when {
    hour12 == 12 && isAm -> 0
    hour12 == 12 && !isAm -> 12
    isAm -> hour12
    else -> hour12 + 12
}

fun BlessedMomentAlarm.timePhase(): BlessedAlarmTimePhase = when (hour24()) {
    in 5..11 -> BlessedAlarmTimePhase.Morning
    in 12..17 -> BlessedAlarmTimePhase.Afternoon
    else -> BlessedAlarmTimePhase.Night
}

fun BlessedMomentAlarm.displayTime(): String =
    "${"%02d".format(hour12)}:${"%02d".format(minute)} ${if (isAm) "AM" else "PM"}"

fun BlessedMomentAlarm.toAlarmModel(): AlarmModel = AlarmModel(
    id = id,
    hour12 = hour12,
    minute = minute,
    isAm = isAm,
    title = title,
    enabled = enabled,
    selectedDaysMask = selectedDaysMask,
    messageType = messageType,
    soundName = soundName,
    trackId = trackId,
    trackFileUrl = trackFileUrl,
    trackLocalPath = trackLocalPath,
    repeatInterval = repeatInterval,
)

fun AlarmModel.toBlessedMomentAlarm(): BlessedMomentAlarm = BlessedMomentAlarm(
    id = id,
    hour12 = hour12,
    minute = minute,
    isAm = isAm,
    title = title,
    enabled = enabled,
    selectedDaysMask = selectedDaysMask,
    messageType = messageType,
    soundName = soundName,
    trackId = trackId,
    trackFileUrl = trackFileUrl,
    trackLocalPath = trackLocalPath,
    repeatInterval = repeatInterval,
)
