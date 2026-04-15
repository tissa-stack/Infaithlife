package com.infaithlife.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.infaithlife.android.data.local.entity.BibleVersionEntity

@Dao
interface BibleVersionDao {

    @Query("SELECT * FROM bible_versions ORDER BY sortOrder ASC")
    suspend fun getAll(): List<BibleVersionEntity>

    /** Returns the oldest [cachedAt] timestamp — used to check if the full list is still fresh. */
    @Query("SELECT MIN(cachedAt) FROM bible_versions")
    suspend fun oldestCachedAt(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(versions: List<BibleVersionEntity>)

    @Query("DELETE FROM bible_versions")
    suspend fun deleteAll()
}
