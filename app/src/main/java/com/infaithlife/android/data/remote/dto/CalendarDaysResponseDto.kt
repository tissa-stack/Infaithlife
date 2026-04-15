package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Paginated response wrapper for GET /api/v1/calendar. */
data class CalendarDaysResponseDto(
    val success: Boolean?,
    val data: List<CalendarDayDto>?,
    val message: String?,
    val meta: CalendarPageMetaDto?,
)

data class CalendarPageMetaDto(
    val page: Int?,
    @SerializedName("per_page") val perPage: Int?,
    val total: Int?,
    @SerializedName("total_pages") val totalPages: Int?,
)
