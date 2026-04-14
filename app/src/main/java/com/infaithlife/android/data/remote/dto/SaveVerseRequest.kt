package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class SaveVerseRequest(
    @SerializedName("note") val note: String,
)
