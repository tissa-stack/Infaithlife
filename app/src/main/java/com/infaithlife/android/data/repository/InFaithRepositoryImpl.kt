package com.infaithlife.android.data.repository

import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.domain.repository.InFaithRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InFaithRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
) : InFaithRepository {

    override suspend fun checkConnectivity(): Result<Unit> = runCatching {
        api.getRoot().close()
    }
}
