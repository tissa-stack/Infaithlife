package com.infaithlife.android.domain.repository

import com.infaithlife.android.data.remote.dto.CalendarDayDto
import com.infaithlife.android.data.remote.dto.CalendarDaysResponseDto
import com.infaithlife.android.data.remote.dto.CalendarItemDto

interface CalendarRepository {

    /** All calendar items (holidays + church events) for a given month/year. Month is 1-based. */
    suspend fun getMonthCalendar(month: Int, year: Int): Result<List<CalendarItemDto>>

    /** Paginated holiday list. Month is 1-based. */
    suspend fun listCalendarDays(month: Int, year: Int, page: Int = 1, perPage: Int = 50): Result<CalendarDaysResponseDto>

    /** Single holiday detail by UUID. */
    suspend fun getDayDetail(dayId: String): Result<CalendarDayDto>

    /** Prefetch previous, current, and next month into Room for offline calendar. Errors ignored. */
    suspend fun prefetchSurroundingMonths()
}
