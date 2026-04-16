package com.infaithlife.android.data.repository

import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.domain.model.UserActivityStats
import com.infaithlife.android.domain.repository.UserActivityRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserActivityRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
) : UserActivityRepository {

    override suspend fun getMyActivityStats(): Result<UserActivityStats> = runCatching {
        api.getMyActivity().let { dto ->
            UserActivityStats(
                daysActive = dto.daysActive,
                totalVersesRead = dto.totalVersesRead,
            )
        }
    }
}

