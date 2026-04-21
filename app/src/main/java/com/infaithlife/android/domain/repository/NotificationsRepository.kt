package com.infaithlife.android.domain.repository

import com.infaithlife.android.domain.model.AppNotificationDetail
import com.infaithlife.android.domain.model.NotificationListPage

interface NotificationsRepository {

    suspend fun listNotifications(page: Int, perPage: Int): Result<NotificationListPage>

    suspend fun getNotification(notificationId: String): Result<AppNotificationDetail>

    suspend fun markRead(notificationId: String): Result<Unit>

    suspend fun markAllRead(): Result<Unit>

    suspend fun unreadCount(): Result<Int>
}
