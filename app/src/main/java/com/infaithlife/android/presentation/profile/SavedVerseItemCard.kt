package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.ui.theme.InFaithTheme

private val CardCorner = RoundedCornerShape(16.dp)

/** Light-mode selected verse card (matches design reference). */
private val SelectedVerseLightFill = Color(0xFFFFF0E6)
private val SelectedVerseLightBorder = Color(0xFFFFD8C2)

@Composable
fun SavedVerseItemCard(
    title: String,
    reference: String,
    body: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onCardClick: (() -> Unit)? = null,
    audioLoading: Boolean = false,
    playEnabled: Boolean = false,
    playTimeLabel: String,
    isPlaying: Boolean = false,
    onPlayClick: () -> Unit = {},
    onUnsaveClick: (() -> Unit)? = null,
    onRemoveFromCollectionClick: (() -> Unit)? = null,
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val defaultCardBg =
        if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    val selectedCardBg = when {
        selected && !isDark -> SelectedVerseLightFill
        selected && isDark -> MaterialTheme.colorScheme.surfaceVariant
        else -> defaultCardBg
    }
    val cardBorder = when {
        selected && !isDark -> BorderStroke(1.dp, SelectedVerseLightBorder)
        selected && isDark -> BorderStroke(1.dp, primary)
        isDark -> null
        else -> BorderStroke(1.dp, primary.copy(alpha = 0.45f))
    }
//    val bookmarkCircleBg = when {
//        selected && !isDark -> Color.White
//        selected && isDark -> primary.copy(alpha = 0.14f)
//        isDark -> MaterialTheme.colorScheme.surface
//        else -> Color.White
//    }
    val bookmarkCircleBg = Color.Transparent
    val bookmarkCircleBorderColor = when {
        selected && !isDark -> SelectedVerseLightBorder
        else -> primary
    }
    val bookmarkIconTint = when {
        selected && !isDark -> primary
        else -> Color.Unspecified
    }

    val interactionSource = remember { MutableInteractionSource() }
    val cardModifier = modifier
        .fillMaxWidth()
        .then(
            if (onCardClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onCardClick
                )
            } else {
                Modifier
            }
        )

    Card(
        modifier = cardModifier,
        shape = CardCorner,
        colors = CardDefaults.cardColors(containerColor = selectedCardBg),
        elevation = CardDefaults.cardElevation(
            defaultElevation = when {
                isDark -> 0.dp
                selected && !isDark -> 0.dp
                else -> 1.dp
            }
        ),
        border = cardBorder
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 0.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OnboardingPlayfairDisplay,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = onBackground,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = reference,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = OnboardingPlayfairDisplay
                        ),
                        color = onBackground,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(bookmarkCircleBg)
                        .border(1.dp, bookmarkCircleBorderColor, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .then(
                                when {
                                    onRemoveFromCollectionClick != null ->
                                        Modifier.clickable(onClick = onRemoveFromCollectionClick)
                                    onUnsaveClick != null ->
                                        Modifier.clickable(onClick = onUnsaveClick)
                                    else -> Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(
                                if (onRemoveFromCollectionClick != null) {
                                    R.drawable.ic_trash
                                } else {
                                    R.drawable.ic_saved
                                }
                            ),
                            contentDescription = if (onRemoveFromCollectionClick != null) {
                                stringResource(R.string.profile_collection_remove_verse_cd)
                            } else {
                                null
                            },
                            modifier = Modifier.size(15.dp),
                            tint = if (onRemoveFromCollectionClick != null) primary else bookmarkIconTint
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = OnboardingPlayfairDisplay,
                    fontWeight = FontWeight.Normal
                ),
                color = onBackground,
                fontSize = 15.sp,
                lineHeight = 22.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                if (audioLoading) {
                    ShimmerBox(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .widthIn(max = 400.dp)
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                    )
                } else {
                    val playTint = MaterialTheme.colorScheme.onPrimary
                    Button(
                        onClick = onPlayClick,
                        enabled = playEnabled,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = playTint,
                            disabledContainerColor = primary.copy(alpha = 0.38f),
                            disabledContentColor = playTint.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .widthIn(max = 400.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                            ),
                            contentDescription = stringResource(R.string.profile_saved_play_content_description),
                            modifier = Modifier.size(18.dp),
                            tint = Color.Unspecified
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = playTimeLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVerseItemCardPreview() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SavedVerseItemCard(
                title = stringResource(R.string.profile_saved_featured_title),
                reference = stringResource(R.string.profile_saved_featured_reference),
                body = stringResource(R.string.profile_saved_featured_body),
                playTimeLabel = stringResource(R.string.profile_saved_audio_duration),
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVerseItemCardSelectedPreview() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SavedVerseItemCard(
                title = stringResource(R.string.profile_saved_featured_title),
                reference = stringResource(R.string.profile_saved_featured_reference),
                body = stringResource(R.string.profile_saved_featured_body),
                playTimeLabel = stringResource(R.string.profile_saved_audio_duration),
                selected = true,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVerseItemCardDarkPreview() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SavedVerseItemCard(
                title = stringResource(R.string.profile_saved_featured_title),
                reference = stringResource(R.string.profile_saved_featured_reference),
                body = stringResource(R.string.profile_saved_featured_body),
                playTimeLabel = stringResource(R.string.profile_saved_audio_duration),
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
