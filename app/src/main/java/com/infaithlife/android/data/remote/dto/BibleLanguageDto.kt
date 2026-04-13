package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BibleLanguageDto(
    val id: String,
    val code: String,
    val name: String,
    @SerializedName("native_name") val nativeName: String,
    @SerializedName("has_audio") val hasAudio: Boolean,
)
