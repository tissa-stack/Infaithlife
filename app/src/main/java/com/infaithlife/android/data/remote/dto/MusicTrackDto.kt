package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class MusicTrackDto(
    val id: String?,
    val title: String?,
    val artist: String?,
    val album: String?,
    val description: String?,
    @SerializedName("duration_sec") val durationSec: Int?,
    @SerializedName("file_url") val fileUrl: String?,
    @SerializedName("cover_image_url") val coverImageUrl: String?,
    @SerializedName("category_id") val categoryId: String?,
    @SerializedName("genre_name") val genreName: String?,
    val language: String?,
    val status: String?,
    @SerializedName("play_count") val playCount: Int?,
    val tags: List<String>?,
    val source: String?,
    @SerializedName("allow_in_alarms") val allowInAlarms: Boolean?,
    @SerializedName("allow_in_notifications") val allowInNotifications: Boolean?,
    @SerializedName("created_at") val createdAt: String?,
    @SerializedName("updated_at") val updatedAt: String?,
)
