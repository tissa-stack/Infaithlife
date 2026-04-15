package com.infaithlife.android.data.local.entity

import androidx.room.Entity
import com.infaithlife.android.data.remote.dto.CalendarItemDto

/**
 * Cached calendar month grid keyed by `(month, year)`.
 * The full list of [CalendarItemDto] is stored via Gson TypeConverter.
 */
@Entity(
    tableName = "calendar_months",
    primaryKeys = ["month", "year"],
)
data class CalendarMonthEntity(
    val month: Int,
    val year: Int,
    /** Gson-serialised `List<CalendarItemDto>` — handled by [com.infaithlife.android.data.local.Converters]. */
    val items: List<CalendarItemDto>,
    val cachedAt: Long,
)
