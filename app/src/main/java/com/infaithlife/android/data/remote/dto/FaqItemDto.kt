package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class FaqItemDto(
    val id: String,
    val question: String,
    val answer: String,
    val category: String? = null,
    @SerializedName("sort_order") val sortOrder: Int? = null,
)
