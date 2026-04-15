package com.infaithlife.android.presentation.bible.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infaithlife.android.R
import com.infaithlife.android.data.models.Bible
import com.infaithlife.android.data.models.DownloadStatus
import com.infaithlife.android.presentation.onboarding.OnboardingInter

enum class BibleVersionCardKind {
    Downloaded,
    Available
}

/**
 * Version row used in both lists. [onDownloadAction] required for [BibleVersionCardKind.Available].
 * Downloading shows a full-ring swipe (determinate progress + track), not an indeterminate spinner.
 */
@Composable
fun BibleVersionCard(
    bible: Bible,
    kind: BibleVersionCardKind,
    downloadStatus: DownloadStatus,
    /** When set during [DownloadStatus.DOWNLOADING], drives the ring (0f..1f). */
    downloadProgress: Float? = null,
    onDownloadAction: (() -> Unit)?,
    onCardClick: (() -> Unit)? = null,
    onCardLongClick: (() -> Unit)? = null,
    /** For [BibleVersionCardKind.Available]: tap title area to read online (download control stays separate). */
    onReadOnlineClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val showBorder = !isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val shape = RoundedCornerShape(16.dp)

    val effectiveStatus =
        if (kind == BibleVersionCardKind.Downloaded) DownloadStatus.DOWNLOADED else downloadStatus

    val progress = remember(bible.id) { Animatable(0f) }
    // Do not key on [downloadProgress]: it changes constantly and would restart this effect every tick.
    LaunchedEffect(effectiveStatus, bible.id) {
        if (effectiveStatus == DownloadStatus.DOWNLOADING && downloadProgress == null) {
            val start = progress.value.coerceAtLeast(0.05f)
            progress.snapTo(start)
            progress.animateTo(
                targetValue = 0.96f,
                animationSpec = tween(durationMillis = 12_000)
            )
        } else {
            progress.snapTo(0f)
        }
    }

    val ringProgress = when {
        effectiveStatus == DownloadStatus.DOWNLOADING && downloadProgress != null ->
            downloadProgress.coerceIn(0f, 1f)
        effectiveStatus == DownloadStatus.DOWNLOADING -> progress.value
        else -> 0f
    }

    val showInlineDownload =
        kind == BibleVersionCardKind.Available &&
            (effectiveStatus == DownloadStatus.NOT_DOWNLOADED ||
                effectiveStatus == DownloadStatus.DOWNLOADING)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (kind != BibleVersionCardKind.Available && (onCardClick != null || onCardLongClick != null)) {
                    Modifier.combinedClickable(
                        onClick = { onCardClick?.invoke() },
                        onLongClick = { onCardLongClick?.invoke() },
                    )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = if (showBorder) BorderStroke(BibleUiTokens.CardBorderWidth, primary) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (kind == BibleVersionCardKind.Available && onReadOnlineClick != null) {
                            Modifier.clickable(onClick = onReadOnlineClick)
                        } else {
                            Modifier
                        }
                    )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = bible.shortName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OnboardingInter,
                            fontWeight = FontWeight.Bold
                        ),
                        color = onSurface
                    )
                    if (showInlineDownload) {
                        Icon(
                            painter = painterResource(R.drawable.ic_download),
                            contentDescription = null,
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .size(16.dp),
                            tint = Color.Unspecified
                        )
                    }
                }
                Text(
                    text = bible.fullName,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                    color = subtitleColor,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            AnimatedContent(
                targetState = effectiveStatus,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "bible_version_trailing"
            ) { status ->
                when (status) {
                    DownloadStatus.DOWNLOADED -> {
                        Icon(
                            painter = painterResource(R.drawable.ic_tick_circle),
                            contentDescription = stringResource(R.string.bible_downloaded_content_description),
                            modifier = Modifier.size(20.dp),
                            tint = Color.Unspecified
                        )
                    }
                    DownloadStatus.DOWNLOADING -> {
                        IconButton(
                            onClick = { onDownloadAction?.invoke() },
                            modifier = Modifier.size(44.dp)
                        ) {
                            CircularSwipeIndicator(
                                progress = ringProgress,
                                modifier = Modifier.size(20.dp),
                                color = primary,
                                trackColor = primary
                            )
                        }
                    }
                    DownloadStatus.NOT_DOWNLOADED -> {
                        IconButton(
                            onClick = { onDownloadAction?.invoke() },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_download),
                                contentDescription = stringResource(R.string.bible_download_content_description),
                                modifier = Modifier.size(28.dp),
                                tint = Color.Unspecified
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Ring-style indicator with a “swipe” arc (determinate), like your reference.
 */
@Composable
private fun CircularSwipeIndicator(
    progress: Float,
    modifier: Modifier,
    color: Color,
    trackColor: Color,
    strokeWidth: Dp = 3.dp
) {
    val clamped = progress.coerceIn(0f, 1f)

    Canvas(modifier = modifier) {

        val stroke = Stroke(width = strokeWidth.toPx())

        // 1️⃣ Outer ring (full circle border)
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = stroke
        )

        // 2️⃣ Filled progress slice
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * clamped,
            useCenter = true,
            style = Fill
        )
    }
}
