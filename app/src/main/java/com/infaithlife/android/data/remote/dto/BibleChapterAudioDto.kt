package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BibleChapterAudioDto(
    @SerializedName("chapter_id") val chapterId: String,
    @SerializedName("book_name") val bookName: String,
    @SerializedName("book_number") val bookNumber: Int,
    @SerializedName("chapter_number") val chapterNumber: Int,
    @SerializedName("audio_url") val audioUrl: String,
    @SerializedName("audio_status") val audioStatus: String,
    @SerializedName("audio_duration_ms") val audioDurationMs: Long,
    @SerializedName("verse_timings") val verseTimings: List<BibleVerseTimingDto>? = null,
)

data class BibleVerseTimingDto(
    @SerializedName("verse_number") val verseNumber: Int,
    @SerializedName("start_ms") val startMs: Long,
    @SerializedName("end_ms") val endMs: Long,
)
