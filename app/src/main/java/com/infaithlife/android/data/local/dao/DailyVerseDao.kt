package com.infaithlife.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.infaithlife.android.data.local.entity.DailyVerseEntity

@Dao
interface DailyVerseDao {

    @Query("""
        SELECT * FROM daily_verses
        WHERE scheduledDate = :date AND languageCode = :languageCode
        LIMIT 1
    """)
    suspend fun getForDate(date: String, languageCode: String): DailyVerseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailyVerseEntity)

    /** Prune entries older than 7 days to keep the table small. */
    @Query("DELETE FROM daily_verses WHERE cachedAt < :threshold")
    suspend fun deleteOlderThan(threshold: Long)
}
