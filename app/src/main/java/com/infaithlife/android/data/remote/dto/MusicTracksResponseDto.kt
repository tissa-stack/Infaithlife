package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class MusicTracksResponseDto(
    val success: Boolean?,
    val data: List<MusicTrackDto>?,
    val message: String?,
    val meta: MusicPageMetaDto?,
)

data class MusicPageMetaDto(
    val page: Int?,
    @SerializedName("per_page") val perPage: Int?,
    val total: Int?,
    @SerializedName("total_pages") val totalPages: Int?,
)
