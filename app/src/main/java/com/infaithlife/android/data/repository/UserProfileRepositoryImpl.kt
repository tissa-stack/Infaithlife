package com.infaithlife.android.data.repository

import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.data.remote.dto.UpdateMyProfileRequestDto
import com.infaithlife.android.data.remote.dto.UserProfileResponseDto
import com.infaithlife.android.domain.repository.UserProfileRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserProfileRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
) : UserProfileRepository {

    override suspend fun getMyProfile(): Result<UserProfileResponseDto> = runCatching {
        api.getMyProfile()
    }

    override suspend fun updateMyProfile(
        request: UpdateMyProfileRequestDto,
    ): Result<UserProfileResponseDto> = runCatching {
        api.updateMyProfile(request)
    }
}

