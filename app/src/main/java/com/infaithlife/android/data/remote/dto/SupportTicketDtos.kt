package com.infaithlife.android.data.remote.dto

import com.google.gson.annotations.SerializedName

data class SupportTicketCreateRequestDto(
    val subject: String,
    val message: String,
    val category: String,
    val email: String,
)

data class SupportTicketResponseDto(
    val id: String,
    val subject: String,
    val message: String,
    val category: String,
    val status: String? = null,
    val email: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
)
