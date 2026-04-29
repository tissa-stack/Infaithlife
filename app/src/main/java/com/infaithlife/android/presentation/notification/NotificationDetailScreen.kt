package com.infaithlife.android.presentation.notification

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infaithlife.android.R
import com.infaithlife.android.domain.model.AppNotificationDetail
import com.infaithlife.android.presentation.common.NetworkErrorState
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.presentation.profile.ShimmerBox
import com.infaithlife.android.ui.theme.InFaithTheme

private val CardCorner = 16.dp
private val IconBoxCorner = 12.dp
private val IconBoxSize = 52.dp

@Composable
fun NotificationDetailScreen(
    notificationId: String,
    viewModel: NotificationDetailViewModel,
    onBack: () -> Unit,
    onUnreadCountsChanged: () -> Unit,
    onMarkedRead: (String) -> Unit,
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(notificationId) {
        viewModel.load(notificationId, onUnreadCountsChanged, onMarkedRead)
    }

    NotificationDetailScreenContent(
        ui = ui,
        onBack = onBack,
        onRetry = {
            viewModel.load(notificationId, onUnreadCountsChanged, onMarkedRead)
        },
        contentBottomPadding = contentBottomPadding,
        modifier = modifier
    )
}

@Composable
private fun NotificationDetailScreenContent(
    ui: NotificationDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val background = MaterialTheme.colorScheme.background
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primary = MaterialTheme.colorScheme.primary
    val isDark = isSystemInDarkTheme()

    Surface(modifier = modifier.fillMaxSize(), color = background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = statusBarsTopPadding,
                )
        ) {
            NotificationDetailTopBar(onBack = onBack, onSurface = onSurface)
            when {
                ui.loading -> NotificationDetailShimmer(contentBottomPadding = contentBottomPadding)
                ui.error != null && ui.notification == null -> {
                    NetworkErrorState(
                        onRetry = onRetry,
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
                ui.notification != null -> {
                    NotificationDetailContent(
                        detail = ui.notification,
                        primary = primary,
                        onSurface = onSurface,
                        onSurfaceVariant = onSurfaceVariant,
                        isDark = isDark,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 8.dp + contentBottomPadding,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationDetailTopBar(
    onBack: () -> Unit,
    onSurface: Color,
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
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = stringResource(R.string.notification_detail_title),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = OnboardingPlayfairDisplay,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
            ),
            color = onSurface,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 48.dp),
        )
    }
}

@Composable
private fun NotificationDetailContent(
    detail: AppNotificationDetail,
    primary: Color,
    onSurface: Color,
    onSurfaceVariant: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val iconRes = notificationIconForType(detail.notificationType)
    val iconBoxBg = when {
        isDark -> Color(0xFF2C2C2C)
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    }
    val cardBg = MaterialTheme.colorScheme.surface
    val elevation = if (isDark) 0.dp else 2.dp

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(CardCorner),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(IconBoxSize)
                            .clip(RoundedCornerShape(IconBoxCorner))
                            .background(iconBoxBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            modifier = Modifier.size(26.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        val title = detail.title.ifBlank {
                            stringResource(R.string.notifications_fallback_title)
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = OnboardingInter,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = onSurface,
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                        )
                        if (!detail.isRead) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.notification_detail_unread_label),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = OnboardingInter,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = primary,
                            )
                        }
                    }
                }
                HorizontalDivider(color = onSurfaceVariant.copy(alpha = 0.2f))
                val body = detail.body.ifBlank {
                    stringResource(R.string.notifications_fallback_body)
                }
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = OnboardingPlayfairDisplay,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 24.sp,
                    ),
                    color = onSurface,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun DetailMetaRow(
    label: String,
    value: String,
    onSurface: Color,
    onSurfaceVariant: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold,
            ),
            color = onSurfaceVariant,
            fontSize = 11.sp,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.Normal,
            ),
            color = onSurface,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun NotificationDetailShimmer(contentBottomPadding: Dp = 0.dp) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 12.dp + contentBottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            shape = RoundedCornerShape(CardCorner),
        )
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            shape = RoundedCornerShape(CardCorner),
        )
    }
}

private val SampleNotificationDetail = AppNotificationDetail(
    id = "1",
    title = "Blessed Moment",
    body = "God is working in your life today. Take a moment to thank Him for all the blessings you have received.",
    notificationType = "blessed",
    priority = "High",
    sendType = "Push",
    isRead = false,
    createdAt = "2023-10-27 10:30 AM",
    dataPayloadJson = "{\"type\": \"blessed\", \"id\": \"123\"}"
)

@Preview(showBackground = true, name = "Notification Detail — Light")
@Composable
private fun NotificationDetailScreenPreview() {
    InFaithTheme(darkTheme = false) {
        NotificationDetailScreenContent(
            ui = NotificationDetailUiState(
                loading = false,
                notification = SampleNotificationDetail
            ),
            onBack = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true, name = "Notification Detail — Dark")
@Composable
private fun NotificationDetailScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        NotificationDetailScreenContent(
            ui = NotificationDetailUiState(
                loading = false,
                notification = SampleNotificationDetail
            ),
            onBack = {},
            onRetry = {}
        )
    }
}
