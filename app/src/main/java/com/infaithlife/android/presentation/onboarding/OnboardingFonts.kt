@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.infaithlife.android.presentation.onboarding

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.infaithlife.android.R

val OnboardingInter: FontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_bold, FontWeight.Bold)
)

val OnboardingPlayfairDisplay: FontFamily = FontFamily(
    Font(
        R.font.playfair_display_variable,
        FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.Setting("wght", 400f))
    ),
    Font(
        R.font.playfair_display_variable,
        FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.Setting("wght", 700f))
    )
)
