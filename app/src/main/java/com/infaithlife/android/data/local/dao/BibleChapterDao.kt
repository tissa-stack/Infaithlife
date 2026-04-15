package com.infaithlife.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.infaithlife.android.data.local.entity.BibleChapterEntity

@Dao
interface BibleChapterDao {

    @Query("""
        SELECT * FROM bible_chapters
        WHERE bookNumber = :bookNumber AND versionCode = :versionCode
        ORDER BY chapterNumber ASC
    """)
    suspend fun getByBook(bookNumber: Int, versionCode: String): List<BibleChapterEntity>

    @Query("""
        SELECT MIN(cachedAt) FROM bible_chapters
        WHERE bookNumber = :bookNumber AND versionCode = :versionCode
    """)
    suspend fun oldestCachedAt(bookNumber: Int, versionCode: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(chapters: List<BibleChapterEntity>)

    @Query("DELETE FROM bible_chapters WHERE bookNumber = :bookNumber AND versionCode = :versionCode")
    suspend fun deleteByBook(bookNumber: Int, versionCode: String)
}
