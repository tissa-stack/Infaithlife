package com.infaithlife.android.domain.repository

import com.infaithlife.android.domain.model.DailyVerse

interface DailyVerseRepository {
    /** [Result] is failure on transport/parse errors; success with **null** when the API has no verse (e.g. HTTP 404). */
    suspend fun getTodayVerse(languageCode: String): Result<DailyVerse?>
}
