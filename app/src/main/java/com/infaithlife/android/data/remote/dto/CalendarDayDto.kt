package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

/** One entry from GET /api/v1/calendar (holidays list) or GET /api/v1/calendar/{day_id}. */
data class CalendarDayDto(
    val id: String?,
    val date: String?,
    val title: String?,
    val description: String?,
    @SerializedName("event_type") val eventType: String?,
    @SerializedName("is_recurring") val isRecurring: Boolean?,
    @SerializedName("created_at") val createdAt: String?,
    @SerializedName("updated_at") val updatedAt: String?,
)
