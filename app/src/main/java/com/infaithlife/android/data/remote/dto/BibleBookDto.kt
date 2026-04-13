package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Item in `data` for `GET /api/v1/bible/books`. */
data class BibleBookDto(
    val id: String,
    @SerializedName("book_number") val bookNumber: Int = 0,
    val name: String,
    val abbreviation: String? = null,
    val testament: String? = null,
    @SerializedName("chapter_count") val chapterCount: Int? = null,
)
