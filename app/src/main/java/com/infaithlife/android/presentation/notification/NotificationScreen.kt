package com.infaithlife.android.presentation.notification

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infaithlife.android.R
import com.infaithlife.android.domain.model.AppNotification
import com.infaithlife.android.presentation.common.NetworkErrorState
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.presentation.profile.ShimmerBox
import com.infaithlife.android.ui.theme.InFaithTheme
import kotlinx.coroutines.flow.distinctUntilChanged

private val CardCorner = 16.dp
private val IconBoxCorner = 12.dp
private val IconBoxSize = 44.dp

@DrawableRes
internal fun notificationIconForType(notificationType: String): Int {
    val t = notificationType.lowercase()
    return when {
        "alarm" in t || "blessed" in t || "moment" in t -> R.drawable.ic_noti_alarm
        "daily" in t || "verse" in t || "promise" in t -> R.drawable.ic_noti_daily_verse
        else -> R.drawable.ic_noti_daily_verse
    }
}

@Composable
fun NotificationScreen(
    viewModel: NotificationsViewModel,
    isGuest: Boolean,
    headerUnreadCount: Int,
    onBack: () -> Unit,
    onUnreadCountsChanged: () -> Unit,
    onOpenNotificationDetail: (AppNotification) -> Unit,
    modifier: Modifier = Modifier,
    contentBottomPadding: Dp = 0.dp,
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()

    NotificationContent(
        uiState = ui,
        isGuest = isGuest,
        headerUnreadCount = headerUnreadCount,
        onBack = onBack,
        onMarkAllRead = { viewModel.markAllRead(onUnreadCountsChanged) },
        onRetry = { viewModel.loadInitial() },
        onLoadMore = { viewModel.loadMore() },
        onOpenNotificationDetail = onOpenNotificationDetail,
        modifier = modifier,
        contentBottomPadding = contentBottomPadding
    )
}

@Composable
private fun NotificationContent(
    uiState: NotificationsUiState,
    isGuest: Boolean,
    headerUnreadCount: Int,
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenNotificationDetail: (AppNotification) -> Unit,
    modifier: Modifier = Modifier,
    contentBottomPadding: Dp = 0.dp,
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val background = MaterialTheme.colorScheme.background
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val listState = rememberLazyListState()

    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            if (total <= 0) return@snapshotFlow false
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= total - 2
        }
            .distinctUntilChanged()
            .collect { nearEnd ->
                if (nearEnd) onLoadMore()
            }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = background
    ) {
        when {
            isGuest -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = statusBarsTopPadding)
                ) {
                    NotificationTopBar(
                        onBack = onBack,
                        onMarkAllRead = {},
                        onSurface = onSurface,
                        markAllEnabled = false,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 24.dp, bottom = 24.dp + contentBottomPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.notifications_guest_message),
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = OnboardingInter),
                            color = onSurfaceVariant,
                        )
                    }
                }
            }
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusBarsTopPadding)
            ) {
                NotificationTopBar(
                    onBack = onBack,
                    onMarkAllRead = onMarkAllRead,
                    onSurface = onSurface,
                    markAllEnabled = !uiState.initialLoading && uiState.items.any { !it.isRead },
                    subtitle = notificationSubtitle(headerUnreadCount),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    when {
                        uiState.initialLoading -> {
                            NotificationListShimmer(contentBottomPadding = contentBottomPadding)
                        }
                        uiState.listError != null && uiState.items.isEmpty() -> {
                            NetworkErrorState(
                                onRetry = onRetry,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        top = 24.dp,
                                        bottom = 24.dp + contentBottomPadding,
                                    ),
                            )
                        }
                        uiState.items.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        top = 24.dp,
                                        bottom = 24.dp + contentBottomPadding,
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.notifications_empty),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = OnboardingInter),
                                    color = onSurfaceVariant,
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 8.dp + contentBottomPadding,
                                ),
                                verticalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                if (uiState.listError != null) {
                                    item {
                                        NetworkErrorState(
                                            onRetry = onRetry,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                                items(
                                    items = uiState.items,
                                    key = { it.id },
                                ) { row ->
                                    NotificationCard(
                                        notification = row,
                                        iconRes = notificationIconForType(row.notificationType),
                                        isDark = isDark,
                                        primary = primary,
                                        onSurface = onSurface,
                                        onSurfaceVariant = onSurfaceVariant,
                                        onClick = { onOpenNotificationDetail(row) },
                                    )
                                }
                                if (uiState.loadingMore) {
                                    items(3) {
                                        NotificationRowShimmer()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun notificationSubtitle(headerUnreadCount: Int): String =
    if (headerUnreadCount > 0) {
        stringResource(R.string.notifications_subtitle_unread, headerUnreadCount)
    } else {
        stringResource(R.string.notifications_subtitle)
    }

@Composable
private fun NotificationTopBar(
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onSurface: Color,
    markAllEnabled: Boolean,
    subtitle: String? = null,
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val compactHeader = screenWidthDp < 420
    val titleEndPadding = if (compactHeader) 76.dp else 96.dp
    val titleFontSize = when {
        screenWidthDp < 360 -> 15.sp
        screenWidthDp < 420 -> 16.sp
        else -> 18.sp
    }
    val titleLineHeight = when {
        screenWidthDp < 360 -> 20.sp
        screenWidthDp < 420 -> 22.sp
        else -> 24.sp
    }
    val titleLetterSpacing = if (compactHeader) 0.3.sp else 1.sp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.notifications_back_content_description),
                tint = onSurface,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp, end = titleEndPadding)
                .align(Alignment.TopStart),
            horizontalAlignment = Alignment.Start,
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.notifications_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OnboardingPlayfairDisplay,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = titleLetterSpacing,
                    fontSize = titleFontSize,
                    lineHeight = titleLineHeight,
                ),
                color = onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle ?: stringResource(R.string.notifications_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.Normal
                ),
                color = onSurface,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            text = stringResource(R.string.notifications_mark_all_read),
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.Bold
            ),
            fontSize = 12.sp,
            color = if (markAllEnabled) onSurface else onSurface.copy(alpha = 0.38f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 16.dp)
                .clickable(enabled = markAllEnabled, onClick = onMarkAllRead)
        )
    }
}

@Composable
private fun NotificationCard(
    notification: AppNotification,
    iconRes: Int,
    isDark: Boolean,
    primary: Color,
    onSurface: Color,
    onSurfaceVariant: Color,
    onClick: () -> Unit,
) {
    val unread = !notification.isRead
    val readElevation = if (isDark) 0.dp else 3.dp
    val elevation = if (unread) 0.dp else readElevation

    val cardBg = when {
        unread && isDark -> MaterialTheme.colorScheme.surfaceVariant
        unread && !isDark -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface
    }

    val border = when {
        unread -> BorderStroke(1.dp, primary)
        else -> null
    }

    val iconBoxBg = when {
        isDark -> Color(0xFF2C2C2C)
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(CardCorner),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        border = border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(IconBoxSize)
                    .clip(RoundedCornerShape(IconBoxCorner))
                    .background(iconBoxBg),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    contentScale = ContentScale.Fit
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val title = notification.title.ifBlank { stringResource(R.string.notifications_fallback_title) }
                val body = notification.body.ifBlank { stringResource(R.string.notifications_fallback_body) }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.Bold
                    ),
                    color = onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 15.sp
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 18.sp
                    ),
                    color = onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun NotificationListShimmer(contentBottomPadding: Dp = 0.dp) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 8.dp + contentBottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        repeat(8) {
            NotificationRowShimmer()
        }
    }
}

@Composable
private fun NotificationRowShimmer() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShimmerBox(
            modifier = Modifier.size(IconBoxSize),
            shape = RoundedCornerShape(IconBoxCorner)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(16.dp),
                shape = RoundedCornerShape(4.dp)
            )
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                shape = RoundedCornerShape(4.dp)
            )
        }
    }
}

@Preview(showBackground = true, name = "Notifications — light")
@Composable
private fun NotificationScreenPreviewLight() {
    InFaithTheme(darkTheme = false) {
        Column(Modifier.padding(16.dp)) {
            NotificationRowShimmer()
        }
    }
}

@Preview(showBackground = true, name = "Notifications — dark")
@Composable
private fun NotificationScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        Column(Modifier.padding(16.dp)) {
            NotificationRowShimmer()
        }
    }
}

@Preview(showBackground = true, name = "Notification Screen - Content")
@Composable
private fun NotificationScreenContentPreview() {
    InFaithTheme {
        NotificationContent(
            uiState = NotificationsUiState(
                items = listOf(
                    AppNotification(
                        id = "1",
                        title = "Daily Verse",
                        body = "For God so loved the world that he gave his one and only Son...",
                        notificationType = "daily_verse",
                        isRead = false,
                        createdAt = "2023-10-27T10:00:00Z"
                    ),
                    AppNotification(
                        id = "2",
                        title = "Prayer Reminder",
                        body = "It's time for your morning prayer.",
                        notificationType = "alarm",
                        isRead = true,
                        createdAt = "2023-10-27T08:00:00Z"
                    )
                ),
                hasMore = true
            ),
            isGuest = false,
            headerUnreadCount = 1,
            onBack = {},
            onMarkAllRead = {},
            onRetry = {},
            onLoadMore = {},
            onOpenNotificationDetail = {},
            contentBottomPadding = 0.dp
        )
    }
}

@Preview(showBackground = true, name = "Notification Screen - Guest")
@Composable
private fun NotificationScreenGuestPreview() {
    InFaithTheme {
        NotificationContent(
            uiState = NotificationsUiState(),
            isGuest = true,
            headerUnreadCount = 0,
            onBack = {},
            onMarkAllRead = {},
            onRetry = {},
            onLoadMore = {},
            onOpenNotificationDetail = {},
            contentBottomPadding = 0.dp
        )
    }
}
