package com.infaithlife.android.data.remote.api

import com.infaithlife.android.data.remote.dto.CalendarDayDto
import com.infaithlife.android.data.remote.dto.CalendarDaysResponseDto
import com.infaithlife.android.data.remote.dto.CalendarItemDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface CalendarApiService {

    /** Returns all calendar items (holidays + church events) for the given month. */
    @GET("api/v1/calendar/month")
    suspend fun getMonthCalendar(
        @Query("month") month: Int,
        @Query("year") year: Int,
    ): List<CalendarItemDto>

    /** Returns a paginated list of calendar holidays. */
    @GET("api/v1/calendar")
    suspend fun listCalendarDays(
        @Query("month") month: Int? = null,
        @Query("year") year: Int? = null,
        @Query("from_date") fromDate: String? = null,
        @Query("to_date") toDate: String? = null,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 50,
    ): CalendarDaysResponseDto

    /** Returns the detail of a single calendar holiday by ID. */
    @GET("api/v1/calendar/{day_id}")
    suspend fun getDayDetail(
        @Path("day_id") dayId: String,
    ): CalendarDayDto
}
