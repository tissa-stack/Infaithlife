package com.infaithlife.android.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.infaithlife.android.data.local.Converters
import com.infaithlife.android.data.local.dao.BibleBookDao
import com.infaithlife.android.data.local.dao.BibleChapterDao
import com.infaithlife.android.data.local.dao.BibleChapterDetailDao
import com.infaithlife.android.data.local.dao.BibleLanguageDao
import com.infaithlife.android.data.local.dao.BibleVersionDao
import com.infaithlife.android.data.local.dao.CalendarMonthDao
import com.infaithlife.android.data.local.dao.DailyVerseDao
import com.infaithlife.android.data.local.dao.JournalEntryDao
import com.infaithlife.android.data.local.dao.UserSavedContentDao
import com.infaithlife.android.data.local.entity.BibleBookEntity
import com.infaithlife.android.data.local.entity.BibleChapterDetailEntity
import com.infaithlife.android.data.local.entity.BibleChapterEntity
import com.infaithlife.android.data.local.entity.BibleLanguageEntity
import com.infaithlife.android.data.local.entity.BibleVersionEntity
import com.infaithlife.android.data.local.entity.CalendarMonthEntity
import com.infaithlife.android.data.local.entity.DailyVerseEntity
import com.infaithlife.android.data.local.entity.JournalEntryEntity
import com.infaithlife.android.data.local.entity.UserCollectionSummaryEntity
import com.infaithlife.android.data.local.entity.UserSavedContentMetaEntity
import com.infaithlife.android.data.local.entity.UserSavedVerseEntity

@Database(
    entities = [
        BibleVersionEntity::class,
        BibleLanguageEntity::class,
        BibleBookEntity::class,
        BibleChapterEntity::class,
        BibleChapterDetailEntity::class,
        DailyVerseEntity::class,
        CalendarMonthEntity::class,
        UserSavedVerseEntity::class,
        UserCollectionSummaryEntity::class,
        UserSavedContentMetaEntity::class,
        JournalEntryEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class InFaithDatabase : RoomDatabase() {
    abstract fun bibleVersionDao(): BibleVersionDao
    abstract fun bibleLanguageDao(): BibleLanguageDao
    abstract fun bibleBookDao(): BibleBookDao
    abstract fun bibleChapterDao(): BibleChapterDao
    abstract fun bibleChapterDetailDao(): BibleChapterDetailDao
    abstract fun dailyVerseDao(): DailyVerseDao
    abstract fun calendarMonthDao(): CalendarMonthDao
    abstract fun userSavedContentDao(): UserSavedContentDao
    abstract fun journalEntryDao(): JournalEntryDao
}
