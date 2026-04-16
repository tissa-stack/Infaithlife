package com.infaithlife.android.domain.repository

import com.infaithlife.android.data.remote.dto.UpdateMyProfileRequestDto
import com.infaithlife.android.data.remote.dto.UserProfileResponseDto

interface UserProfileRepository {
    suspend fun getMyProfile(): Result<UserProfileResponseDto>

    suspend fun updateMyProfile(request: UpdateMyProfileRequestDto): Result<UserProfileResponseDto>
}

