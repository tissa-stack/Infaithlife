package com.infaithlife.android.data.repository

import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.data.remote.dto.UserInterestsRequestDto
import com.infaithlife.android.domain.model.InterestTopic
import com.infaithlife.android.domain.repository.InterestsRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InterestsRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
) : InterestsRepository {

    override suspend fun getCatalog(): Result<List<InterestTopic>> = runCatching {
        api.getInterestCatalog().map { InterestTopic(slug = it.slug, name = it.name) }
    }

    override suspend fun getMyInterestSlugs(): Result<Set<String>> = runCatching {
        api.getMyInterests().map { it.interestSlug }.toSet()
    }

    override suspend fun setMyInterests(slugs: List<String>): Result<Unit> = runCatching {
        api.setMyInterests(UserInterestsRequestDto(interests = slugs))
        Unit
    }
}
