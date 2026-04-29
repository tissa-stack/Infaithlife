package com.infaithlife.android.di

import com.infaithlife.android.data.repository.AlarmRepositoryImpl
import com.infaithlife.android.data.repository.FcmRepositoryImpl
import com.infaithlife.android.data.repository.BibleRepositoryImpl
import com.infaithlife.android.data.repository.AuthRepositoryImpl
import com.infaithlife.android.data.repository.CalendarRepositoryImpl
import com.infaithlife.android.data.repository.DailyVerseRepositoryImpl
import com.infaithlife.android.data.repository.EngagementRepositoryImpl
import com.infaithlife.android.data.repository.InFaithRepositoryImpl
import com.infaithlife.android.data.repository.InterestsRepositoryImpl
import com.infaithlife.android.data.repository.LegalContentRepositoryImpl
import com.infaithlife.android.data.repository.JournalRepositoryImpl
import com.infaithlife.android.data.repository.MusicRepositoryImpl
import com.infaithlife.android.data.repository.NotificationsRepositoryImpl
import com.infaithlife.android.data.repository.SessionRepositoryImpl
import com.infaithlife.android.data.repository.SupportRepositoryImpl
import com.infaithlife.android.data.repository.UserProfileRepositoryImpl
import com.infaithlife.android.data.repository.UserPreferencesRepositoryImpl
import com.infaithlife.android.data.repository.UserActivityRepositoryImpl
import com.infaithlife.android.data.repository.UploadRepositoryImpl
import com.infaithlife.android.domain.repository.AlarmRepository
import com.infaithlife.android.domain.repository.FcmRepository
import com.infaithlife.android.domain.repository.BibleRepository
import com.infaithlife.android.domain.repository.AuthRepository
import com.infaithlife.android.domain.repository.CalendarRepository
import com.infaithlife.android.domain.repository.DailyVerseRepository
import com.infaithlife.android.domain.repository.EngagementRepository
import com.infaithlife.android.domain.repository.InFaithRepository
import com.infaithlife.android.domain.repository.InterestsRepository
import com.infaithlife.android.domain.repository.LegalContentRepository
import com.infaithlife.android.domain.repository.JournalRepository
import com.infaithlife.android.domain.repository.MusicRepository
import com.infaithlife.android.domain.repository.NotificationsRepository
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.domain.repository.SupportRepository
import com.infaithlife.android.domain.repository.UserProfileRepository
import com.infaithlife.android.domain.repository.UserPreferencesRepository
import com.infaithlife.android.domain.repository.UserActivityRepository
import com.infaithlife.android.domain.repository.UploadRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindInFaithRepository(impl: InFaithRepositoryImpl): InFaithRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindSessionRepository(impl: SessionRepositoryImpl): SessionRepository

    @Binds
    @Singleton
    abstract fun bindInterestsRepository(impl: InterestsRepositoryImpl): InterestsRepository

    @Binds
    @Singleton
    abstract fun bindUserActivityRepository(impl: UserActivityRepositoryImpl): UserActivityRepository

    @Binds
    @Singleton
    abstract fun bindUserProfileRepository(impl: UserProfileRepositoryImpl): UserProfileRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(impl: UserPreferencesRepositoryImpl): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindUploadRepository(impl: UploadRepositoryImpl): UploadRepository

    @Binds
    @Singleton
    abstract fun bindSupportRepository(impl: SupportRepositoryImpl): SupportRepository

    @Binds
    @Singleton
    abstract fun bindLegalContentRepository(impl: LegalContentRepositoryImpl): LegalContentRepository

    @Binds
    @Singleton
    abstract fun bindJournalRepository(impl: JournalRepositoryImpl): JournalRepository

    @Binds
    @Singleton
    abstract fun bindDailyVerseRepository(impl: DailyVerseRepositoryImpl): DailyVerseRepository

    @Binds
    @Singleton
    abstract fun bindEngagementRepository(impl: EngagementRepositoryImpl): EngagementRepository

    @Binds
    @Singleton
    abstract fun bindBibleRepository(impl: BibleRepositoryImpl): BibleRepository

    @Binds
    @Singleton
    abstract fun bindCalendarRepository(impl: CalendarRepositoryImpl): CalendarRepository

    @Binds
    @Singleton
    abstract fun bindMusicRepository(impl: MusicRepositoryImpl): MusicRepository

    @Binds
    @Singleton
    abstract fun bindAlarmRepository(impl: AlarmRepositoryImpl): AlarmRepository

    @Binds
    @Singleton
    abstract fun bindNotificationsRepository(impl: NotificationsRepositoryImpl): NotificationsRepository

    @Binds
    @Singleton
    abstract fun bindFcmRepository(impl: FcmRepositoryImpl): FcmRepository
}

