package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class UserActivityResponseDto(
    @SerializedName("days_active") val daysActive: Int = 0,
    @SerializedName("current_streak") val currentStreak: Int = 0,
    @SerializedName("total_verses_read") val totalVersesRead: Int = 0,
    @SerializedName("total_chapters_read") val totalChaptersRead: Int = 0,
    @SerializedName("total_time_spent_sec") val totalTimeSpentSec: Long = 0L,
    @SerializedName("total_content_views") val totalContentViews: Int = 0,
)

