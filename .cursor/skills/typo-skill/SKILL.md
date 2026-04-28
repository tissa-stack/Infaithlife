// Drop into ui/theme/Type.kt. Inter + Playfair Display.
// Bundle the font files in res/font/ — see DESIGN_SYSTEM.md for sources.

package com.infaithlife.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Bundle these TTFs in res/font/:
//   inter_regular.ttf, inter_medium.ttf, inter_semibold.ttf, inter_bold.ttf
//   playfair_display_regular.ttf, playfair_display_bold.ttf

val Inter = FontFamily(
    Font(com.infaithlife.R.font.inter_regular, FontWeight.Normal),
    Font(com.infaithlife.R.font.inter_medium, FontWeight.Medium),
    Font(com.infaithlife.R.font.inter_semibold, FontWeight.SemiBold),
    Font(com.infaithlife.R.font.inter_bold, FontWeight.Bold),
)

val Playfair = FontFamily(
    Font(com.infaithlife.R.font.playfair_display_regular, FontWeight.Normal),
    Font(com.infaithlife.R.font.playfair_display_bold, FontWeight.Bold),
)

// Reusable text styles. `editorial*` = Playfair (hero / verse title / paywall headline).
// Everything else is Inter.

val InFaithTypography = Typography(
    displayLarge = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp),       // paywall headline
    displayMedium = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),      // expanded audio title
    headlineLarge = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),      // daily verse title, onboarding step titles

    titleLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 26.sp),        // card titles
    titleMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),       // toolbar titles, primary CTAs
    titleSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 22.sp),

    bodyLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),           // verse body, journal
    bodyMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),

    labelLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),        // button labels
    labelMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 16.sp,
                           letterSpacing = 0.6.sp),                                                                            // section labels (uppercase)
)

/** Convenience for verse body that the user has selected a custom reader font for. */
fun readerBodyStyle(family: FontFamily, sizeSp: Int): TextStyle =
    TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = sizeSp.sp,
              lineHeight = (sizeSp * 1.5).sp.let { if (it.isSpecified) it else 24.sp })
