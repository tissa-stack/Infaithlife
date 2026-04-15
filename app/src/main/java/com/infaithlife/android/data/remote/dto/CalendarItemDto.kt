package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

/** One entry returned by GET /api/v1/calendar/month (holidays + church events combined). */
data class CalendarItemDto(
    val id: String?,
    val title: String?,
    val description: String?,
    val date: String?,
    @SerializedName("start_time") val startTime: String?,
    @SerializedName("end_time") val endTime: String?,
    @SerializedName("event_type") val eventType: String?,
    @SerializedName("item_type") val itemType: String?,
    val location: String?,
    val organizer: String?,
    @SerializedName("church_id") val churchId: String?,
    @SerializedName("is_recurring") val isRecurring: Boolean?,
)
