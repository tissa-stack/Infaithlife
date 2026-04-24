package com.infaithlife.android.domain.repository

import com.infaithlife.android.domain.model.DailyVerse

interface DailyVerseRepository {
    /** [Result] is failure on transport/parse errors; success with **null** when the API has no verse (e.g. HTTP 404). */
    suspend fun getTodayVerse(languageCode: String): Result<DailyVerse?>

    /**
     * Downloads and caches the audio file for today's verse if it has not been stored locally yet.
     * Runs entirely in the background — callers should launch this in a fire-and-forget coroutine
     * so it never blocks the verse display path.
     */
    suspend fun warmAudioCache(languageCode: String)
}
