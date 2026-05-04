package com.infaithlife.android.presentation.navigation

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Intent
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.infaithlife.android.R
import com.infaithlife.android.data.bible.BiblePlaybackForegroundService
import com.infaithlife.android.navigation.GuestLoginReturn
import com.infaithlife.android.presentation.guest.GuestLoginPromptOverlay
import com.infaithlife.android.presentation.alarm.AlarmSoundViewModel
import com.infaithlife.android.presentation.alarm.BlessedMomentAlarm
import com.infaithlife.android.presentation.alarm.BlessedMomentsViewModel
import com.infaithlife.android.presentation.alarm.BlessedMomentsScreen
import com.infaithlife.android.presentation.alarm.CreateBlessedMomentScreen
import com.infaithlife.android.presentation.alarm.toBlessedMomentAlarm
import com.infaithlife.android.presentation.alarm.toAlarmModel
import com.infaithlife.android.presentation.bible.screens.BibleScreen
import com.infaithlife.android.presentation.audio.AudioMiniBar
import com.infaithlife.android.presentation.calendar.CalendarScreen
import com.infaithlife.android.presentation.bible.screens.BibleBooksViewModel
import com.infaithlife.android.presentation.bible.screens.SelectBibleScreen
import com.infaithlife.android.presentation.bible.screens.SelectBibleViewModel
import com.infaithlife.android.presentation.home.ContinueListeningUi
import com.infaithlife.android.presentation.home.HomeScreen
import com.infaithlife.android.presentation.home.HomeViewModel
import com.infaithlife.android.presentation.profile.AboutLegalRoute
import com.infaithlife.android.presentation.profile.AboutScreen
import com.infaithlife.android.presentation.profile.LegalDocumentScreen
import com.infaithlife.android.presentation.profile.AllSavedVersesScreen
import com.infaithlife.android.presentation.profile.ChangeVoiceEvent
import com.infaithlife.android.presentation.profile.ChangeVoiceScreen
import com.infaithlife.android.presentation.profile.ChangeVoiceViewModel
import com.infaithlife.android.presentation.profile.EditProfileScreen
import com.infaithlife.android.presentation.profile.HelpSupportScreen
import com.infaithlife.android.presentation.profile.HelpSupportViewModel
import com.infaithlife.android.presentation.profile.ProfileMenuOption
import com.infaithlife.android.presentation.profile.PrivacySettingsScreen
import com.infaithlife.android.presentation.paywall.PaywallScreen
import com.infaithlife.android.presentation.paywall.PaywallViewModel
import com.infaithlife.android.presentation.profile.ProfileScreen
import com.infaithlife.android.presentation.profile.PrayerJournalScreen
import com.infaithlife.android.presentation.profile.PrayerJournalViewModel
import com.infaithlife.android.presentation.profile.CollectionVersesScreen
import com.infaithlife.android.presentation.profile.ProfileViewModel
import com.infaithlife.android.presentation.profile.SavedVersesScreen
import com.infaithlife.android.presentation.notification.NotificationDetailScreen
import com.infaithlife.android.presentation.notification.NotificationDetailViewModel
import com.infaithlife.android.presentation.notification.NotificationScreen
import com.infaithlife.android.presentation.notification.NotificationsViewModel
import com.infaithlife.android.presentation.onboarding.OnboardingInter

private data class HomeChapterJump(
    val bookName: String,
    val chapterNumber: Int,
)

private data class HomeListenJump(
    val bookName: String,
    val chapterNumber: Int,
    val resumePositionMs: Long,
)

private enum class BottomTab(
    @DrawableRes val unselectedDarkRes: Int,
    @DrawableRes val unselectedLightRes: Int,
    @DrawableRes val selectedIconRes: Int,
    @StringRes val titleRes: Int
) {
    Home(
        R.drawable.ic_home,
        R.drawable.ic_home_light,
        R.drawable.ic_home_selected,
        R.string.bottom_tab_home
    ),
    Bible(
        R.drawable.ic_bible,
        R.drawable.ic_bible_light,
        R.drawable.ic_bible_selected,
        R.string.bottom_tab_bible
    ),
    Devotion(
        R.drawable.ic_alarm,
        R.drawable.ic_alarm_light,
        R.drawable.ic_clock_selected,
        R.string.bottom_tab_devotion
    ),
    Profile(
        R.drawable.ic_profile,
        R.drawable.ic_profile_light,
        R.drawable.ic_profile_selected,
        R.string.bottom_tab_profile
    )
}

/**
 * Extra padding for scrollable content **inside** the area already inset by [Scaffold] content padding
 * (which clears the pill nav + optional mini player). Keep at **0** so lists sit close to the nav bar;
 * use small per-screen padding only where the last row would otherwise touch the bar edge.
 */
private val ShellScrollContentBottomInset = 0.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomNavScreen(
    profileViewModel: ProfileViewModel,
    shellViewModel: MainShellViewModel,
    homeViewModel: HomeViewModel,
    selectBibleViewModel: SelectBibleViewModel,
    bibleBooksViewModel: BibleBooksViewModel,
    onNavigateToGoogleSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val blessedMomentsViewModel: BlessedMomentsViewModel = hiltViewModel()
    val notificationsViewModel: NotificationsViewModel = hiltViewModel()
    val notificationDetailViewModel: NotificationDetailViewModel = hiltViewModel()
    val alarmSoundViewModel: AlarmSoundViewModel = hiltViewModel()
    val changeVoiceViewModel: ChangeVoiceViewModel = hiltViewModel()
    val helpSupportViewModel: HelpSupportViewModel = hiltViewModel()
    val prayerJournalViewModel: PrayerJournalViewModel = hiltViewModel()
    val profileUi by profileViewModel.uiState.collectAsStateWithLifecycle()
    val homeUi by homeViewModel.uiState.collectAsStateWithLifecycle()
    val changeVoiceUi by changeVoiceViewModel.uiState.collectAsStateWithLifecycle()
    val helpSupportUi by helpSupportViewModel.uiState.collectAsStateWithLifecycle()
    val journalEntries by prayerJournalViewModel.entries.collectAsStateWithLifecycle()
    val savedVersePlayback by profileViewModel.savedVersePlayback.collectAsStateWithLifecycle()
    val isGuest by shellViewModel.isGuest.collectAsStateWithLifecycle()
    val hasFullAudio by shellViewModel.hasFullAudio.collectAsStateWithLifecycle()
    val showPaywall by shellViewModel.showPaywall.collectAsStateWithLifecycle()
    val unreadNotificationCount by shellViewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val bibleUi by bibleBooksViewModel.uiState.collectAsStateWithLifecycle()
    val bibleAudioPositionMs by bibleBooksViewModel.audioPositionMs.collectAsStateWithLifecycle()
    val bibleAudioDurationMs by bibleBooksViewModel.audioPlayerReportedDurationMs.collectAsStateWithLifecycle()
    val bibleAudioIsPlaying by bibleBooksViewModel.audioIsPlaying.collectAsStateWithLifecycle()
    val miniPlayerTitle by bibleBooksViewModel.miniPlayerTitle.collectAsStateWithLifecycle()
    val miniPlayerSubtitle by bibleBooksViewModel.miniPlayerSubtitle.collectAsStateWithLifecycle()
    val bibleTimerRunning by bibleBooksViewModel.isTimerRunning.collectAsStateWithLifecycle()
    val bibleTimerRemainingMs by bibleBooksViewModel.timerRemainingMs.collectAsStateWithLifecycle()
    val listenSessionActive = remember(
        bibleUi.audioBookNumber,
        bibleUi.audioChapterNumber,
        bibleUi.audioLoading,
        bibleUi.audioUrl,
        bibleAudioIsPlaying,
        bibleAudioDurationMs,
        bibleAudioPositionMs,
    ) {
        bibleBooksViewModel.hasMiniBarSession()
    }
    val bibleNotificationPositionChunk = bibleAudioPositionMs / 5000L
    val lifecycleOwner = LocalLifecycleOwner.current
    val alarmModels by blessedMomentsViewModel.alarms.collectAsStateWithLifecycle()
    val alarmMutationLoading by blessedMomentsViewModel.alarmMutationLoading.collectAsStateWithLifecycle()
    val blessedAlarms = remember(alarmModels) { alarmModels.map { it.toBlessedMomentAlarm() } }
    val selectBibleUi by selectBibleViewModel.uiState.collectAsStateWithLifecycle()
    val initialBottomTab = remember {
        when (shellViewModel.peekGuestLoginReturn()) {
            GuestLoginReturn.AlarmTab -> BottomTab.Devotion
            GuestLoginReturn.ProfileTab -> BottomTab.Profile
            GuestLoginReturn.CollectionTab -> BottomTab.Home
            GuestLoginReturn.Notifications -> BottomTab.Home
            GuestLoginReturn.BibleTab -> BottomTab.Bible
            is GuestLoginReturn.BibleDownload -> BottomTab.Bible
            null -> BottomTab.Home
        }
    }
    // Persist current tab across configuration changes (e.g. rotation).
    // Using rememberSaveable prevents resetting to Home when the activity is recreated.
    var selectedTab by rememberSaveable { mutableStateOf(initialBottomTab) }
    var showNotifications by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    var notificationDetailId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedBibleVersion by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingHomeChapterJump by rememberSaveable {
        mutableStateOf<HomeChapterJump?>(null)
    }
    var pendingHomeListenJump by rememberSaveable {
        mutableStateOf<HomeListenJump?>(null)
    }
    var homeLaunchedBibleFlow by rememberSaveable { mutableStateOf(false) }
    val continueListeningEntry = remember(
        bibleUi.audioBookNumber,
        bibleUi.audioChapterNumber,
        bibleUi.audioDurationMs,
        bibleAudioPositionMs,
        bibleUi.books,
    ) {
        val bookNumber = bibleUi.audioBookNumber ?: return@remember null
        val chapter = bibleUi.audioChapterNumber ?: return@remember null
        val duration = bibleUi.audioDurationMs.takeIf { it > 0L } ?: return@remember null
        val resume = bibleAudioPositionMs.coerceAtLeast(0L).coerceAtMost(duration)
        val progress = (resume.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        if (progress >= 0.95f) return@remember null
        val remainingMs = (duration - resume).coerceAtLeast(0L)
        val remainingLabel = if (remainingMs >= 60_000L) {
            "${(remainingMs + 59_999L) / 60_000L} min left"
        } else {
            "${(remainingMs / 1000L).coerceAtLeast(1L)}s left"
        }
        val bookName = bibleUi.books.firstOrNull { it.sortOrder == bookNumber }?.name ?: return@remember null
        ContinueListeningUi(
            bookName = bookName,
            chapterNumber = chapter,
            progress = progress.coerceAtLeast(0.03f),
            remainingLabel = remainingLabel,
            resumePositionMs = resume,
        )
    }
    val keepResumeAfterMiniBarClose = !isGuest && hasFullAudio

    LaunchedEffect(isGuest, homeUi.bibleResumePolicyResolved, hasFullAudio) {
        if (!homeUi.bibleResumePolicyResolved) return@LaunchedEffect
        val allowPersistedResume = !isGuest && hasFullAudio
        bibleBooksViewModel.applyCrossSessionPlaybackMemoryPolicy(allowPersistedResume)
    }

    LaunchedEffect(Unit) {
        bibleBooksViewModel.audioPreviewEnded.collect {
            shellViewModel.openPaywall()
        }
    }

    LaunchedEffect(showPaywall, hasFullAudio) {
        if (showPaywall && hasFullAudio) {
            shellViewModel.dismissPaywall()
        }
    }

    var homeLaunchedSavedVersesFlow by rememberSaveable { mutableStateOf(false) }
    // Default false: Bible tab goes directly to the reader, not the picker.
    // showSelectBibleScreen is only set to true by the top-right version button in BibleScreen.
    var showSelectBibleScreen by rememberSaveable { mutableStateOf(false) }

    // Auto-select the first (default) Bible version when none has been chosen yet.
    // Versions are cached in Room so this fires almost instantly on every launch.
    LaunchedEffect(selectBibleUi.catalogBibles) {
        if (selectedBibleVersion == null && selectBibleUi.catalogBibles.isNotEmpty()) {
            selectedBibleVersion = selectBibleUi.catalogBibles.minByOrNull { it.sortOrder }?.shortName
        }
    }
    var showCreateBlessedMoment by rememberSaveable { mutableStateOf(false) }
    var showPrayerJournal by rememberSaveable { mutableStateOf(false) }
    var prayerJournalFromProfile by rememberSaveable { mutableStateOf(false) }
    var editingBlessedAlarmId by rememberSaveable { mutableStateOf<String?>(null) }
    var showEditProfile by rememberSaveable { mutableStateOf(false) }
    var showChangeVoice by rememberSaveable { mutableStateOf(false) }
    var showPrivacySettings by rememberSaveable { mutableStateOf(false) }
    var showHelpSupport by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var aboutLegalKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showSavedVerses by rememberSaveable { mutableStateOf(false) }
    var showAllSavedVerses by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(showSavedVerses) {
        if (!showSavedVerses) {
            profileViewModel.closeCollectionDetail()
        } else {
            profileViewModel.refreshSavedContentFromServer()
        }
    }
    var guestLoginGate by remember { mutableStateOf<GuestLoginReturn?>(null) }
    var guestResumeApply by remember { mutableStateOf<GuestLoginReturn?>(null) }
    var openNotificationsAfterSignIn by remember { mutableStateOf(false) }
    var pendingBibleAutoDownloadId by rememberSaveable { mutableStateOf<String?>(null) }
    var previousIsGuest by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var notificationPromptAttempted by rememberSaveable { mutableStateOf(false) }
    var pendingAlarmSave by remember { mutableStateOf<BlessedMomentAlarm?>(null) }
    var pendingAlarmEnableId by remember { mutableStateOf<String?>(null) }
    var notificationPermissionToastShown by rememberSaveable { mutableStateOf(false) }
    var exactAlarmPermissionToastShown by rememberSaveable { mutableStateOf(false) }
    var alarmNotificationPermissionRequestedOnce by rememberSaveable { mutableStateOf(false) }
    val isDark = isSystemInDarkTheme()
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* User made their choice; result is stored by the system. */ }
    val alarmNotificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            pendingAlarmSave = null
            pendingAlarmEnableId = null
            if (!notificationPermissionToastShown) {
                notificationPermissionToastShown = true
                Toast.makeText(
                    context,
                    "Notification permission is required for alarm services.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            return@rememberLauncherForActivityResult
        }
        notificationPermissionToastShown = false
        val pendingSave = pendingAlarmSave
        val pendingEnable = pendingAlarmEnableId
        pendingAlarmSave = null
        pendingAlarmEnableId = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            val canScheduleExact = alarmManager?.canScheduleExactAlarms() == true
            if (!canScheduleExact) {
                if (!exactAlarmPermissionToastShown) {
                    exactAlarmPermissionToastShown = true
                    Toast.makeText(
                        context,
                        "Exact alarm permission is required for alarm services.",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                context.startActivity(intent)
                return@rememberLauncherForActivityResult
            }
        }
        exactAlarmPermissionToastShown = false
        pendingSave?.let { pending ->
            val model = if (editingBlessedAlarmId != null) pending.copy(id = editingBlessedAlarmId!!).toAlarmModel()
            else pending.toAlarmModel()
            blessedMomentsViewModel.save(model) {
                editingBlessedAlarmId = null
                showCreateBlessedMoment = false
            }
            return@rememberLauncherForActivityResult
        }
        pendingEnable?.let { blessedMomentsViewModel.setEnabled(it, true) }
    }
    val exactAlarmSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        // User may come back without enabling permission; enforce check again on next save tap.
    }

    fun canScheduleExactAlarmsNow(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun hasNotificationPermissionNow(): Boolean {
        val appNotificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return appNotificationsEnabled
        val runtimeGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        return runtimeGranted && appNotificationsEnabled
    }

    fun disableEnabledAlarmsIfNotificationsOff() {
        if (!hasNotificationPermissionNow()) {
            blessedAlarms
                .asSequence()
                .filter { it.enabled }
                .forEach { alarm ->
                    blessedMomentsViewModel.setEnabled(alarm.id, false)
                }
        }
    }

    fun currentActivityOrNull(): Activity? {
        var c = context
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }

    fun canShowNotificationRuntimePromptAgain(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val activity = currentActivityOrNull() ?: return false
        return ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.POST_NOTIFICATIONS,
        )
    }

    fun continueSavingAlarm(alarm: BlessedMomentAlarm) {
        val model = if (editingBlessedAlarmId != null) alarm.copy(id = editingBlessedAlarmId!!).toAlarmModel()
        else alarm.toAlarmModel()
        blessedMomentsViewModel.save(model) {
            editingBlessedAlarmId = null
            showCreateBlessedMoment = false
        }
    }

    fun continueEnablingAlarm(alarmId: String) {
        blessedMomentsViewModel.setEnabled(alarmId, true)
    }

    fun ensurePermissionsThenSaveAlarm(alarm: BlessedMomentAlarm) {
        if (!hasNotificationPermissionNow()) {
            pendingAlarmSave = alarm
            pendingAlarmEnableId = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val status = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                )
                if (status != PackageManager.PERMISSION_GRANTED) {
                    val canPrompt = !alarmNotificationPermissionRequestedOnce || canShowNotificationRuntimePromptAgain()
                    if (canPrompt) {
                        alarmNotificationPermissionRequestedOnce = true
                        alarmNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        return
                    }
                }
            }
            if (!notificationPermissionToastShown) {
                notificationPermissionToastShown = true
                Toast.makeText(
                    context,
                    "Notification permission is required for alarm services.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            context.startActivity(settingsIntent)
            return
        }
        notificationPermissionToastShown = false

        if (!canScheduleExactAlarmsNow()) {
            pendingAlarmSave = null
            pendingAlarmEnableId = null
            if (!exactAlarmPermissionToastShown) {
                exactAlarmPermissionToastShown = true
                Toast.makeText(
                    context,
                    "Exact alarm permission is required for alarm services.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                exactAlarmSettingsLauncher.launch(intent)
            }
            return
        }
        exactAlarmPermissionToastShown = false

        pendingAlarmSave = null
        pendingAlarmEnableId = null
        continueSavingAlarm(alarm)
    }

    fun ensurePermissionsThenEnableAlarm(alarmId: String) {
        if (!hasNotificationPermissionNow()) {
            pendingAlarmEnableId = alarmId
            pendingAlarmSave = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val status = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                )
                if (status != PackageManager.PERMISSION_GRANTED) {
                    val canPrompt = !alarmNotificationPermissionRequestedOnce || canShowNotificationRuntimePromptAgain()
                    if (canPrompt) {
                        alarmNotificationPermissionRequestedOnce = true
                        alarmNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        return
                    }
                }
            }
            if (!notificationPermissionToastShown) {
                notificationPermissionToastShown = true
                Toast.makeText(
                    context,
                    "Notification permission is required for alarm services.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            context.startActivity(settingsIntent)
            return
        }
        notificationPermissionToastShown = false

        if (!canScheduleExactAlarmsNow()) {
            pendingAlarmEnableId = null
            pendingAlarmSave = null
            if (!exactAlarmPermissionToastShown) {
                exactAlarmPermissionToastShown = true
                Toast.makeText(
                    context,
                    "Exact alarm permission is required for alarm services.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                exactAlarmSettingsLauncher.launch(intent)
            }
            return
        }
        exactAlarmPermissionToastShown = false

        pendingAlarmEnableId = null
        pendingAlarmSave = null
        continueEnablingAlarm(alarmId)
    }

    LaunchedEffect(isGuest) {
        val previous = previousIsGuest
        previousIsGuest = isGuest

        if (isGuest) {
            bibleBooksViewModel.stopAudio()
            notificationPromptAttempted = false
            return@LaunchedEffect
        }
        // Ask once after user is signed in. This covers first install + first Google login
        // and still avoids guest prompt.
        if (notificationPromptAttempted && previous == false) return@LaunchedEffect

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val status = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            )
            if (status != PackageManager.PERMISSION_GRANTED) {
                notificationPromptAttempted = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    DisposableEffect(lifecycleOwner, shellViewModel, selectedTab, isGuest) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                lifecycleOwner.lifecycleScope.launch {
                    shellViewModel.consumeGuestLoginReturn()?.let { guestResumeApply = it }
                    shellViewModel.refreshSessionThenUnreadCount(isGuest)
                    if (!isGuest) {
                        disableEnabledAlarmsIfNotificationsOff()
                    }
                    if (selectedTab == BottomTab.Profile && !isGuest) {
                        bibleBooksViewModel.awaitPendingEngagementViewUploads()
                        profileViewModel.refreshActivityStats()
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isGuest, blessedAlarms) {
        if (!isGuest) {
            disableEnabledAlarmsIfNotificationsOff()
        }
    }

    // Keep Bible audio playing across tab switches/background. User controls playback explicitly.

    LaunchedEffect(
        bibleTimerRunning,
        bibleTimerRemainingMs,
        listenSessionActive,
        bibleUi.audioBookNumber,
        bibleUi.audioChapterNumber,
        bibleUi.books,
        bibleAudioIsPlaying,
        bibleNotificationPositionChunk,
    ) {
        val shouldRunForeground = bibleTimerRunning || listenSessionActive
        val timerText = bibleTimerRemainingMs?.let { ms ->
            val totalSec = (ms / 1000L).coerceAtLeast(0L)
            val mm = totalSec / 60L
            val ss = totalSec % 60L
            String.format("Timer remaining %02d:%02d", mm, ss)
        }.orEmpty()
        if (shouldRunForeground) {
            val activeBookName = bibleUi.audioBookNumber?.let { bn ->
                bibleUi.books.firstOrNull { it.sortOrder == bn }?.name
            }.orEmpty()
            BiblePlaybackForegroundService.start(
                context = context,
                timerText = timerText,
                bookName = activeBookName,
                chapterNumber = bibleUi.audioChapterNumber ?: -1,
                isPlaying = bibleAudioIsPlaying,
                sessionToken = bibleBooksViewModel.audioPlayer.sessionCompatToken(),
            )
        } else {
            BiblePlaybackForegroundService.stop(context)
        }
    }

    LaunchedEffect(selectedTab, isGuest) {
        if (selectedTab == BottomTab.Profile && !isGuest) {
            bibleBooksViewModel.awaitPendingEngagementViewUploads()
            profileViewModel.refreshActivityStats()
        }
    }

    LaunchedEffect(showNotifications, isGuest) {
        if (showNotifications) {
            if (!isGuest) {
                notificationsViewModel.loadInitial()
            }
            shellViewModel.refreshSessionThenUnreadCount(isGuest)
        } else {
            notificationDetailId = null
        }
    }

    LaunchedEffect(isGuest, selectedTab) {
        if (!isGuest) return@LaunchedEffect
        val disallowed = when (selectedTab) {
            BottomTab.Devotion, BottomTab.Profile -> true
            else -> false
        }
        if (disallowed) {
            selectedTab = BottomTab.Home
            showCreateBlessedMoment = false
            showPrayerJournal = false
            editingBlessedAlarmId = null
            showEditProfile = false
            showChangeVoice = false
            showPrivacySettings = false
            showHelpSupport = false
            showAbout = false
            aboutLegalKey = null
            showSavedVerses = false
            showAllSavedVerses = false
            showCalendar = false
            showNotifications = false
            notificationDetailId = null
            showSelectBibleScreen = false
        }
    }

    LaunchedEffect(guestResumeApply) {
        val p = guestResumeApply ?: return@LaunchedEffect
        guestResumeApply = null
        when (p) {
            GuestLoginReturn.AlarmTab -> selectedTab = BottomTab.Devotion
            GuestLoginReturn.ProfileTab -> selectedTab = BottomTab.Profile
            GuestLoginReturn.CollectionTab -> selectedTab = BottomTab.Home
            GuestLoginReturn.Notifications -> {
                selectedTab = BottomTab.Home
                openNotificationsAfterSignIn = true
            }
            GuestLoginReturn.BibleTab -> {
                selectedTab = BottomTab.Bible
                showSelectBibleScreen = false
            }
            is GuestLoginReturn.BibleDownload -> {
                selectedTab = BottomTab.Bible
                showSelectBibleScreen = true   // open picker so user can download the blocked bible
                pendingBibleAutoDownloadId = p.bibleId
            }
        }
    }

    LaunchedEffect(isGuest) {
        if (isGuest) openNotificationsAfterSignIn = false
    }

    LaunchedEffect(openNotificationsAfterSignIn, isGuest) {
        if (openNotificationsAfterSignIn && !isGuest) {
            openNotificationsAfterSignIn = false
            showNotifications = true
        }
    }

    LaunchedEffect(changeVoiceViewModel) {
        changeVoiceViewModel.events.collect { event ->
            when (event) {
                is ChangeVoiceEvent.Saved -> {
                    if (event.maleVoiceComingSoon) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.profile_change_voice_male_coming_soon),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    showChangeVoice = false
                }
            }
        }
    }

    LaunchedEffect(showAbout) {
        if (!showAbout) aboutLegalKey = null
    }

    // While a Bible listen session exists (mini-bar) or the sleep timer is active, device back
    // should background the app from anywhere in the main shell instead of finishing the
    // activity — otherwise [BibleBooksViewModel.onCleared] releases ExoPlayer and playback stops.
    // Calendar overlay: back returns to Home instead of leaving the app.
    val interceptBackToBackground = bibleTimerRunning || listenSessionActive
    BackHandler(enabled = showCalendar || interceptBackToBackground) {
        if (showCalendar) {
            showCalendar = false
            selectedTab = BottomTab.Home
        } else {
            currentActivityOrNull()?.moveTaskToBack(true)
        }
    }

    // Profile uses overlay flags (not NavController); system back must pop these instead of exiting the app.
    val profileInnerScreensOpen =
        selectedTab == BottomTab.Profile &&
            !isGuest &&
            (
                showEditProfile ||
                    showChangeVoice ||
                    showPrivacySettings ||
                    showHelpSupport ||
                    showAbout ||
                    showSavedVerses ||
                    (showPrayerJournal && prayerJournalFromProfile)
                )
    BackHandler(
        enabled = profileInnerScreensOpen && !interceptBackToBackground && !showCalendar,
    ) {
        when {
            showSavedVerses && profileUi.openCollectionDetail != null -> {
                profileViewModel.closeCollectionDetail()
                if (homeLaunchedSavedVersesFlow) {
                    showSavedVerses = false
                    showAllSavedVerses = false
                    homeLaunchedSavedVersesFlow = false
                    selectedTab = BottomTab.Home
                }
            }
            showSavedVerses && showAllSavedVerses -> {
                if (homeLaunchedSavedVersesFlow) {
                    showSavedVerses = false
                    showAllSavedVerses = false
                    homeLaunchedSavedVersesFlow = false
                    selectedTab = BottomTab.Home
                } else {
                    showAllSavedVerses = false
                }
            }
            showSavedVerses -> {
                showSavedVerses = false
                showAllSavedVerses = false
                if (homeLaunchedSavedVersesFlow) {
                    homeLaunchedSavedVersesFlow = false
                    selectedTab = BottomTab.Home
                }
            }
            showAbout && aboutLegalKey != null -> aboutLegalKey = null
            showAbout -> showAbout = false
            showHelpSupport -> showHelpSupport = false
            showPrivacySettings -> showPrivacySettings = false
            showChangeVoice -> showChangeVoice = false
            showEditProfile -> showEditProfile = false
            showPrayerJournal && prayerJournalFromProfile -> {
                showPrayerJournal = false
                prayerJournalFromProfile = false
            }
        }
    }

    val miniBarVisible = listenSessionActive
    val miniBarProgress = if (bibleAudioDurationMs > 0L) {
        (bibleAudioPositionMs.toFloat() / bibleAudioDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            // Journal is full-screen over content; keeping the tab bar slot reserves a tall
            // [innerPadding.bottom] so a large empty band sits above the IME. Hide bar while open.
            if (!showPrayerJournal) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 15.dp)
                        .navigationBarsPadding(),
                ) {
                    AnimatedVisibility(
                        visible = miniBarVisible,
                        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                    ) {
                        AudioMiniBar(
                            title = miniPlayerTitle.ifBlank { "Bible Audio" },
                            subtitle = miniPlayerSubtitle,
                            progress = miniBarProgress,
                            isPlaying = bibleAudioIsPlaying,
                            onTap = {
                                val bookNumber = bibleUi.audioBookNumber ?: return@AudioMiniBar
                                val chapter = bibleUi.audioChapterNumber ?: return@AudioMiniBar
                                val bookName =
                                    bibleUi.books.firstOrNull { it.sortOrder == bookNumber }?.name ?: "Bible"
                                val resumePositionMs = bibleBooksViewModel.currentAudioPositionMs()
                                pendingHomeChapterJump = null
                                pendingHomeListenJump = HomeListenJump(
                                    bookName = bookName,
                                    chapterNumber = chapter,
                                    resumePositionMs = resumePositionMs,
                                )
                                homeLaunchedBibleFlow = false
                                selectedTab = BottomTab.Bible
                            },
                            onPlayPause = { bibleBooksViewModel.toggleMiniBarPlayPause() },
                            onStop = {
                                bibleBooksViewModel.stopAudio(
                                    clearCurrentChapterResume = !keepResumeAfterMiniBarClose
                                )
                            },
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    Card(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(40.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                        tonalElevation = 0.dp
                    ) {
                        BottomTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    showCalendar = false
                                    showNotifications = false
                                    if (isGuest) {
                                        val gate = when (tab) {
                                            BottomTab.Devotion -> GuestLoginReturn.AlarmTab
                                            BottomTab.Profile -> GuestLoginReturn.ProfileTab
                                            else -> null
                                        }
                                        if (gate != null) {
                                            guestLoginGate = gate
                                            return@NavigationBarItem
                                        }
                                    }
                                    selectedTab = tab
                                    if (tab != BottomTab.Devotion) {
                                        showCreateBlessedMoment = false
                                        showPrayerJournal = false
                                        editingBlessedAlarmId = null
                                    }
                                    if (tab != BottomTab.Profile) {
                                        showEditProfile = false
                                        showChangeVoice = false
                                        showPrivacySettings = false
                                        showHelpSupport = false
                                        showAbout = false
                                        aboutLegalKey = null
                                        showSavedVerses = false
                                        showAllSavedVerses = false
                                    }
                                },
                                icon = {
                                    val iconRes = when {
                                        selected -> tab.selectedIconRes
                                        isDark -> tab.unselectedDarkRes
                                        else -> tab.unselectedLightRes
                                    }
                                    val labelColor = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            painter = painterResource(iconRes),
                                            contentDescription = stringResource(tab.titleRes),
                                            tint = Color.Unspecified,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier=Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(tab.titleRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = labelColor
                                        )
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.Unspecified,
                                    unselectedIconColor = Color.Unspecified,
                                    indicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                                )
                            )
                        }
                    }
                }
            }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
            when {
                showCalendar -> CalendarScreen(contentBottomPadding = ShellScrollContentBottomInset)
                showNotifications && notificationDetailId != null -> NotificationDetailScreen(
                    notificationId = notificationDetailId!!,
                    viewModel = notificationDetailViewModel,
                    onBack = { notificationDetailId = null },
                    onUnreadCountsChanged = { shellViewModel.refreshUnreadNotificationCount(isGuest) },
                    onMarkedRead = { id -> notificationsViewModel.markReadLocally(id) },
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                showNotifications -> NotificationScreen(
                    viewModel = notificationsViewModel,
                    isGuest = isGuest,
                    headerUnreadCount = unreadNotificationCount,
                    onBack = { showNotifications = false },
                    onUnreadCountsChanged = { shellViewModel.refreshUnreadNotificationCount(isGuest) },
                    onOpenNotificationDetail = { notificationDetailId = it.id },
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                selectedTab == BottomTab.Home -> HomeScreen(
                    viewModel = homeViewModel,
                    unreadNotificationCount = unreadNotificationCount,
                    continueListeningEntry = continueListeningEntry,
                    onOpenCalendar = { showCalendar = true },
                    onOpenNotifications = {
                        if (isGuest) {
                            guestLoginGate = GuestLoginReturn.Notifications
                        } else {
                            showNotifications = true
                        }
                    },
                    onOpenDailyVerseChapter = { bookName, chapterNumber ->
                        showCalendar = false
                        showNotifications = false
                        showCreateBlessedMoment = false
                        showPrayerJournal = false
                        editingBlessedAlarmId = null
                        showEditProfile = false
                        showChangeVoice = false
                        showPrivacySettings = false
                        showHelpSupport = false
                        showAbout = false
                        aboutLegalKey = null
                        showSavedVerses = false
                        showAllSavedVerses = false
                        homeLaunchedSavedVersesFlow = false
                        homeLaunchedBibleFlow = true
                        selectedTab = BottomTab.Bible
                        showSelectBibleScreen = false
                        pendingHomeListenJump = null
                        pendingHomeChapterJump = HomeChapterJump(
                            bookName = bookName,
                            chapterNumber = chapterNumber,
                        )
                    },
                    onOpenContinueListening = { bookName, chapterNumber, resumePositionMs ->
                        showCalendar = false
                        showNotifications = false
                        showCreateBlessedMoment = false
                        showPrayerJournal = false
                        editingBlessedAlarmId = null
                        showEditProfile = false
                        showChangeVoice = false
                        showPrivacySettings = false
                        showHelpSupport = false
                        showAbout = false
                        aboutLegalKey = null
                        showSavedVerses = false
                        showAllSavedVerses = false
                        homeLaunchedSavedVersesFlow = false
                        homeLaunchedBibleFlow = true
                        selectedTab = BottomTab.Bible
                        showSelectBibleScreen = false
                        pendingHomeChapterJump = null
                        pendingHomeListenJump = HomeListenJump(
                            bookName = bookName,
                            chapterNumber = chapterNumber,
                            resumePositionMs = resumePositionMs,
                        )
                    },
                    onOpenSavedVerses = {
                        if (isGuest) {
                            guestLoginGate = GuestLoginReturn.ProfileTab
                        } else {
                            showCalendar = false
                            showNotifications = false
                            showCreateBlessedMoment = false
                            showPrayerJournal = false
                            editingBlessedAlarmId = null
                            showEditProfile = false
                            showChangeVoice = false
                            showPrivacySettings = false
                            showHelpSupport = false
                            showAbout = false
                            aboutLegalKey = null
                            showAllSavedVerses = false
                            homeLaunchedBibleFlow = false
                            homeLaunchedSavedVersesFlow = true
                            showSavedVerses = true
                            selectedTab = BottomTab.Profile
                        }
                    },
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                // Version picker — opened only when user taps the top-right version button
                selectedTab == BottomTab.Bible && showSelectBibleScreen ->
                    SelectBibleScreen(
                        viewModel = selectBibleViewModel,
                        onBack = { showSelectBibleScreen = false },
                        onBibleSelected = { bible ->
                            selectedBibleVersion = bible.shortName
                            showSelectBibleScreen = false
                        },
                        onReadOnline = { bible ->
                            selectedBibleVersion = bible.shortName
                            showSelectBibleScreen = false
                        },
                        isGuest = isGuest,
                        onGuestDownloadBlocked = { bibleId ->
                            guestLoginGate = GuestLoginReturn.BibleDownload(bibleId)
                        },
                        pendingAutoDownloadBibleId = pendingBibleAutoDownloadId,
                        onConsumedPendingAutoDownload = { pendingBibleAutoDownloadId = null },
                        contentBottomPadding = ShellScrollContentBottomInset,
                    )
                // Versions still loading from cache on very first install — show a brief spinner
                selectedTab == BottomTab.Bible && selectedBibleVersion == null ->
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                // Main reader — shown immediately since books are prefetched from Room cache
                selectedTab == BottomTab.Bible -> BibleScreen(
                    bibleBooksViewModel = bibleBooksViewModel,
                    selectedBibleShortName = selectedBibleVersion!!,
                    onBack = {
                        showNotifications = false
                        selectedTab = BottomTab.Home
                    },
                    onOpenSelectBible = { showSelectBibleScreen = true },
                    bibleCollections = profileUi.verseCollections,
                    onCreateBibleCollection = { name, cb ->
                        profileViewModel.createVerseCollection(name, cb)
                    },
                    onSaveVerseToCollection = { verseId, collectionId, cb ->
                        profileViewModel.addVerseToCollection(collectionId, verseId, "", cb)
                    },
                    isGuest = isGuest,
                    onGuestRequireLogin = { guestLoginGate = GuestLoginReturn.BibleTab },
                    homeChapterJump = pendingHomeChapterJump?.let { it.bookName to it.chapterNumber },
                    onHomeChapterJumpConsumed = { pendingHomeChapterJump = null },
                    homeListenJump = pendingHomeListenJump?.let {
                        Triple(it.bookName, it.chapterNumber, it.resumePositionMs)
                    },
                    onHomeListenJumpConsumed = { pendingHomeListenJump = null },
                    preferBackToHomeOnEntry = homeLaunchedBibleFlow,
                    onHomeLaunchHandled = { homeLaunchedBibleFlow = false },
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                selectedTab == BottomTab.Devotion && !isGuest && showCreateBlessedMoment -> {
                    val editingId = editingBlessedAlarmId
                    val alarmBeingEdited =
                        editingId?.let { id -> blessedAlarms.find { it.id == id } }
                    key(editingId ?: "new_blessed_moment") {
                        CreateBlessedMomentScreen(
                            initialAlarm = alarmBeingEdited,
                            alarmSoundViewModel = alarmSoundViewModel,
                            mutationLoading = alarmMutationLoading,
                            onBack = {
                                if (!alarmMutationLoading) {
                                    showCreateBlessedMoment = false
                                    editingBlessedAlarmId = null
                                }
                            },
                            onSave = { saved ->
                                ensurePermissionsThenSaveAlarm(saved)
                            },
                            onDelete = if (editingId != null) {
                                {
                                    blessedMomentsViewModel.delete(editingId) {
                                        editingBlessedAlarmId = null
                                        showCreateBlessedMoment = false
                                    }
                                }
                            } else {
                                null
                            },
                            contentBottomPadding = ShellScrollContentBottomInset,
                        )
                    }
                }
                (selectedTab == BottomTab.Devotion || selectedTab == BottomTab.Profile) && !isGuest && showPrayerJournal -> PrayerJournalScreen(
                    entries = journalEntries,
                    onBack = {
                        showPrayerJournal = false
                        if (prayerJournalFromProfile) selectedTab = BottomTab.Profile
                        prayerJournalFromProfile = false
                    },
                    onCreateNew = prayerJournalViewModel::createDraft,
                    onSaveDraft = prayerJournalViewModel::scheduleAutosave,
                    onDeleteEntry = prayerJournalViewModel::deleteEntry,
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                selectedTab == BottomTab.Devotion && !isGuest -> BlessedMomentsScreen(
                    alarms = blessedAlarms,
                    onAlarmEnabledChange = { id, enabled ->
                        if (!enabled) {
                            blessedMomentsViewModel.setEnabled(id, false)
                        } else {
                            ensurePermissionsThenEnableAlarm(id)
                        }
                    },
                    onAddBlessedMoment = {
                        showPrayerJournal = false
                        editingBlessedAlarmId = null
                        showCreateBlessedMoment = true
                    },
                    onOpenJournal = {
                        showCreateBlessedMoment = false
                        editingBlessedAlarmId = null
                        prayerJournalFromProfile = false
                        showPrayerJournal = true
                    },
                    hasJournalEntries = journalEntries.isNotEmpty(),
                    onAlarmClick = { alarm ->
                        showPrayerJournal = false
                        editingBlessedAlarmId = alarm.id
                        showCreateBlessedMoment = true
                    },
                    listMutationLoading = alarmMutationLoading,
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                selectedTab == BottomTab.Profile && !isGuest && showSavedVerses && profileUi.openCollectionDetail != null ->
                    CollectionVersesScreen(
                        collection = profileUi.openCollectionDetail!!,
                        verses = profileUi.collectionDetailVerses,
                        loading = profileUi.collectionDetailLoading,
                        mutating = profileUi.collectionDetailMutating,
                        error = profileUi.collectionDetailError,
                        savedVerseAudio = profileUi.savedVerseAudio,
                        savedVersePlayback = savedVersePlayback,
                        onBack = {
                            profileViewModel.closeCollectionDetail()
                            if (homeLaunchedSavedVersesFlow) {
                                showSavedVerses = false
                                showAllSavedVerses = false
                                homeLaunchedSavedVersesFlow = false
                                selectedTab = BottomTab.Home
                            }
                        },
                        onRemoveVerseFromCollection = { profileViewModel.removeVerseFromCollection(it) },
                        onDeleteCollection = { profileViewModel.deleteOpenCollection() },
                        onEnsureVerseAudio = { profileViewModel.ensureVerseAudioLoaded(it) },
                        onToggleVersePlayback = { profileViewModel.toggleSavedVersePlayback(it) },
                        contentBottomPadding = ShellScrollContentBottomInset,
                    )
                selectedTab == BottomTab.Profile && !isGuest && showSavedVerses && showAllSavedVerses -> AllSavedVersesScreen(
                    verses = profileUi.allSavedVerses,
                    collections = profileUi.verseCollections,
                    loading = profileUi.allSavedVersesLoading,
                    mutating = profileUi.savedVersesMutating || profileUi.collectionsMutating,
                    error = profileUi.savedVersesError,
                    searchQuery = profileUi.savedVersesSearchQuery,
                    appliedFilters = profileUi.savedVersesFilters,
                    filterLanguageOptions = profileUi.savedVersesFilterLanguages,
                    filterVersionOptions = profileUi.savedVersesFilterVersions,
                    filterChapterNumbers = profileUi.savedVersesFilterChapters,
                    savedVerseAudio = profileUi.savedVerseAudio,
                    savedVersePlayback = savedVersePlayback,
                    onBack = {
                        if (homeLaunchedSavedVersesFlow) {
                            showSavedVerses = false
                            showAllSavedVerses = false
                            homeLaunchedSavedVersesFlow = false
                            selectedTab = BottomTab.Home
                        } else {
                            showAllSavedVerses = false
                        }
                    },
                    createCollectionNamed = { name, cb ->
                        profileViewModel.createVerseCollection(name, cb)
                    },
                    onAddVersesToCollection = { collectionId, verseIds, cb ->
                        profileViewModel.addVersesToCollection(collectionId, verseIds, "", cb)
                    },
                    onFilterClick = { },
                    onSearchQueryChange = { profileViewModel.setSavedVersesSearchQuery(it) },
                    onFiltersApplied = { profileViewModel.applySavedVersesFilters(it) },
                    onUnsaveVerse = { profileViewModel.unsaveVerse(it) },
                    onEnsureVerseAudio = { profileViewModel.ensureVerseAudioLoaded(it) },
                    onToggleVersePlayback = { profileViewModel.toggleSavedVersePlayback(it) },
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                selectedTab == BottomTab.Profile && !isGuest && showSavedVerses -> SavedVersesScreen(
                    collections = profileUi.verseCollections,
                    collectionsLoading = profileUi.collectionsLoading,
                    collectionsMutating = profileUi.collectionsMutating,
                    latestVerse = profileUi.latestSavedVerse,
                    totalSavedVersesCount = profileUi.savedVersesTotalCount,
                    loadingLatestVerse = profileUi.savedVersesPreviewLoading,
                    mutatingSavedVerse = profileUi.savedVersesMutating,
                    loadError = profileUi.savedVersesError,
                    savedVerseAudio = profileUi.savedVerseAudio,
                    savedVersePlayback = savedVersePlayback,
                    createCollectionNamed = { name, cb ->
                        profileViewModel.createVerseCollection(name, cb)
                    },
                    onBack = {
                        showSavedVerses = false
                        showAllSavedVerses = false
                        if (homeLaunchedSavedVersesFlow) {
                            homeLaunchedSavedVersesFlow = false
                            selectedTab = BottomTab.Home
                        }
                    },
                    onRetryLoad = { profileViewModel.refreshSavedVersesPreview() },
                    onViewAllVerses = {
                        if (profileUi.allSavedVerses.isEmpty()) {
                            profileViewModel.loadAllSavedVerses()
                        }
                        showAllSavedVerses = true
                    },
                    onUnsaveVerse = { profileViewModel.unsaveVerse(it) },
                    onEnsureVerseAudio = { profileViewModel.ensureVerseAudioLoaded(it) },
                    onToggleVersePlayback = { profileViewModel.toggleSavedVersePlayback(it) },
                    onCollectionClick = { profileViewModel.openCollectionDetail(it) },
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                selectedTab == BottomTab.Profile && !isGuest && showAbout && aboutLegalKey != null -> {
                    val key = aboutLegalKey!!
                    val legalTitle = when (key) {
                        AboutLegalRoute.PRIVACY -> stringResource(R.string.profile_about_privacy_policy)
                        AboutLegalRoute.TERMS -> stringResource(R.string.profile_about_terms)
                        AboutLegalRoute.LICENSES -> stringResource(R.string.profile_about_licenses)
                        else -> ""
                    }
                    LegalDocumentScreen(
                        documentKey = key,
                        title = legalTitle,
                        onBack = { aboutLegalKey = null },
                        contentBottomPadding = ShellScrollContentBottomInset,
                    )
                }
                selectedTab == BottomTab.Profile && !isGuest && showAbout -> AboutScreen(
                    onBack = { showAbout = false },
                    onPrivacyPolicy = { aboutLegalKey = AboutLegalRoute.PRIVACY },
                    onTerms = { aboutLegalKey = AboutLegalRoute.TERMS },
                    onLicenses = { aboutLegalKey = AboutLegalRoute.LICENSES },
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                selectedTab == BottomTab.Profile && !isGuest && showHelpSupport -> HelpSupportScreen(
                    faqs = helpSupportUi.faqs,
                    faqsLoading = helpSupportUi.faqsLoading,
                    faqsError = helpSupportUi.faqsError,
                    ticketSubmitting = helpSupportUi.ticketSubmitting,
                    ticketError = helpSupportUi.ticketError,
                    ticketSuccessNonce = helpSupportUi.ticketSuccessNonce,
                    onAppear = { helpSupportViewModel.loadFaqs(force = false) },
                    onRetryFaqs = { helpSupportViewModel.loadFaqs(force = true) },
                    onSubmitConcern = { helpSupportViewModel.submitBugReport(it) },
                    onDismissTicketError = { helpSupportViewModel.consumeTicketError() },
                    onDismissFaqsError = { helpSupportViewModel.consumeFaqsError() },
                    onBack = { showHelpSupport = false },
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                selectedTab == BottomTab.Profile && !isGuest && showPrivacySettings -> PrivacySettingsScreen(
                    loading = profileUi.preferencesLoading && !profileUi.preferencesLoaded,
                    saving = profileUi.preferencesSaving,
                    deleteInProgress = profileUi.deleteAccountInProgress,
                    privacyData = profileUi.privacyData,
                    privacyLocation = profileUi.privacyLocation,
                    privacyMarketing = profileUi.privacyMarketing,
                    errorMessage = profileUi.preferencesError,
                    onAppear = { profileViewModel.loadPrivacyPreferences() },
                    onPrivacyDataChanged = { profileViewModel.setPrivacyData(it) },
                    onPrivacyLocationChanged = { profileViewModel.setPrivacyLocation(it) },
                    onPrivacyMarketingChanged = { profileViewModel.setPrivacyMarketing(it) },
                    onDismissError = { profileViewModel.consumePreferencesError() },
                    onBack = { showPrivacySettings = false },
                    onDeleteAccount = { profileViewModel.deleteMyAccount() },
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                selectedTab == BottomTab.Profile && !isGuest && showChangeVoice -> ChangeVoiceScreen(
                    loading = changeVoiceUi.loading,
                    saving = changeVoiceUi.saving,
                    selectedVoice = changeVoiceUi.selectedVoice,
                    errorMessage = changeVoiceUi.errorMessage,
                    onAppear = { changeVoiceViewModel.loadPreferences() },
                    onVoiceChanged = { changeVoiceViewModel.selectVoice(it) },
                    onDismissError = { changeVoiceViewModel.consumeError() },
                    onBack = { showChangeVoice = false },
                    onSave = { changeVoiceViewModel.saveVoice() },
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                selectedTab == BottomTab.Profile && !isGuest && showEditProfile -> EditProfileScreen(
                    googleProfile = profileUi.googleProfile,
                    isGuest = profileUi.isGuest,
                    profileLoading = profileUi.profileLoading,
                    onBack = { showEditProfile = false },
                    onSave = { showEditProfile = false },
                    contentBottomPadding = ShellScrollContentBottomInset,
                )
                selectedTab == BottomTab.Profile && !isGuest -> ProfileScreen(
                    googleProfile = profileUi.googleProfile,
                    isGuest = profileUi.isGuest,
                    profileLoading = profileUi.profileLoading || profileUi.serverProfileLoading,
                    activityStatsLoading = profileUi.activityStatsLoading,
                    daysActive = profileUi.daysActive,
                    versesRead = profileUi.versesRead,
                    contentBottomPadding = ShellScrollContentBottomInset,
                    onEditHeader = {
                        showEditProfile = true
                        showChangeVoice = false
                        showPrivacySettings = false
                        showHelpSupport = false
                        showAbout = false
                        showSavedVerses = false
                        showAllSavedVerses = false
                    },
                    logoutInProgress = profileUi.logoutInProgress,
                    logoutError = profileUi.logoutError,
                    onDismissLogoutError = { profileViewModel.consumeLogoutError() },
                    onLogoutConfirm = { profileViewModel.confirmLogout() },
                    onMenuItemClick = { option ->
                        if (option == ProfileMenuOption.EditProfile) {
                            prayerJournalFromProfile = false
                            showEditProfile = true
                            showChangeVoice = false
                            showPrivacySettings = false
                            showHelpSupport = false
                            showAbout = false
                            showSavedVerses = false
                            showAllSavedVerses = false
                        } else if (option == ProfileMenuOption.ChangeVoice) {
                            prayerJournalFromProfile = false
                            showChangeVoice = true
                            showEditProfile = false
                            showPrivacySettings = false
                            showHelpSupport = false
                            showAbout = false
                            showSavedVerses = false
                            showAllSavedVerses = false
                        } else if (option == ProfileMenuOption.PrivacySettings) {
                            prayerJournalFromProfile = false
                            showPrivacySettings = true
                            showEditProfile = false
                            showChangeVoice = false
                            showHelpSupport = false
                            showAbout = false
                            showSavedVerses = false
                            showAllSavedVerses = false
                        } else if (option == ProfileMenuOption.Help) {
                            prayerJournalFromProfile = false
                            showHelpSupport = true
                            showEditProfile = false
                            showChangeVoice = false
                            showPrivacySettings = false
                            showAbout = false
                            showSavedVerses = false
                            showAllSavedVerses = false
                        } else if (option == ProfileMenuOption.About) {
                            prayerJournalFromProfile = false
                            showAbout = true
                            aboutLegalKey = null
                            showEditProfile = false
                            showChangeVoice = false
                            showPrivacySettings = false
                            showHelpSupport = false
                            showSavedVerses = false
                            showAllSavedVerses = false
                        } else if (option == ProfileMenuOption.SavedVerses) {
                            prayerJournalFromProfile = false
                            showSavedVerses = true
                            showAllSavedVerses = false
                            homeLaunchedSavedVersesFlow = false
                            showEditProfile = false
                            showChangeVoice = false
                            showPrivacySettings = false
                            showHelpSupport = false
                            showAbout = false
                        } else if (option == ProfileMenuOption.PrayerJournal) {
                            prayerJournalFromProfile = true
                            showPrayerJournal = true
                            showSavedVerses = false
                            showAllSavedVerses = false
                            showEditProfile = false
                            showChangeVoice = false
                            showPrivacySettings = false
                            showHelpSupport = false
                            showAbout = false
                        } else if (option == ProfileMenuOption.Subscription) {
                            prayerJournalFromProfile = false
                            showEditProfile = false
                            showChangeVoice = false
                            showPrivacySettings = false
                            showHelpSupport = false
                            showSavedVerses = false
                            showAllSavedVerses = false
                            if (hasFullAudio) {
                                showAbout = true
                                aboutLegalKey = null
                            } else {
                                shellViewModel.openPaywall()
                            }
                        }
                    }
                )
                else -> Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(selectedTab.titleRes),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = OnboardingInter),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            }
            if (showPaywall && !isGuest) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { shellViewModel.dismissPaywall() },
                    sheetState = sheetState,
                ) {
                    val paywallVm: PaywallViewModel = hiltViewModel()
                    PaywallScreen(
                        viewModel = paywallVm,
                        welcomeName = homeUi.greetingName,
                        onDismissSheet = { shellViewModel.dismissPaywall() },
                    )
                }
            }
            guestLoginGate?.let { gate ->
                GuestLoginPromptOverlay(
                    onDismiss = { guestLoginGate = null },
                    onLoginClick = {
                        shellViewModel.setGuestLoginReturn(gate)
                        guestLoginGate = null
                        onNavigateToGoogleSignIn()
                    },
                )
            }
        }
    }
}


