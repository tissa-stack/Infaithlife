package com.infaithlife.android.data.repository

import com.infaithlife.android.data.remote.api.CalendarApiService
import com.infaithlife.android.data.remote.dto.CalendarDayDto
import com.infaithlife.android.data.remote.dto.CalendarDaysResponseDto
import com.infaithlife.android.data.remote.dto.CalendarItemDto
import com.infaithlife.android.domain.repository.CalendarRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarRepositoryImpl @Inject constructor(
    private val api: CalendarApiService,
) : CalendarRepository {

    override suspend fun getMonthCalendar(month: Int, year: Int): Result<List<CalendarItemDto>> =
        runCatching { api.getMonthCalendar(month = month, year = year) }

    override suspend fun listCalendarDays(month: Int, year: Int, page: Int, perPage: Int): Result<CalendarDaysResponseDto> =
        runCatching { api.listCalendarDays(month = month, year = year, page = page, perPage = perPage) }

    override suspend fun getDayDetail(dayId: String): Result<CalendarDayDto> =
        runCatching { api.getDayDetail(dayId) }
}
