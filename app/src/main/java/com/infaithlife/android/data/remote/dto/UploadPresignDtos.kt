package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class UploadPresignRequestDto(
    val purpose: String,
    val filename: String,
    @SerializedName("content_type") val contentType: String,
)

data class UploadPresignResponseDto(
    @SerializedName("upload_url") val uploadUrl: String,
    @SerializedName("temp_key") val tempKey: String,
    @SerializedName("file_url") val fileUrl: String,
)

