package com.example.infaith.presentation.notification

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.infaith.R
import com.example.infaith.presentation.onboarding.OnboardingInter
import com.example.infaith.presentation.onboarding.OnboardingPlayfairDisplay
import com.example.infaith.ui.theme.InFaithTheme

private val CardCorner = 16.dp
private val IconBoxCorner = 12.dp
private val IconBoxSize = 44.dp

private data class NotificationRow(
    val id: Int,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    @DrawableRes val iconRes: Int,
    val unread: Boolean
)

@Composable
fun NotificationScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onMarkAllRead: () -> Unit = {}
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val background = MaterialTheme.colorScheme.background
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val rows = remember {
        mutableStateListOf(
            NotificationRow(
                1,
                R.string.notifications_item_daily_promise_title,
                R.string.notifications_item_daily_promise_body,
                R.drawable.ic_noti_daily_verse,
                unread = true
            ),
            NotificationRow(
                2,
                R.string.notifications_item_blessed_title,
                R.string.notifications_item_blessed_body,
                R.drawable.ic_noti_alarm,
                unread = true
            ),
            NotificationRow(
                3,
                R.string.notifications_item_daily_promise_title,
                R.string.notifications_item_daily_promise_body,
                R.drawable.ic_noti_daily_verse,
                unread = false
            ),
            NotificationRow(
                4,
                R.string.notifications_item_blessed_title,
                R.string.notifications_item_blessed_body,
                R.drawable.ic_noti_alarm,
                unread = false
            )
        )
    }

    fun markAllRead() {
        for (i in rows.indices) {
            val row = rows[i]
            if (row.unread) {
                rows[i] = row.copy(unread = false)
            }
        }
        onMarkAllRead()
    }

    Surface(
        modifier = modifier
            .fillMaxSize(),
        color = background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            NotificationTopBar(
                onBack = onBack,
                onMarkAllRead = { markAllRead() },
                onSurface = onSurface
            )
            Spacer(modifier= Modifier.height(20.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                items(rows, key = { it.id }) { row ->
                    NotificationCard(
                        title = stringResource(row.titleRes),
                        body = stringResource(row.bodyRes),
                        iconRes = row.iconRes,
                        unread = row.unread,
                        isDark = isDark,
                        primary = primary,
                        onSurface = onSurface,
                        onSurfaceVariant = onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationTopBar(
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onSurface: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 10.dp)
    ) {
        IconButton(
            onClick = onBack,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.notifications_back_content_description),
                tint = onSurface,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(
            modifier = Modifier
                .padding(horizontal = 56.dp),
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
                text = stringResource(R.string.notifications_subtitle),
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
            color = onSurface,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp)
                .clickable(onClick = onMarkAllRead)
        )
    }
}

@Composable
private fun NotificationCard(
    title: String,
    body: String,
    iconRes: Int,
    unread: Boolean,
    isDark: Boolean,
    primary: Color,
    onSurface: Color,
    onSurfaceVariant: Color
) {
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
        modifier = Modifier.fillMaxWidth(),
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
                    color = onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Notifications — light")
@Composable
private fun NotificationScreenPreviewLight() {
    InFaithTheme(darkTheme = false) {
        NotificationScreen(onBack = {})
    }
}

@Preview(showBackground = true, name = "Notifications — dark")
@Composable
private fun NotificationScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        NotificationScreen(onBack = {})
    }
}
