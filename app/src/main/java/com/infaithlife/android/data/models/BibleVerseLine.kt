package com.infaithlife.android.data.models

/** Single verse line inside a loaded chapter. */
data class BibleVerseLine(
    val id: String,
    val number: Int,
    val text: String,
    val audioUrl: String?,
    val audioStatus: String?,
)
