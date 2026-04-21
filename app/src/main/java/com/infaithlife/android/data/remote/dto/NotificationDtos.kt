package com.infaithlife.android.data.remote.dto

import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

data class NotificationsListResponseDto(
    val success: Boolean? = null,
    val data: List<NotificationDto>? = null,
    val message: String? = null,
    val meta: NotificationsMetaDto? = null,
)

data class NotificationsMetaDto(
    val page: Int? = null,
    @SerializedName("per_page") val perPage: Int? = null,
    val total: Int? = null,
    @SerializedName("total_pages") val totalPages: Int? = null,
)

data class NotificationDto(
    val id: String,
    val title: String? = null,
    val body: String? = null,
    @SerializedName("notification_type") val notificationType: String? = null,
    @SerializedName("data_payload") val dataPayload: JsonObject? = null,
    val priority: String? = null,
    @SerializedName("send_type") val sendType: String? = null,
    @SerializedName("is_read") val isRead: Boolean? = null,
    @SerializedName("created_at") val createdAt: String? = null,
)

data class UnreadNotificationCountDto(
    @SerializedName("unread_count") val unreadCount: Int? = null,
)

data class NotificationPatchResponseDto(
    val success: Boolean? = null,
    val message: String? = null,
)
