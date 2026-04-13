package com.infaithlife.android.data.models

data class BibleLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String = "",
    val hasAudio: Boolean = false,
    val id: String? = null,
)
