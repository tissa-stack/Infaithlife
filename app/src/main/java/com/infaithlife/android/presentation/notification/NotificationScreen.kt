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
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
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
                if (nearEnd) viewModel.loadMore()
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
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = statusBarsTopPadding,
                        )
                ) {
                    NotificationTopBar(
                        onBack = onBack,
                        onMarkAllRead = {},
                        onSurface = onSurface,
                        markAllEnabled = false,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = 24.dp,
                                end = 24.dp,
                                top = 24.dp,
                                bottom = 24.dp + contentBottomPadding,
                            ),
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
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = statusBarsTopPadding,
                    )
            ) {
                NotificationTopBar(
                    onBack = onBack,
                    onMarkAllRead = { viewModel.markAllRead(onUnreadCountsChanged) },
                    onSurface = onSurface,
                    markAllEnabled = !ui.initialLoading && ui.items.any { !it.isRead },
                    subtitle = notificationSubtitle(headerUnreadCount),
                )
                Spacer(modifier = Modifier.height(12.dp))
                when {
                    ui.initialLoading -> {
                        NotificationListShimmer(contentBottomPadding = contentBottomPadding)
                    }
                    ui.listError != null && ui.items.isEmpty() -> {
                        NetworkErrorState(
                            onRetry = { viewModel.loadInitial() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 24.dp,
                                    bottom = 24.dp + contentBottomPadding,
                                ),
                        )
                    }
                    ui.items.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 24.dp,
                                    end = 24.dp,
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
                            if (ui.listError != null) {
                                item {
                                    NetworkErrorState(
                                        onRetry = { viewModel.loadInitial() },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            items(
                                items = ui.items,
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
                            if (ui.loadingMore) {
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 10.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.notifications_back_content_description),
                tint = onSurface,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = 56.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.notifications_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OnboardingPlayfairDisplay,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                ),
                color = onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle ?: stringResource(R.string.notifications_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.Normal
                ),
                color = onSurface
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
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp)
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
