package com.example.infaith.presentation.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.infaith.R
import com.example.infaith.ui.theme.InFaithTheme

private data class InterestItem(
    val id: Int,
    val titleRes: Int,
    val iconRes: Int
)

private val interestItems = listOf(
    InterestItem(0, R.string.interest_faith_trust, R.drawable.ic_heart),
    InterestItem(1, R.string.interest_prayer, R.drawable.ic_pray),
    InterestItem(2, R.string.interest_love_relationships, R.drawable.ic_relationships),
    InterestItem(3, R.string.interest_hope_encouragement, R.drawable.ic_sunshine),
    InterestItem(4, R.string.interest_wisdom_guidance, R.drawable.ic_bulb)
)

@Composable
fun SelectInterestScreen(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedIds by remember { mutableStateOf(setOf<Int>()) }
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary

    fun toggle(id: Int) {
        selectedIds = when {
            id in selectedIds -> selectedIds - id
            selectedIds.size < 4 -> selectedIds + id
            else -> selectedIds
        }
    }

    val canContinue = selectedIds.size in 2..4

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(73.dp))

            Text(
                text = stringResource(R.string.interest_brand_title),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = OnboardingPlayfairDisplay,
                    fontWeight = FontWeight.Bold
                ),
                color = primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.interest_screen_title),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = OnboardingPlayfairDisplay,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth(), fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.interest_screen_subtitle),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(interestItems, key = { it.id }) { item ->
                    InterestTopicCard(
                        title = stringResource(item.titleRes),
                        iconRes = item.iconRes,
                        selected = item.id in selectedIds,
                        isDark = isDark,
                        onClick = { toggle(item.id) }
                    )
                }
            }

            AnimatedVisibility(
                visible = canContinue,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(70.dp)
                        .padding(bottom = 16.dp),
                    enabled = canContinue,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = primary.copy(alpha = 0.4f),
                        disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.interest_continue),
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

@Composable
private fun InterestTopicCard(
    title: String,
    iconRes: Int,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    val cardBackground = when {
        selected -> primary
        isDark -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface
    }

    val border: BorderStroke? = when {
        selected -> null
        isDark -> null
        else -> BorderStroke(0.5.dp, primary)
    }

    val titleColor = when {
        selected -> onPrimary
        else -> primary
    }

    val iconCircleColor = when {
        selected -> Color.White
        isDark -> Color(0xFF252525)
        else -> MaterialTheme.colorScheme.primaryContainer
    }

    val selectionDescription = stringResource(
        if (selected) R.string.interest_item_selected_content_description
        else R.string.interest_item_unselected_content_description
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                role = Role.Button
                contentDescription = "$title, $selectionDescription"
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                onClick = onClick
            ),
        shape = RoundedCornerShape(16.dp),
        color = cardBackground,
        border = border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(iconCircleColor),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = OnboardingInter,
                        fontWeight = FontWeight.Bold
                    ),
                    color = titleColor
                )
            }

            if (selected) {
                SelectedCheckIndicator()
            }
        }
    }
}

@Composable
private fun SelectedCheckIndicator() {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_check_small),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            contentScale = ContentScale.Fit
        )
    }
}

@Preview(showBackground = true, name = "Select interests — light")
@Composable
private fun SelectInterestScreenPreviewLight() {
    InFaithTheme(darkTheme = false) {
        SelectInterestScreen(onContinue = {})
    }
}

@Preview(showBackground = true, name = "Select interests — dark")
@Composable
private fun SelectInterestScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        SelectInterestScreen(onContinue = {})
    }
}
