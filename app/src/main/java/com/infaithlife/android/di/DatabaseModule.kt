package com.infaithlife.android.di

import android.content.Context
import androidx.room.Room
import com.infaithlife.android.data.local.dao.BibleBookDao
import com.infaithlife.android.data.local.dao.BibleChapterDao
import com.infaithlife.android.data.local.dao.BibleChapterDetailDao
import com.infaithlife.android.data.local.dao.BibleLanguageDao
import com.infaithlife.android.data.local.dao.BibleVersionDao
import com.infaithlife.android.data.local.dao.CalendarMonthDao
import com.infaithlife.android.data.local.dao.DailyVerseDao
import com.infaithlife.android.data.local.dao.JournalEntryDao
import com.infaithlife.android.data.local.dao.UserSavedContentDao
import com.infaithlife.android.data.local.db.InFaithDatabase
import com.infaithlife.android.data.local.offline.OfflineBibleDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): InFaithDatabase =
        Room.databaseBuilder(
            context,
            InFaithDatabase::class.java,
            "infaith_db",
        )
            .fallbackToDestructiveMigration()
            .build()

    /** On-device full Bible downloads; not cleared on logout. */
    @Provides
    @Singleton
    fun provideOfflineBibleDatabase(@ApplicationContext context: Context): OfflineBibleDatabase =
        Room.databaseBuilder(
            context,
            OfflineBibleDatabase::class.java,
            "infaith_offline_bible",
        )
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideBibleVersionDao(db: InFaithDatabase): BibleVersionDao = db.bibleVersionDao()

    @Provides
    fun provideBibleLanguageDao(db: InFaithDatabase): BibleLanguageDao = db.bibleLanguageDao()

    @Provides
    fun provideBibleBookDao(db: InFaithDatabase): BibleBookDao = db.bibleBookDao()

    @Provides
    fun provideBibleChapterDao(db: InFaithDatabase): BibleChapterDao = db.bibleChapterDao()

    @Provides
    fun provideBibleChapterDetailDao(db: InFaithDatabase): BibleChapterDetailDao = db.bibleChapterDetailDao()

    @Provides
    fun provideDailyVerseDao(db: InFaithDatabase): DailyVerseDao = db.dailyVerseDao()

    @Provides
    fun provideCalendarMonthDao(db: InFaithDatabase): CalendarMonthDao = db.calendarMonthDao()

    @Provides
    fun provideUserSavedContentDao(db: InFaithDatabase): UserSavedContentDao = db.userSavedContentDao()

    @Provides
    fun provideJournalEntryDao(db: InFaithDatabase): JournalEntryDao = db.journalEntryDao()
}
