package com.infaithlife.android.data.repository

import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.data.remote.dto.FaqItemDto
import com.infaithlife.android.data.remote.dto.SupportTicketCreateRequestDto
import com.infaithlife.android.data.remote.dto.SupportTicketResponseDto
import com.infaithlife.android.domain.repository.SupportRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupportRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
) : SupportRepository {

    override suspend fun getFaqs(category: String?): Result<List<FaqItemDto>> = runCatching {
        api.getFaqs(category = category)
    }

    override suspend fun createSupportTicket(request: SupportTicketCreateRequestDto): Result<SupportTicketResponseDto> =
        runCatching {
            api.createSupportTicket(request)
        }
}
