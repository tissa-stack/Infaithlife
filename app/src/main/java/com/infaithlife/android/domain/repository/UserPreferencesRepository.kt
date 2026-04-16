package com.infaithlife.android.domain.repository

import com.infaithlife.android.data.remote.dto.UpdateMyPreferencesRequestDto
import com.infaithlife.android.data.remote.dto.UserPreferencesDto

interface UserPreferencesRepository {
    suspend fun getMyPreferences(): Result<UserPreferencesDto>
    suspend fun updateMyPreferences(request: UpdateMyPreferencesRequestDto): Result<UserPreferencesDto>
}

