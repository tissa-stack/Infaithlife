package com.infaithlife.android.data.local

/** Centralised TTL constants (milliseconds) used across all cached repositories. */
object CacheConfig {
    /** Bible catalogue data changes very infrequently — 7-day TTL. */
    const val BIBLE_VERSIONS_TTL_MS: Long = 7 * 24 * 60 * 60 * 1_000L
    const val BIBLE_LANGUAGES_TTL_MS: Long = 7 * 24 * 60 * 60 * 1_000L
    const val BIBLE_BOOKS_TTL_MS: Long = 7 * 24 * 60 * 60 * 1_000L
    const val BIBLE_CHAPTERS_TTL_MS: Long = 7 * 24 * 60 * 60 * 1_000L

    /** Scripture text is immutable once published — 30-day TTL. */
    const val BIBLE_CHAPTER_DETAIL_TTL_MS: Long = 30L * 24 * 60 * 60 * 1_000L

    /** One entry per calendar date; freshness is checked by date equality, not a time window. */
    const val DAILY_VERSE_TTL_MS: Long = 0L

    /** Calendar month data: 1-hour TTL (events can be added by church admins). */
    const val CALENDAR_MONTH_TTL_MS: Long = 60 * 60 * 1_000L
}
