package com.infaithlife.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.infaithlife.android.data.local.entity.BibleBookEntity

@Dao
interface BibleBookDao {

    @Query("SELECT * FROM bible_books WHERE versionCode = :versionCode ORDER BY bookNumber ASC")
    suspend fun getByVersion(versionCode: String): List<BibleBookEntity>

    @Query("SELECT MIN(cachedAt) FROM bible_books WHERE versionCode = :versionCode")
    suspend fun oldestCachedAt(versionCode: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(books: List<BibleBookEntity>)

    @Query("DELETE FROM bible_books WHERE versionCode = :versionCode")
    suspend fun deleteByVersion(versionCode: String)
}
