package com.infaithlife.android.data.repository

import com.google.gson.Gson
import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.data.remote.dto.NotificationDto
import com.infaithlife.android.domain.model.AppNotification
import com.infaithlife.android.domain.model.AppNotificationDetail
import com.infaithlife.android.domain.model.NotificationListPage
import com.infaithlife.android.domain.repository.NotificationsRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationsRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
    private val gson: Gson,
) : NotificationsRepository {

    override suspend fun listNotifications(page: Int, perPage: Int): Result<NotificationListPage> =
        runCatching {
            val res = api.listNotifications(page = page, perPage = perPage)
            val items = res.data.orEmpty().map { it.toDomain() }
            val meta = res.meta
            val per = meta?.perPage ?: perPage
            val inferredTotalPages = meta?.totalPages?.takeIf { it > 0 }
                ?: if (items.size < per) page else page + 1
            NotificationListPage(
                items = items,
                page = meta?.page ?: page,
                perPage = per,
                total = meta?.total
                    ?: ((page - 1) * per + items.size).coerceAtLeast(items.size),
                totalPages = inferredTotalPages.coerceAtLeast(1),
            )
        }

    override suspend fun getNotification(notificationId: String): Result<AppNotificationDetail> =
        runCatching {
            api.getNotification(notificationId).toDetail(gson)
        }

    override suspend fun markRead(notificationId: String): Result<Unit> = runCatching {
        api.markNotificationRead(notificationId)
        Unit
    }

    override suspend fun markAllRead(): Result<Unit> = runCatching {
        api.markAllNotificationsRead()
        Unit
    }

    override suspend fun unreadCount(): Result<Int> = runCatching {
        api.getUnreadNotificationCount().unreadCount ?: 0
    }

    private fun NotificationDto.toDomain(): AppNotification =
        AppNotification(
            id = id,
            title = title.orEmpty(),
            body = body.orEmpty(),
            notificationType = notificationType.orEmpty(),
            isRead = isRead == true,
            createdAt = createdAt,
        )

    private fun NotificationDto.toDetail(gson: Gson): AppNotificationDetail {
        val rawJson = dataPayload?.let { gson.toJson(it) }
        val payload =
            rawJson?.takeIf { it.isNotBlank() && it != "{}" && it != "null" }
        return AppNotificationDetail(
            id = id,
            title = title.orEmpty(),
            body = body.orEmpty(),
            notificationType = notificationType.orEmpty(),
            priority = priority?.takeIf { it.isNotBlank() },
            sendType = sendType?.takeIf { it.isNotBlank() },
            isRead = isRead == true,
            createdAt = createdAt,
            dataPayloadJson = payload,
        )
    }
}
