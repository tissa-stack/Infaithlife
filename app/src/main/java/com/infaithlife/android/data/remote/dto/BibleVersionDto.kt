package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BibleVersionDto(
    val id: String,
    val code: String,
    val name: String,
    @SerializedName("language_code") val languageCode: String,
    @SerializedName("sort_order") val sortOrder: Int,
)
