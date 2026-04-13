package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BibleBooksListResponseDto(
    val success: Boolean? = null,
    val data: List<BibleBookDto>? = null,
    val message: String? = null,
    val meta: BibleBooksMetaDto? = null,
)

data class BibleBooksMetaDto(
    val page: Int = 1,
    @SerializedName("per_page") val perPage: Int = 0,
    val total: Int = 0,
    @SerializedName("total_pages") val totalPages: Int = 1,
)
