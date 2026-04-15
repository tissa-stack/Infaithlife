package com.infaithlife.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.infaithlife.android.data.local.entity.BibleLanguageEntity

@Dao
interface BibleLanguageDao {

    @Query("SELECT * FROM bible_languages ORDER BY name ASC")
    suspend fun getAll(): List<BibleLanguageEntity>

    @Query("SELECT MIN(cachedAt) FROM bible_languages")
    suspend fun oldestCachedAt(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(languages: List<BibleLanguageEntity>)

    @Query("DELETE FROM bible_languages")
    suspend fun deleteAll()
}
