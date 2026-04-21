package com.infaithlife.android.domain.repository

/**
 * Records user engagement for profile activity / analytics.
 */
interface EngagementRepository {

    suspend fun recordContentView(
        contentType: String,
        contentId: String,
        durationSec: Long,
    )

    suspend fun recordContentShare(
        contentType: String,
        contentId: String,
        channel: String,
    )

    companion object {
        const val CONTENT_TYPE_BIBLE_CHAPTER = "bible_chapter"
        const val CONTENT_TYPE_BIBLE_VERSE = "bible_verse"
        const val CONTENT_TYPE_DAILY_VERSE = "daily_verse"
        /** Generic Android share sheet / chooser. */
        const val SHARE_CHANNEL_SYSTEM = "system"
    }
}
