package com.infaithlife.android.domain.model

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val notificationType: String,
    val isRead: Boolean,
    val createdAt: String?,
)

data class AppNotificationDetail(
    val id: String,
    val title: String,
    val body: String,
    val notificationType: String,
    val priority: String?,
    val sendType: String?,
    val isRead: Boolean,
    val createdAt: String?,
    /** Serialized JSON for optional display when non-null/non-blank. */
    val dataPayloadJson: String?,
)

data class NotificationListPage(
    val items: List<AppNotification>,
    val page: Int,
    val perPage: Int,
    val total: Int,
    val totalPages: Int,
)
