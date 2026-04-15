package com.infaithlife.android.data.repository

import com.infaithlife.android.data.local.CacheConfig
import com.infaithlife.android.data.local.dao.CalendarMonthDao
import com.infaithlife.android.data.local.entity.CalendarMonthEntity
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
    private val calendarMonthDao: CalendarMonthDao,
) : CalendarRepository {

    override suspend fun getMonthCalendar(month: Int, year: Int): Result<List<CalendarItemDto>> {
        val cached = calendarMonthDao.get(month, year)
        if (cached != null && isFresh(cached.cachedAt)) {
            return Result.success(cached.items)
        }

        return runCatching {
            val fresh = api.getMonthCalendar(month = month, year = year)
            calendarMonthDao.upsert(
                CalendarMonthEntity(
                    month = month,
                    year = year,
                    items = fresh,
                    cachedAt = System.currentTimeMillis(),
                )
            )
            fresh
        }.let { result ->
            // Graceful offline fallback: serve stale cache when network fails
            if (result.isFailure && cached != null) {
                Result.success(cached.items)
            } else {
                result
            }
        }
    }

    override suspend fun listCalendarDays(
        month: Int,
        year: Int,
        page: Int,
        perPage: Int,
    ): Result<CalendarDaysResponseDto> =
        runCatching { api.listCalendarDays(month = month, year = year, page = page, perPage = perPage) }

    override suspend fun getDayDetail(dayId: String): Result<CalendarDayDto> =
        runCatching { api.getDayDetail(dayId) }

    private fun isFresh(cachedAt: Long): Boolean =
        System.currentTimeMillis() - cachedAt < CacheConfig.CALENDAR_MONTH_TTL_MS
}
