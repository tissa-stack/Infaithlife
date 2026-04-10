package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay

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
    onPlayClick: () -> Unit = {}
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val defaultCardBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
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
    val bookmarkCircleBg = when {
        selected && !isDark -> Color.White
        selected && isDark -> primary.copy(alpha = 0.14f)
        isDark -> MaterialTheme.colorScheme.surface
        else -> Color.White
    }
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OnboardingPlayfairDisplay,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = onBackground,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = reference,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = OnboardingPlayfairDisplay
                        ),
                        color = onBackground,
                        fontSize = 14.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(bookmarkCircleBg)
                        .border(1.dp, bookmarkCircleBorderColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_saved),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = bookmarkIconTint
                    )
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Button(
                    onClick = onPlayClick,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.width(216.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_play),
                        contentDescription = stringResource(R.string.profile_saved_play_content_description),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.profile_saved_audio_duration),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
