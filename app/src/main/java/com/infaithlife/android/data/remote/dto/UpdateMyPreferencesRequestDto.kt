package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class UpdateMyPreferencesRequestDto(
    @SerializedName("voice_gender") val voiceGender: String,
    @SerializedName("privacy_data") val privacyData: Boolean,
    @SerializedName("privacy_location") val privacyLocation: Boolean,
    @SerializedName("privacy_marketing") val privacyMarketing: Boolean,
    @SerializedName("language_code") val languageCode: String,
)

