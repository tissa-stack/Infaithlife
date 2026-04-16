package com.infaithlife.android.data.repository

import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.data.remote.dto.UpdateMyPreferencesRequestDto
import com.infaithlife.android.data.remote.dto.UserPreferencesDto
import com.infaithlife.android.domain.repository.UserPreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
) : UserPreferencesRepository {
    override suspend fun getMyPreferences(): Result<UserPreferencesDto> = runCatching {
        api.getMyPreferences()
    }

    override suspend fun updateMyPreferences(
        request: UpdateMyPreferencesRequestDto,
    ): Result<UserPreferencesDto> = runCatching {
        api.updateMyPreferences(request)
    }
}

