package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Verse audio payload; OpenAPI may only show a generic object — we map common field names.
 */
data class BibleVerseAudioDto(
    @SerializedName("audio_url") val audioUrl: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("media_url") val mediaUrl: String? = null,
    @SerializedName("audio_uri") val audioUri: String? = null,
    @SerializedName("audio_duration_ms") val audioDurationMs: Long? = null,
    @SerializedName("duration_ms") val durationMs: Long? = null,
) {
    fun resolvedUrl(): String? =
        listOf(audioUrl, url, mediaUrl, audioUri)
            .firstOrNull { !it.isNullOrBlank() }
            ?.trim()

    fun resolvedDurationMs(): Long =
        (audioDurationMs ?: durationMs ?: 0L).coerceAtLeast(0L)
}
