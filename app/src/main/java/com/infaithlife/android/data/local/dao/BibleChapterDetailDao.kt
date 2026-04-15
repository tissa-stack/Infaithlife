package com.infaithlife.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.infaithlife.android.data.local.entity.BibleChapterDetailEntity

@Dao
interface BibleChapterDetailDao {

    @Query("""
        SELECT * FROM bible_chapter_details
        WHERE versionCode = :versionCode AND bookNumber = :bookNumber AND chapterNumber = :chapterNumber
        LIMIT 1
    """)
    suspend fun get(versionCode: String, bookNumber: Int, chapterNumber: Int): BibleChapterDetailEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(detail: BibleChapterDetailEntity)
}
