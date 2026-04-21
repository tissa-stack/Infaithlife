package com.infaithlife.android.data.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.infaithlife.android.domain.model.AlarmModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(alarm: AlarmModel) {
        if (!alarm.enabled) {
            cancel(alarm)
            return
        }
        val triggerMs = nextTriggerMs(alarm) ?: return
        val intent = buildIntent(alarm)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, intent)
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerMs, intent)
        }
    }

    fun cancel(alarm: AlarmModel) {
        alarmManager.cancel(buildIntent(alarm))
        cancelSnoozePending(alarm.id)
    }

    /** One-shot ring after [delayMs] (snooze). Does not replace the recurring schedule. */
    fun scheduleSnooze(alarm: AlarmModel, delayMs: Long) {
        val triggerMs = System.currentTimeMillis() + delayMs
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_FIRE
            putAlarmExtras(this, alarm)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            snoozeRequestCode(alarm.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        }
    }

    private fun cancelSnoozePending(alarmId: String) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_FIRE
        }
        val pi = PendingIntent.getBroadcast(
            context,
            snoozeRequestCode(alarmId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pi)
    }

    private fun snoozeRequestCode(alarmId: String): Int = alarmId.hashCode() xor 0x50E47E10

    private fun putAlarmExtras(intent: Intent, alarm: AlarmModel) {
        intent.putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarm.id)
        intent.putExtra(AlarmReceiver.EXTRA_ALARM_TITLE, alarm.title)
        intent.putExtra(AlarmReceiver.EXTRA_TRACK_ID, alarm.trackId)
        intent.putExtra(AlarmReceiver.EXTRA_TRACK_URL, alarm.trackFileUrl)
        intent.putExtra(AlarmReceiver.EXTRA_TRACK_LOCAL_PATH, alarm.trackLocalPath)
        intent.putExtra(AlarmReceiver.EXTRA_HOUR12, alarm.hour12)
        intent.putExtra(AlarmReceiver.EXTRA_MINUTE, alarm.minute)
        intent.putExtra(AlarmReceiver.EXTRA_IS_AM, alarm.isAm)
        intent.putExtra(AlarmReceiver.EXTRA_MESSAGE_TYPE, alarm.messageType)
        intent.putExtra(AlarmReceiver.EXTRA_REPEAT_INTERVAL, alarm.repeatInterval)
    }

    fun rescheduleAll(alarms: List<AlarmModel>) {
        alarms.forEach { schedule(it) }
    }

    private fun buildIntent(alarm: AlarmModel): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_FIRE
            putAlarmExtras(this, alarm)
        }
        val requestCode = alarm.id.hashCode()
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /**
     * Returns the epoch-ms of the next trigger time, respecting [AlarmModel.selectedDaysMask].
     * Bit 0 = Monday (Calendar.MONDAY=2), bit 6 = Sunday (Calendar.SUNDAY=1).
     */
    private fun nextTriggerMs(alarm: AlarmModel): Long? {
        val now = Calendar.getInstance()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, alarm.hour24())
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // If no days selected, just fire once (next occurrence today or tomorrow).
        if (alarm.selectedDaysMask == 0) {
            if (cal.timeInMillis <= now.timeInMillis) cal.add(Calendar.DAY_OF_YEAR, 1)
            return cal.timeInMillis
        }
        // Find the nearest enabled day-of-week.
        for (offset in 0..6) {
            val candidate = Calendar.getInstance().apply {
                timeInMillis = cal.timeInMillis
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val dayOfWeek = candidate.get(Calendar.DAY_OF_WEEK) // Sun=1,Mon=2..Sat=7
            val bitIndex = (dayOfWeek - Calendar.MONDAY + 7) % 7 // Mon=0..Sun=6
            if (!alarm.selectedDaysMask.isDayBitSet(bitIndex)) continue
            if (candidate.timeInMillis > now.timeInMillis) return candidate.timeInMillis
        }
        return null
    }

    private fun Int.isDayBitSet(index: Int) = (this shr index) and 1 != 0
}
