package com.infaithlife.android.presentation.paywall

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.ProductDetails.SubscriptionOfferDetails
import com.infaithlife.android.R
import com.infaithlife.android.data.payment.InFaithProductIds
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.ui.theme.AlertDestructive
import com.infaithlife.android.ui.theme.IconFill
import com.infaithlife.android.ui.theme.InFaithTheme
import com.infaithlife.android.ui.theme.OnboardingBackgroundDark

@Composable
fun PaywallScreen(
    viewModel: PaywallViewModel,
    welcomeName: String,
    onDismissSheet: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val products by viewModel.products.collectAsStateWithLifecycle(initialValue = emptyList())
    val selectedId by viewModel.selectedProductId.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val bannerError by viewModel.bannerError.collectAsStateWithLifecycle()
    val pendingNotice by viewModel.pendingNotice.collectAsStateWithLifecycle()

    val yearlyDetails = remember(products) { products.firstOrNull { it.productId == InFaithProductIds.YEARLY } }
    val monthlyDetails = remember(products) { products.firstOrNull { it.productId == InFaithProductIds.MONTHLY } }
    val savingsPct = remember(products) { computeSavingsPercent(monthlyDetails, yearlyDetails) }
    val usePlaceholder = products.isEmpty()
    val yearlyIntroText = if (usePlaceholder) {
        stringResource(R.string.paywall_fallback_yearly_intro)
    } else {
        yearlyIntroLine(yearlyDetails).ifBlank { stringResource(R.string.paywall_fallback_yearly_intro) }
    }
    val yearlyPriceText = if (usePlaceholder) {
        stringResource(R.string.paywall_fallback_yearly_right)
    } else {
        formattedPrimaryPrice(yearlyDetails, InFaithProductIds.YEARLY)
            .ifBlank { stringResource(R.string.paywall_fallback_yearly_right) }
    }
    val monthlyLineText = if (usePlaceholder) {
        stringResource(R.string.paywall_fallback_monthly_line)
    } else {
        formattedPrimaryPrice(monthlyDetails, InFaithProductIds.MONTHLY).let { p ->
            if (p.isNotBlank()) "$p / month" else ""
        }
    }
    val monthlyRightText = if (usePlaceholder) {
        stringResource(R.string.paywall_fallback_monthly_right)
    } else {
        formattedPrimaryPrice(monthlyDetails, InFaithProductIds.MONTHLY)
            .ifBlank { stringResource(R.string.paywall_fallback_monthly_right) }
    }
    val savingsForBadge: Int? = if (usePlaceholder) {
        stringResource(R.string.paywall_fallback_save_pct).toIntOrNull() ?: 37
    } else {
        savingsPct
    }

    PaywallScreenContent(
        welcomeName = welcomeName,
        yearlyIntro = yearlyIntroText,
        yearlyPriceRight = yearlyPriceText,
        monthlySubtitle = monthlyLineText,
        monthlyPriceRight = monthlyRightText,
        savingsPct = savingsForBadge,
        selectedId = selectedId,
        isProcessing = isProcessing,
        bannerError = bannerError,
        pendingNotice = pendingNotice,
        onSelectProduct = { viewModel.selectProduct(it) },
        onSubscribe = {
            activity?.let { viewModel.subscribe(it) }
            onDismissSheet()
        },
        onRestorePurchases = { viewModel.restorePurchases() },
        isSubscribeEnabled = activity != null,
        modifier = modifier,
    )
}

@Composable
fun PaywallScreenContent(
    welcomeName: String,
    yearlyIntro: String,
    yearlyPriceRight: String,
    monthlySubtitle: String,
    monthlyPriceRight: String,
    savingsPct: Int?,
    selectedId: String?,
    isProcessing: Boolean,
    bannerError: String?,
    pendingNotice: String?,
    onSelectProduct: (String) -> Unit,
    onSubscribe: () -> Unit,
    onRestorePurchases: () -> Unit,
    isSubscribeEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val gradientColors =
        if (isDark) {
            listOf(Color(0xFF2A2220), OnboardingBackgroundDark)
        } else {
            // Top/bottom reversed vs earlier mock: deeper peach at top, lightest cream at bottom.
            listOf(
                Color(0xFFFFD4BC),
                Color(0xFFFFE8D8),
                Color(0xFFFFF6F0),
            )
        }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = if (isDark) {
                        arrayOf(0f to gradientColors[0], 1f to gradientColors[1])
                    } else {
                        arrayOf(0f to gradientColors[0], 0.55f to gradientColors[1], 1f to gradientColors[2])
                    },
                ),
            )
            .background(IconFill.copy(alpha = 0.045f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 4.dp, bottom = 28.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Icon(
                painter = painterResource(R.drawable.ic_headset),
                contentDescription = null,
                tint = IconFill,
                modifier = Modifier
                    .size(48.dp)
                    .align(Alignment.CenterHorizontally),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.paywall_title_hear_the_word),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = OnboardingPlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            if (welcomeName.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.paywall_welcome, welcomeName),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = OnboardingInter,
                        letterSpacing = 1.sp,
                    ),
                    color = IconFill,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.paywall_subtitle),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(28.dp))
            PaywallFeatureRow(
                icon = { Icon(Icons.Outlined.MenuBook, contentDescription = null, tint = IconFill) },
                title = stringResource(R.string.paywall_feature_audio_bible_title),
                body = stringResource(R.string.paywall_feature_audio_bible_body),
            )
            Spacer(modifier = Modifier.height(16.dp))
            PaywallFeatureRow(
                icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = IconFill) },
                title = stringResource(R.string.paywall_feature_daily_title),
                body = stringResource(R.string.paywall_feature_daily_body),
            )
            Spacer(modifier = Modifier.height(16.dp))
            PaywallFeatureRow(
                icon = { Icon(Icons.Outlined.Notifications, contentDescription = null, tint = IconFill) },
                title = stringResource(R.string.paywall_feature_reminders_title),
                body = stringResource(R.string.paywall_feature_reminders_body),
            )
            Spacer(modifier = Modifier.height(28.dp))

            PaywallPlanCard(
                title = stringResource(R.string.paywall_plan_monthly),
                subtitlePrimary = monthlySubtitle,
                priceRight = monthlyPriceRight,
                badgeSavePercent = null,
                selected = selectedId == InFaithProductIds.MONTHLY,
                onClick = { onSelectProduct(InFaithProductIds.MONTHLY) },
            )
            Spacer(modifier = Modifier.height(12.dp))
            PaywallPlanCard(
                title = stringResource(R.string.paywall_plan_yearly),
                subtitlePrimary = yearlyIntro,
                priceRight = yearlyPriceRight,
                badgeSavePercent = savingsPct,
                selected = selectedId == InFaithProductIds.YEARLY,
                onClick = { onSelectProduct(InFaithProductIds.YEARLY) },
            )

            pendingNotice?.let { msg ->
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            bannerError?.let { err ->
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    color = AlertDestructive.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                        color = AlertDestructive,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            val yearlySelected = selectedId?.contains("yearly", ignoreCase = true) == true
            val ctaLabel = when {
                isProcessing -> stringResource(R.string.paywall_cta_working)
                yearlySelected -> stringResource(R.string.paywall_cta_start_trial)
                else -> stringResource(R.string.paywall_cta_continue)
            }
            Button(
                onClick = onSubscribe,
                enabled = !isProcessing && isSubscribeEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IconFill),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                } else {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(ctaLabel, color = Color.White, fontFamily = OnboardingInter)
            }
            TextButton(
                onClick = onRestorePurchases,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(stringResource(R.string.paywall_restore), color = IconFill, fontFamily = OnboardingInter)
            }
            Text(
                text = stringResource(R.string.paywall_legal),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun PaywallFeatureRow(
    icon: @Composable () -> Unit,
    title: String,
    body: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        Box(modifier = Modifier.padding(top = 2.dp)) { icon() }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = OnboardingInter,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PaywallPlanCard(
    title: String,
    subtitlePrimary: String,
    priceRight: String,
    badgeSavePercent: Int?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (selected) IconFill else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val borderWidth = if (selected) 2.dp else 1.dp
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isSystemInDarkTheme()) 0.35f else 0.9f),
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OnboardingInter,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    if (badgeSavePercent != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = IconFill.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(percent = 50),
                        ) {
                            Text(
                                stringResource(R.string.paywall_badge_save_pct, badgeSavePercent),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
                                color = IconFill,
                            )
                        }
                    }
                }
                if (subtitlePrimary.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        subtitlePrimary,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                priceRight,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) IconFill else MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(IconFill, CircleShape),
                    )
                }
            }
        }
    }
}

private fun pickOffer(product: ProductDetails, productId: String): SubscriptionOfferDetails? {
    val offers = product.subscriptionOfferDetails ?: return null
    val yearly = productId.contains("yearly", ignoreCase = true)
    return if (yearly) {
        offers.firstOrNull { o ->
            o.offerTags.any { it.contains("trial", ignoreCase = true) }
        } ?: offers.firstOrNull { o ->
            o.pricingPhases.pricingPhaseList.size > 1
        } ?: offers.firstOrNull()
    } else {
        offers.minByOrNull { it.pricingPhases.pricingPhaseList.size }
            ?: offers.firstOrNull()
    }
}

private fun formattedPrimaryPrice(details: ProductDetails?, productId: String): String {
    if (details == null) return ""
    val offer = pickOffer(details, productId) ?: return ""
    return offer.pricingPhases.pricingPhaseList.firstOrNull()?.formattedPrice ?: ""
}

private fun yearlyIntroLine(details: ProductDetails?): String {
    if (details == null) return ""
    val offer = pickOffer(details, InFaithProductIds.YEARLY) ?: return ""
    val phases = offer.pricingPhases.pricingPhaseList
    if (phases.size >= 2) {
        val after = phases.last().formattedPrice
        return "1 week free, then $after / year"
    }
    val single = phases.firstOrNull()?.formattedPrice ?: return ""
    return "$single / year"
}

private fun computeSavingsPercent(monthly: ProductDetails?, yearly: ProductDetails?): Int? {
    if (monthly == null || yearly == null) return null
    val mOffer = pickOffer(monthly, InFaithProductIds.MONTHLY) ?: return null
    val yOffer = pickOffer(yearly, InFaithProductIds.YEARLY) ?: return null
    val mMicros = mOffer.pricingPhases.pricingPhaseList.firstOrNull()?.priceAmountMicros ?: return null
    val yPhases = yOffer.pricingPhases.pricingPhaseList
    val yMicros = yPhases.lastOrNull()?.priceAmountMicros
        ?: yPhases.firstOrNull()?.priceAmountMicros ?: return null
    val annualizedMonthly = mMicros * 12L
    if (annualizedMonthly <= 0L) return null
    val pct = ((annualizedMonthly - yMicros) * 100L / annualizedMonthly).toInt().coerceIn(0, 99)
    return if (pct > 0) pct else null
}

private fun Context.findActivity(): Activity? {
    var ctx: Context = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Preview(showBackground = true, name = "Paywall - Light")
@Composable
private fun PaywallScreenPreviewLight() {
    InFaithTheme(darkTheme = false) {
        PaywallScreenContent(
            welcomeName = "John",
            yearlyIntro = "1 week free, then $59.99 / year",
            yearlyPriceRight = "$59.99",
            monthlySubtitle = "$7.99 / month",
            monthlyPriceRight = "$7.99",
            savingsPct = 37,
            selectedId = InFaithProductIds.YEARLY,
            isProcessing = false,
            bannerError = null,
            pendingNotice = null,
            onSelectProduct = {},
            onSubscribe = {},
            onRestorePurchases = {},
        )
    }
}

@Preview(showBackground = true, name = "Paywall - Dark")
@Composable
private fun PaywallScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        PaywallScreenContent(
            welcomeName = "John",
            yearlyIntro = "1 week free, then $59.99 / year",
            yearlyPriceRight = "$59.99",
            monthlySubtitle = "$7.99 / month",
            monthlyPriceRight = "$7.99",
            savingsPct = 37,
            selectedId = InFaithProductIds.YEARLY,
            isProcessing = false,
            bannerError = null,
            pendingNotice = null,
            onSelectProduct = {},
            onSubscribe = {},
            onRestorePurchases = {},
        )
    }
}
