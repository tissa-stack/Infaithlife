package com.infaithlife.android.presentation.home

import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.infaithlife.android.R
import com.infaithlife.android.domain.model.DailyVerse
import com.infaithlife.android.presentation.common.NetworkErrorState
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.presentation.profile.ShimmerBox
import com.infaithlife.android.ui.theme.InFaithTheme
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val CardCorner = 16.dp
private val CardInnerPadding = 16.dp

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    unreadNotificationCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (state.isLoading) {
        HomeScreenShimmer(modifier = modifier.fillMaxSize())
    } else {
        HomeScreenContent(
            dailyVerse = state.verse,
            loadError = state.loadError,
            isGuest = state.isGuest,
            greetingName = state.greetingName,
            dailyVerseAudioPreparedIds = state.dailyVerseAudioPreparedIds,
            onDailyPromiseAudioPrepared = viewModel::onDailyPromiseAudioPrepared,
            onRetry = viewModel::refresh,
            onOpenNotifications = onOpenNotifications,
            unreadNotificationCount = unreadNotificationCount,
            onDailyVerseShareRecorded = viewModel::reportDailyVerseShared,
            modifier = modifier,
        )
    }
}

@Composable
fun HomeScreenContent(
    dailyVerse: DailyVerse?,
    loadError: String?,
    isGuest: Boolean,
    greetingName: String,
    dailyVerseAudioPreparedIds: Set<String> = emptySet(),
    onDailyPromiseAudioPrepared: (String) -> Unit = {},
    onRetry: () -> Unit,
    onOpenNotifications: () -> Unit,
    unreadNotificationCount: Int = 0,
    onDailyVerseShareRecorded: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val cardElevation = if (isDark) 0.dp else 4.dp

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compactHeight = maxHeight < 560.dp
        val horizontalPadding = if (maxWidth < 360.dp) 16.dp else 20.dp
        val sectionSpacing = if (compactHeight) 14.dp else 20.dp
        val topPadding = if (compactHeight) 4.dp else 8.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            HomeTopBar(
                onOpenNotifications = onOpenNotifications,
                unreadNotificationCount = unreadNotificationCount,
                isGuest = isGuest,
                greetingName = greetingName,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 12.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        top = topPadding,
                        bottom = 24.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(sectionSpacing)
            ) {
                if (loadError != null) {
                    NetworkErrorState(
                        onRetry = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 4.dp),
                    )
                }
                DailyPromiseCard(
                    verse = dailyVerse,
                    dailyVerseAudioPreparedIds = dailyVerseAudioPreparedIds,
                    onDailyPromiseAudioPrepared = onDailyPromiseAudioPrepared,
                    cardElevation = cardElevation,
                    primary = primary,
                    onPrimary = onPrimary,
                    isDark = isDark,
                    onShareRecorded = onDailyVerseShareRecorded,
                )
                ShareInfaithCard(
                    cardElevation = cardElevation,
                    primary = primary,
                    onPrimary = onPrimary,
                    isDark = isDark
                )
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    onOpenNotifications: () -> Unit,
    unreadNotificationCount: Int,
    isGuest: Boolean,
    greetingName: String,
    modifier: Modifier = Modifier
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val (greetingRes, iconRes) = remember(hour) {
        when {
            hour < 12 -> Pair(R.string.home_good_morning, R.drawable.ic_sunrise)
            hour < 17 -> Pair(R.string.home_good_afternoon, R.drawable.ic_sunshine_fill)
            else -> Pair(R.string.home_good_evening, R.drawable.ic_moon)
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            val baseGreeting = stringResource(greetingRes)
            val greeting = if (!isGuest && greetingName.isNotBlank()) {
                "$baseGreeting, $greetingName"
            } else {
                baseGreeting
            }
            Text(
                text = greeting,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Box {
            IconButton(onClick = onOpenNotifications) {
                Icon(
                    painter = painterResource(R.drawable.ic_notification),
                    contentDescription = stringResource(R.string.home_notifications_content_description),
                    modifier = Modifier.size(20.dp),
                    tint = Color.Unspecified
                )
            }
            if (unreadNotificationCount > 0) {
                val label =
                    if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString()
                Surface(
                    color = MaterialTheme.colorScheme.error,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 2.dp, top = 2.dp)
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = OnboardingInter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            lineHeight = 10.sp,
                        ),
                        color = MaterialTheme.colorScheme.onError,
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyPromiseCard(
    verse: DailyVerse?,
    dailyVerseAudioPreparedIds: Set<String>,
    onDailyPromiseAudioPrepared: (String) -> Unit,
    cardElevation: Dp,
    primary: Color,
    onPrimary: Color,
    isDark: Boolean,
    onShareRecorded: () -> Unit = {},
) {
    val context = LocalContext.current
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val verseId = verse?.id?.trim().orEmpty()
    val hidePrepareShimmer = verseId.isNotEmpty() && verseId in dailyVerseAudioPreparedIds

    val titleText = verse?.title?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.home_daily_promise_title)
    val referenceText = verse?.verseReference?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.home_daily_promise_reference)
    val verseBody = verse?.verseText?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.home_daily_promise_verse)
    val explanationBody = verse?.explanation?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.home_daily_promise_explanation_body)
    val hasAudio = !verse?.audioUrl.isNullOrBlank()
    val mediaPlayer = remember(verse?.audioUrl) {
        verse?.audioUrl?.takeIf { it.isNotBlank() }?.let { url ->
            runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(url)
                    prepareAsync()
                }
            }.getOrNull()
        }
    }
    var isAudioPlaying by remember(verse?.audioUrl) { mutableStateOf(false) }
    var isAudioPrepared by remember(verse?.audioUrl) { mutableStateOf(false) }
    var isAudioBuffering by remember(verse?.audioUrl) { mutableStateOf(mediaPlayer != null) }
    var pendingPlayRequest by remember(verse?.audioUrl) { mutableStateOf(false) }
    var shareInProgress by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    DisposableEffect(mediaPlayer) {
        mediaPlayer?.setOnPreparedListener { player ->
            isAudioPrepared = true
            isAudioBuffering = false
            verse?.id?.trim()?.takeIf { it.isNotEmpty() }?.let(onDailyPromiseAudioPrepared)
            if (pendingPlayRequest) {
                pendingPlayRequest = false
                runCatching { player.start() }
                    .onSuccess { isAudioPlaying = true }
                    .onFailure {
                        isAudioPlaying = false
                        isAudioBuffering = false
                    }
            }
        }
        mediaPlayer?.setOnCompletionListener { isAudioPlaying = false }
        mediaPlayer?.setOnErrorListener { _, _, _ ->
            isAudioPlaying = false
            isAudioPrepared = false
            isAudioBuffering = false
            pendingPlayRequest = false
            true
        }
        onDispose {
            mediaPlayer?.runCatching {
                stop()
            }
            mediaPlayer?.release()
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCorner),
        colors = CardDefaults.cardColors(containerColor = surface),
        elevation = CardDefaults.cardElevation(defaultElevation = cardElevation)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val placeholderBg = if (isDark)
                primary.copy(alpha = 0.12f)
            else
                primary.copy(alpha = 0.08f)
            val imageModifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .padding(CardInnerPadding)
                .clip(RoundedCornerShape(8.dp))
            val imageUrl = verse?.imageUrl?.takeIf { it.isNotBlank() }
            val loadedImageUrls = remember { mutableStateMapOf<String, Boolean>() }

            if (imageUrl != null) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .crossfade(300)
                        .build(),
                    contentDescription = null,
                    modifier = imageModifier,
                    contentScale = ContentScale.Crop,
                    onSuccess = { loadedImageUrls[imageUrl] = true },
                    loading = {
                        if (loadedImageUrls[imageUrl] != true) {
                            ShimmerBox(
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(8.dp),
                            )
                        }
                    },
                    error = {
                        DailyPromisePlaceholder(
                            modifier = Modifier.fillMaxSize(),
                            background = placeholderBg,
                            iconTint = primary,
                        )
                    },
                )
            } else {
                DailyPromisePlaceholder(
                    modifier = imageModifier,
                    background = placeholderBg,
                    iconTint = primary,
                )
            }
            Column(
                modifier = Modifier.padding(CardInnerPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OnboardingPlayfairDisplay,
                        fontWeight = FontWeight.Bold
                    ),
                    fontSize = 18.sp,
                    color = onSurface
                )
                Text(
                    text = referenceText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = OnboardingPlayfairDisplay,
                        fontWeight = FontWeight.Normal
                    ),
                    color = primary
                )
                if (!verse?.versionName.isNullOrBlank()) {
                    Text(
                        text = verse!!.versionName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = OnboardingInter,
                            fontWeight = FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = verseBody,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = OnboardingPlayfairDisplay,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 24.sp
                    ),
                    fontSize = 14.sp,
                    color = onSurface
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = primary,
                                fontFamily = OnboardingPlayfairDisplay,
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append(stringResource(R.string.home_daily_promise_explanation_label))
                        }
                        append(" ")
                        withStyle(
                            SpanStyle(
                                color = onSurface,
                                fontFamily = OnboardingPlayfairDisplay,
                                fontWeight = FontWeight.Normal,
                                fontSize = 14.sp
                            )
                        ) {
                            append(explanationBody)
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasAudio && !isAudioPrepared && !hidePrepareShimmer) {
                        ShimmerBox(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 0.dp)
                                .height(41.dp),
                            shape = RoundedCornerShape(8.dp),
                        )
                    } else {
                        Button(
                            onClick = {
                                val player = mediaPlayer ?: return@Button
                                if (isAudioPlaying) {
                                    pendingPlayRequest = false
                                    runCatching { player.pause() }
                                    isAudioPlaying = false
                                } else {
                                    if (isAudioPrepared) {
                                        runCatching { player.start() }
                                            .onSuccess { isAudioPlaying = true }
                                            .onFailure { isAudioPlaying = false }
                                    } else {
                                        pendingPlayRequest = true
                                        isAudioBuffering = true
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 0.dp)
                                .height(41.dp),
                            enabled = hasAudio,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = onPrimary,
                                disabledContainerColor = primary.copy(alpha = 0.35f),
                                disabledContentColor = onPrimary.copy(alpha = 0.6f),
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                        ) {
                            Icon(
                                painter = painterResource(if (isAudioPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = onPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = when {
                                    isAudioPlaying -> stringResource(R.string.home_pause)
                                    isAudioBuffering -> stringResource(R.string.home_play)
                                    else -> stringResource(R.string.home_play)
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = OnboardingInter,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (shareInProgress) return@OutlinedButton
                            shareInProgress = true
                            val explanationLabel =
                                context.getString(R.string.home_daily_promise_explanation_label)
                            val shareText = buildString {
                                appendLine(titleText)
                                appendLine(referenceText)
                                appendLine()
                                appendLine(verseBody)
                                appendLine()
                                append(explanationLabel)
                                append(' ')
                                append(explanationBody)
                                if (!verse?.versionName.isNullOrBlank()) {
                                    appendLine()
                                    appendLine()
                                    append(verse!!.versionName)
                                }
                            }
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText.trim())
                            }
                            context.startActivity(Intent.createChooser(send, null))
                            onShareRecorded()
                            scope.launch {
                                delay(900)
                                shareInProgress = false
                            }
                        },
                        modifier = Modifier
                            .height(41.dp)
                            .width(41.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, primary),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDark) surface else MaterialTheme.colorScheme.surface,
                            contentColor = primary
                        ),
                        enabled = !shareInProgress
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_forward),
                            contentDescription = stringResource(R.string.home_share_verse_content_description),
                            modifier = Modifier.size(20.dp),
                            tint = primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyPromisePlaceholder(
    modifier: Modifier = Modifier,
    background: Color = Color.Transparent,
    iconTint: Color = Color.Unspecified,
) {
    Box(
        modifier = modifier
            .background(color = background, shape = RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_bible),
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = iconTint,
        )
    }
}

@Composable
private fun ShareInfaithCard(
    cardElevation: Dp,
    primary: Color,
    onPrimary: Color,
    isDark: Boolean
) {
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCorner),
        colors = CardDefaults.cardColors(containerColor = surface),
        elevation = CardDefaults.cardElevation(defaultElevation = cardElevation),
        border = if (!isDark) BorderStroke(1.dp, primary) else null
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.img_invite_friends),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .padding(CardInnerPadding)
                    .clip(RoundedCornerShape(30.dp)),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier.padding(CardInnerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_share_infaith_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = onSurface,
                    textAlign = TextAlign.Center,
                    fontSize = 18.sp
                )
                Text(
                    text = stringResource(R.string.home_share_infaith_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 20.sp
                    ),
                    fontSize = 14.sp,
                    color = muted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { /* TODO: share app */ },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(41.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_share),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.home_share_infaith_button),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = OnboardingInter,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Home — light")
@Composable
private fun HomeScreenPreviewLight() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreenContent(
                dailyVerse = null,
                loadError = null,
                isGuest = false,
                greetingName = "User",
                onRetry = {},
                onOpenNotifications = {},
                onDailyVerseShareRecorded = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "Home — dark")
@Composable
private fun HomeScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreenContent(
                dailyVerse = null,
                loadError = null,
                isGuest = false,
                greetingName = "User",
                onRetry = {},
                onOpenNotifications = {},
                onDailyVerseShareRecorded = {},
            )
        }
    }
}
