package com.infaithlife.android.data.repository

import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.data.remote.dto.EngagementShareRequestDto
import com.infaithlife.android.data.remote.dto.EngagementViewRequestDto
import com.infaithlife.android.domain.repository.EngagementRepository
import com.infaithlife.android.util.writeLog
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EngagementRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
) : EngagementRepository {

    override suspend fun recordContentView(
        contentType: String,
        contentId: String,
        durationSec: Long,
    ) {
        runCatching {
            api.postEngagementView(
                EngagementViewRequestDto(
                    contentType = contentType,
                    contentId = contentId,
                    durationSec = durationSec,
                ),
            )
        }.onFailure { e ->
            writeLog("EngagementRepository: view failed ($contentType): ${e.message}")
        }
    }

    override suspend fun recordContentShare(
        contentType: String,
        contentId: String,
        channel: String,
    ) {
        runCatching {
            api.postEngagementShare(
                EngagementShareRequestDto(
                    contentType = contentType,
                    contentId = contentId,
                    channel = channel,
                ),
            )
        }.onFailure { e ->
            writeLog("EngagementRepository: share failed ($contentType): ${e.message}")
        }
    }
}
