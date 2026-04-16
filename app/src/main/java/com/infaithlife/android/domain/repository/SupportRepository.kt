package com.infaithlife.android.domain.repository

import com.infaithlife.android.data.remote.dto.FaqItemDto
import com.infaithlife.android.data.remote.dto.SupportTicketCreateRequestDto
import com.infaithlife.android.data.remote.dto.SupportTicketResponseDto

interface SupportRepository {
    suspend fun getFaqs(category: String? = null): Result<List<FaqItemDto>>

    suspend fun createSupportTicket(request: SupportTicketCreateRequestDto): Result<SupportTicketResponseDto>
}
