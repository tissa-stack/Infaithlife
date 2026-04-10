package com.infaithlife.android.domain.repository

import com.infaithlife.android.domain.model.InterestTopic

interface InterestsRepository {

    suspend fun getCatalog(): Result<List<InterestTopic>>

    suspend fun getMyInterestSlugs(): Result<Set<String>>

    suspend fun setMyInterests(slugs: List<String>): Result<Unit>
}
