package com.infaithlife.android.data.models

/** Bible translation; maps cleanly from API. */
data class Bible(
    val id: String,
    val shortName: String,
    val fullName: String,
    val languageCode: String = "",
    val sortOrder: Int = 0,
)
