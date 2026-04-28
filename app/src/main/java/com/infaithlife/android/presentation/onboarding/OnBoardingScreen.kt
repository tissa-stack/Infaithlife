package com.infaithlife.android.presentation.onboarding

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.infaithlife.android.R
import com.infaithlife.android.ui.theme.InFaithTheme
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private enum class AlarmCtaVariant {
    EnableAlarms,
    Finish,
    OpenSettings,
}

private val OnboardingBgLight = Color(0xFFFFF7EE)
private val OnboardingBgTopLight = Color(0xFFFBEBDD)
private val OnboardingTextLight = Color(0xFF1A2240)
private val OnboardingSubLight = Color(0xFF7A6E5E)
private val OnboardingBgDark = Color(0xFF0E0E10)
private val OnboardingBgTopDark = Color(0xFF16161A)
private val OnboardingTextDark = Color(0xFFE8E5DA)
private val OnboardingSubDark = Color(0xFF9A8E78)
private val OnboardingAccent = Color(0xFFFF6A00)

@Composable
fun OnBoardingScreen(
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val darkMode = isSystemInDarkTheme()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0) { 3 }
    var notificationsGranted by remember { mutableStateOf(isNotificationPermissionGranted(context)) }
    var hasTriedEnableAlarms by remember { mutableStateOf(false) }
    var showEducationFlow by remember { mutableStateOf(false) }

    val notificationsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsGranted = granted
        scope.launch { pagerState.animateScrollToPage(2) }
    }

    val appSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        notificationsGranted = isNotificationPermissionGranted(context)
    }

    LaunchedEffect(Unit) {
        notificationsGranted = isNotificationPermissionGranted(context)
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = if (darkMode) {
                            listOf(OnboardingBgTopDark, OnboardingBgDark)
                        } else {
                            listOf(OnboardingBgTopLight, OnboardingBgLight)
                        },
                    ),
                ),
        ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            val compactHeight = maxHeight < 760.dp
            val screenWidth = maxWidth
            val horizontalPadding = if (maxWidth < 360.dp) 16.dp else 24.dp
            val canScheduleExact = canScheduleExactAlarms(context)
            val alarmVariant = when {
                notificationsGranted && canScheduleExact -> AlarmCtaVariant.Finish
                hasTriedEnableAlarms -> AlarmCtaVariant.OpenSettings
                else -> AlarmCtaVariant.EnableAlarms
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!showEducationFlow) {
                    val welcomeImageSize = if (screenWidth < 430.dp) screenWidth - 48.dp else 390.dp
                    WelcomePage(
                        compactHeight = compactHeight,
                        imageSize = welcomeImageSize,
                        darkMode = darkMode,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    TopBackBar(
                        showBack = true,
                        onBack = {
                            if (pagerState.currentPage == 0) {
                                showEducationFlow = false
                            } else {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                        },
                    )
                    DotIndicator(
                        pagerState = pagerState,
                        modifier = Modifier.padding(top = 4.dp, bottom = if (compactHeight) 12.dp else 18.dp),
                    )
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.weight(1f),
                    ) { page ->
                        val pageOffset =
                            (pagerState.currentPage - page + pagerState.currentPageOffsetFraction).absoluteValue
                        val alpha = (1f - (pageOffset * 0.18f)).coerceIn(0.82f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(alpha),
                        ) {
                            when (page) {
                                0 -> ReadAndListenPage(compactHeight = compactHeight)
                                1 -> DailyVersePage(compactHeight = compactHeight)
                                else -> PrayerAlarmsPage(compactHeight = compactHeight)
                            }
                        }
                    }
                }

                if (!showEducationFlow) {
                    PrimaryOnboardingButton(
                        text = stringResource(R.string.onb_welcome_cta),
                        onClick = { showEducationFlow = true },
                        trailingArrow = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SignInPromptRow(
                        modifier = Modifier.padding(top = 16.dp),
                        onSignIn = onNext,
                    )
                } else when (pagerState.currentPage) {
                    0 -> {
                        PrimaryOnboardingButton(
                            text = stringResource(R.string.onb_read_cta),
                            onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    1 -> {
                        PrimaryOnboardingButton(
                            text = stringResource(R.string.onb_dv_cta_primary),
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationsPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    notificationsGranted = true
                                    scope.launch { pagerState.animateScrollToPage(2) }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButtonSecondary(
                            text = stringResource(R.string.onb_dv_cta_secondary),
                            onClick = {
                                notificationsGranted = false
                                scope.launch { pagerState.animateScrollToPage(2) }
                            },
                            modifier = Modifier.padding(top = 14.dp),
                        )
                    }

                    else -> {
                        val primaryText = when (alarmVariant) {
                            AlarmCtaVariant.EnableAlarms -> stringResource(R.string.onb_alarms_cta_alarmkit)
                            AlarmCtaVariant.Finish -> stringResource(R.string.onb_alarms_cta_granted)
                            AlarmCtaVariant.OpenSettings -> stringResource(R.string.onb_alarms_cta_declined)
                        }

                        PrimaryOnboardingButton(
                            text = primaryText,
                            onClick = {
                                when (alarmVariant) {
                                    AlarmCtaVariant.EnableAlarms -> {
                                        hasTriedEnableAlarms = true
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationsPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        if (!canScheduleExactAlarms(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            val exactAlarmIntent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                            appSettingsLauncher.launch(exactAlarmIntent)
                                        }
                                        if (isNotificationPermissionGranted(context) && canScheduleExactAlarms(context)) {
                                            onNext()
                                        }
                                    }

                                    AlarmCtaVariant.Finish -> onNext()

                                    AlarmCtaVariant.OpenSettings -> {
                                        val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                        appSettingsLauncher.launch(settingsIntent)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (alarmVariant != AlarmCtaVariant.Finish) {
                            val secondary = if (alarmVariant == AlarmCtaVariant.OpenSettings) {
                                stringResource(R.string.onb_alarms_cta_declined_secondary)
                            } else {
                                stringResource(R.string.onb_alarms_cta_alarmkit_secondary)
                            }
                            TextButtonSecondary(
                                text = secondary,
                                onClick = onNext,
                                modifier = Modifier.padding(top = 14.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
        }
    }
}

@Composable
private fun WelcomePage(
    compactHeight: Boolean,
    imageSize: androidx.compose.ui.unit.Dp,
    darkMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val textColor = if (darkMode) OnboardingTextDark else OnboardingTextLight
    val subColor = if (darkMode) OnboardingSubDark else OnboardingSubLight
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(if (compactHeight) 20.dp else 32.dp))
        HeroImage(
            imageRes = R.drawable.v2_welcome,
            compactHeight = compactHeight,
            fixedSize = imageSize,
        )
        Spacer(modifier = Modifier.height(if (compactHeight) 34.dp else 44.dp))
        Text(
            text = stringResource(R.string.onb_welcome_title_multiline),
            style = MaterialTheme.typography.headlineLarge,
            color = textColor,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.onb_welcome_body),
            style = MaterialTheme.typography.bodyLarge,
            color = subColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(0.9f),
        )
    }
}

@Composable
private fun TopBackBar(
    showBack: Boolean,
    onBack: () -> Unit,
) {
    val darkMode = isSystemInDarkTheme()
    Row(
        modifier = Modifier.fillMaxWidth().height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (darkMode) Color(0xFF1C1C1F) else Color.White),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_back),
                    tint = if (darkMode) OnboardingTextDark else OnboardingTextLight,
                )
            }
        }
    }
}

@Composable
private fun DotIndicator(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val selected = pagerState.currentPage == index
            val targetWidth = if (selected) 16.dp else 8.dp
            val width by animateDpAsState(targetValue = targetWidth, animationSpec = tween(220), label = "dot_width")
            val targetAlpha = if (selected) 1f else 0.35f
            val alpha by animateFloatAsState(targetValue = targetAlpha, animationSpec = tween(220), label = "dot_alpha")
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(OnboardingAccent.copy(alpha = alpha)),
            )
        }
    }
}

@Composable
private fun ReadAndListenPage(compactHeight: Boolean) {
    val darkMode = isSystemInDarkTheme()
    val textColor = if (darkMode) OnboardingTextDark else OnboardingTextLight
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HeroImage(
            imageRes = R.drawable.v2_read_and_listen,
            compactHeight = compactHeight,
        )
        Spacer(modifier = Modifier.height(if (compactHeight) 24.dp else 32.dp))
        Text(
            text = stringResource(R.string.onb_read_title),
            style = MaterialTheme.typography.headlineLarge,
            color = textColor,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        BulletItem(text = stringResource(R.string.onb_read_b1))
        Spacer(modifier = Modifier.height(10.dp))
        BulletItem(text = stringResource(R.string.onb_read_b2))
        Spacer(modifier = Modifier.height(10.dp))
        BulletItem(text = stringResource(R.string.onb_read_b3))
    }
}

@Composable
private fun DailyVersePage(compactHeight: Boolean) {
    val darkMode = isSystemInDarkTheme()
    val textColor = if (darkMode) OnboardingTextDark else OnboardingTextLight
    val subColor = if (darkMode) OnboardingSubDark else OnboardingSubLight
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HeroImage(
            imageRes = R.drawable.v2_daily_verse,
            compactHeight = compactHeight,
        )
        Spacer(modifier = Modifier.height(if (compactHeight) 24.dp else 32.dp))
        Text(
            text = stringResource(R.string.onb_dv_title),
            style = MaterialTheme.typography.headlineLarge,
            color = textColor,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.onb_dv_body),
            style = MaterialTheme.typography.bodyMedium,
            color = subColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PrayerAlarmsPage(compactHeight: Boolean) {
    val darkMode = isSystemInDarkTheme()
    val textColor = if (darkMode) OnboardingTextDark else OnboardingTextLight
    val subColor = if (darkMode) OnboardingSubDark else OnboardingSubLight
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HeroImage(
            imageRes = R.drawable.v2_prayer_alarms,
            compactHeight = compactHeight,
        )
        Spacer(modifier = Modifier.height(if (compactHeight) 24.dp else 32.dp))
        Text(
            text = stringResource(R.string.onb_alarms_title),
            style = MaterialTheme.typography.headlineLarge,
            color = textColor,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.onb_alarms_body),
            style = MaterialTheme.typography.bodyMedium,
            color = subColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun HeroImage(
    imageRes: Int,
    compactHeight: Boolean,
    fixedSize: androidx.compose.ui.unit.Dp? = null,
) {
    Image(
        painter = painterResource(imageRes),
        contentDescription = null,
        modifier = Modifier
            .then(
                if (fixedSize != null) {
                    Modifier.size(fixedSize)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(if (compactHeight) 300.dp else 372.dp)
                },
            )
            .clip(RoundedCornerShape(2.dp)),
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun BulletItem(text: String) {
    val darkMode = isSystemInDarkTheme()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_tick_circle),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium,
            ),
            color = if (darkMode) OnboardingTextDark else OnboardingTextLight,
        )
    }
}

@Composable
private fun PrimaryOnboardingButton(
    text: String,
    onClick: () -> Unit,
    trailingArrow: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = OnboardingAccent,
            contentColor = Color.White,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
        if (trailingArrow) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.ic_arrow_next),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun TextButtonSecondary(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = OnboardingAccent,
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
        modifier = modifier.clickable(onClick = onClick),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun SignInPromptRow(
    modifier: Modifier = Modifier,
    onSignIn: () -> Unit,
) {
    val darkMode = isSystemInDarkTheme()
    val subColor = if (darkMode) OnboardingSubDark else OnboardingSubLight
    val text = buildAnnotatedString {
        append(stringResource(R.string.onb_welcome_have_account_prefix))
        append(" ")
        pushStringAnnotation(tag = "signin", annotation = "signin")
        withStyle(SpanStyle(color = OnboardingAccent, fontWeight = FontWeight.SemiBold)) {
            append(stringResource(R.string.onb_welcome_signin_action))
        }
        pop()
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
        color = subColor,
        textAlign = TextAlign.Center,
        modifier = modifier.clickable(
            indication = null,
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
        ) { onSignIn() },
    )
}

private fun isNotificationPermissionGranted(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
}

private fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    return alarmManager.canScheduleExactAlarms()
}

@Preview(showBackground = true, name = "Onboarding Light Mode")
@Composable
private fun OnBoardingScreenPreview() {
    InFaithTheme(darkTheme = false) {
        OnBoardingScreen(onNext = {})
    }
}

@Preview(showBackground = true, name = "Onboarding Dark Mode")
@Composable
private fun OnBoardingScreenPreviewDark() {
    InFaithTheme(darkTheme = true) {
        OnBoardingScreen(onNext = {})
    }
}
