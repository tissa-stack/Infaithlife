package com.infaithlife.android.data.models

/** Full audio payload for a chapter (from chapter audio API). */
data class BibleChapterAudio(
    val chapterId: String,
    val bookName: String,
    val bookNumber: Int,
    val chapterNumber: Int,
    val audioUrl: String,
    val audioStatus: String,
    val audioDurationMs: Long,
    val verseTimings: List<BibleVerseTiming>,
)

/** Maps a verse number to its start/end position in the chapter audio. */
data class BibleVerseTiming(
    val verseNumber: Int,
    val startMs: Long,
    val endMs: Long,
)
