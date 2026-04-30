package com.infaithlife.android.presentation.onboarding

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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infaithlife.android.R
import com.infaithlife.android.domain.model.InterestTopic
import com.infaithlife.android.presentation.profile.ShimmerBox
import com.infaithlife.android.ui.theme.InFaithTheme
import com.infaithlife.android.ui.theme.OnboardingBackgroundDark
import com.infaithlife.android.ui.theme.OnboardingBackgroundLight

@Composable
fun SelectInterestScreen(
    viewModel: SelectInterestsViewModel,
    onContinue: () -> Unit,
    onSkipToMainBecauseAlreadyConfigured: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(ui.skipToMainBecauseAlreadyConfigured) {
        if (ui.skipToMainBecauseAlreadyConfigured) {
            onSkipToMainBecauseAlreadyConfigured()
            viewModel.consumeSkipToMain()
        }
    }
    SelectInterestScreenContent(
        uiState = ui,
        onToggleSlug = viewModel::toggleSlug,
        onRetryCatalog = viewModel::retryCatalog,
        onContinue = { viewModel.completeInterestsThen(onContinue) },
        modifier = modifier,
    )
}

@Composable
private fun SelectInterestScreenContent(
    uiState: SelectInterestsUiState,
    onToggleSlug: (String) -> Unit,
    onRetryCatalog: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxSize(),
        color = if (isDark) OnboardingBackgroundDark else OnboardingBackgroundLight
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val compactHeight = maxHeight < 560.dp
            val topGap = if (compactHeight) 20.dp else 50.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
            ) {
            Spacer(modifier = Modifier.height(topGap))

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
                modifier = Modifier.fillMaxWidth(),
                fontSize = 16.sp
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

            when {
                uiState.isLoading -> {
                    SelectInterestsListShimmer(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                uiState.catalogError != null -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uiState.catalogError,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = OnboardingInter,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onRetryCatalog,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.interest_retry),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = OnboardingInter,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(uiState.catalog, key = { it.slug }) { topic ->
                            InterestTopicCard(
                                title = topic.name,
                                iconRes = drawableResForInterestSlug(topic.slug),
                                selected = topic.slug in uiState.selectedSlugs,
                                isDark = isDark,
                                onClick = { onToggleSlug(topic.slug) }
                            )
                        }
                    }
                }
            }

            uiState.saveError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                )
            }

            AnimatedVisibility(
                visible = uiState.canContinue,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(70.dp)
                        .padding(bottom = 16.dp),
                    enabled = uiState.canContinue && !uiState.isSaving,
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
                        text = if (uiState.isSaving) {
                            stringResource(R.string.interest_saving)
                        } else {
                            stringResource(R.string.interest_continue)
                        },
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
}

@Composable
private fun SelectInterestsListShimmer(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        items(8, key = { it }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShimmerBox(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                )
                Spacer(modifier = Modifier.width(14.dp))
                ShimmerBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(22.dp),
                    shape = RoundedCornerShape(8.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                ShimmerBox(
                    modifier = Modifier.size(26.dp),
                    shape = CircleShape,
                )
            }
        }
    }
}

private fun drawableResForInterestSlug(slug: String): Int = when (slug) {
    "faith_and_trust" -> R.drawable.ic_heart
    "prayer" -> R.drawable.ic_pray
    "love_and_relationships" -> R.drawable.ic_relationships
    "hope_and_encouragement" -> R.drawable.ic_sunshine
    "wisdom_and_guidance" -> R.drawable.ic_bulb
    "gratitude" -> R.drawable.ic_sunrise
    "forgiveness" -> R.drawable.ic_pray
    "strength" -> R.drawable.ic_book
    else -> R.drawable.ic_heart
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
        SelectInterestScreenContent(
            uiState = SelectInterestsUiState(
                isLoading = false,
                catalog = listOf(
                    InterestTopic("faith_and_trust", "Faith And Trust"),
                    InterestTopic("prayer", "Prayer"),
                ),
                selectedSlugs = setOf("faith_and_trust"),
            ),
            onToggleSlug = {},
            onRetryCatalog = {},
            onContinue = {},
        )
    }
}

@Preview(showBackground = true, name = "Select interests — dark")
@Composable
private fun SelectInterestScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        SelectInterestScreenContent(
            uiState = SelectInterestsUiState(
                isLoading = false,
                catalog = listOf(
                    InterestTopic("faith_and_trust", "Faith And Trust"),
                    InterestTopic("prayer", "Prayer"),
                ),
                selectedSlugs = setOf("faith_and_trust", "prayer"),
            ),
            onToggleSlug = {},
            onRetryCatalog = {},
            onContinue = {},
        )
    }
}
