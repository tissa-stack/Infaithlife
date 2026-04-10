package com.infaithlife.android.di

import android.content.Context
import com.infaithlife.android.R
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AuthConfigModule {

    const val GOOGLE_WEB_CLIENT_ID = "google_web_client_id"

    @Provides
    @Singleton
    @Named(GOOGLE_WEB_CLIENT_ID)
    fun provideGoogleWebClientId(@ApplicationContext context: Context): String =
        context.getString(R.string.default_web_client_id)
}
