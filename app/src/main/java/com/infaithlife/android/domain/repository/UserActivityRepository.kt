package com.infaithlife.android.domain.repository

import com.infaithlife.android.domain.model.UserActivityStats

interface UserActivityRepository {
    suspend fun getMyActivityStats(): Result<UserActivityStats>
}

