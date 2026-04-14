package com.infaithlife.android.presentation.bible.components

/** Navigation within the Bible reading hub (books → chapters → verses). */
enum class BibleUiMode {
    BOOKS,
    CHAPTERS,
    VERSE_OVERVIEW
}

data class BibleBookUi(
    val index: Int,
    val title: String,
    val id: String = "",
    val chapterCount: Int = 1,
)

data class BibleChapterUi(
    val index: Int,
    val id: String = "",
    val verseCount: Int = 0,
)

data class VerseUi(
    val id: String,
    val number: Int,
    val text: String,
)

fun formatClockMs(ms: Long): String {
    val totalSec = (ms / 1000L).toInt().coerceAtLeast(0)
    val m = totalSec / 60
    val s = totalSec % 60
    return "%02d:%02d".format(m, s)
}

fun formatRemainingShort(ms: Long): String {
    val totalSec = (ms / 1000L).toInt().coerceAtLeast(0)
    val m = totalSec / 60
    val s = totalSec % 60
    return if (m > 0) "${m}m ${s}s" else "${s}s"
}
