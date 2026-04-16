package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class UserPreferencesDto(
    @SerializedName("voice_gender") val voiceGender: String? = null,
    @SerializedName("privacy_data") val privacyData: Boolean? = null,
    @SerializedName("privacy_location") val privacyLocation: Boolean? = null,
    @SerializedName("privacy_marketing") val privacyMarketing: Boolean? = null,
    @SerializedName("language_code") val languageCode: String? = null,
)

