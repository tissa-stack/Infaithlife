package com.infaithlife.android.di

import com.infaithlife.android.data.repository.AlarmRepositoryImpl
import com.infaithlife.android.data.repository.BibleRepositoryImpl
import com.infaithlife.android.data.repository.AuthRepositoryImpl
import com.infaithlife.android.data.repository.CalendarRepositoryImpl
import com.infaithlife.android.data.repository.DailyVerseRepositoryImpl
import com.infaithlife.android.data.repository.InFaithRepositoryImpl
import com.infaithlife.android.data.repository.InterestsRepositoryImpl
import com.infaithlife.android.data.repository.MusicRepositoryImpl
import com.infaithlife.android.data.repository.SessionRepositoryImpl
import com.infaithlife.android.domain.repository.AlarmRepository
import com.infaithlife.android.domain.repository.BibleRepository
import com.infaithlife.android.domain.repository.AuthRepository
import com.infaithlife.android.domain.repository.CalendarRepository
import com.infaithlife.android.domain.repository.DailyVerseRepository
import com.infaithlife.android.domain.repository.InFaithRepository
import com.infaithlife.android.domain.repository.InterestsRepository
import com.infaithlife.android.domain.repository.MusicRepository
import com.infaithlife.android.domain.repository.SessionRepository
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
    abstract fun bindDailyVerseRepository(impl: DailyVerseRepositoryImpl): DailyVerseRepository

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
}
