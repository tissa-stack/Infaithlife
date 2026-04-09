package com.example.infaith.presentation.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.infaith.R
import com.example.infaith.presentation.alarm.BlessedMomentAlarm
import com.example.infaith.presentation.alarm.BlessedMomentsScreen
import com.example.infaith.presentation.alarm.CreateBlessedMomentScreen
import com.example.infaith.presentation.bible.modal.BibleCollectionItem
import com.example.infaith.presentation.bible.screens.BibleScreen
import com.example.infaith.presentation.calendar.CalendarScreen
import com.example.infaith.presentation.bible.screens.SelectBibleScreen
import com.example.infaith.presentation.home.HomeScreen
import com.example.infaith.presentation.profile.AboutScreen
import com.example.infaith.presentation.profile.AllSavedVersesScreen
import com.example.infaith.presentation.profile.DefaultSavedVersesEntries
import com.example.infaith.presentation.profile.ChangeVoiceScreen
import com.example.infaith.presentation.profile.EditProfileScreen
import com.example.infaith.presentation.profile.HelpSupportScreen
import com.example.infaith.presentation.profile.ProfileMenuOption
import com.example.infaith.presentation.profile.PrivacySettingsScreen
import com.example.infaith.presentation.profile.ProfileScreen
import com.example.infaith.presentation.profile.SavedVersesScreen
import com.example.infaith.presentation.notification.NotificationScreen
import com.example.infaith.presentation.onboarding.OnboardingInter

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
    Alarm(
        R.drawable.ic_alarm,
        R.drawable.ic_alarm_light,
        R.drawable.ic_clock_selected,
        R.string.bottom_tab_alarm
    ),
    Collection(
        R.drawable.ic_calendar_unselected,
        R.drawable.ic_calendar_light,
        R.drawable.ic_calendar_selected,
        R.string.bottom_tab_collection
    ),
    Profile(
        R.drawable.ic_profile,
        R.drawable.ic_profile_light,
        R.drawable.ic_profile_selected,
        R.string.bottom_tab_profile
    )
}

@Composable
fun AppBottomNavScreen(modifier: Modifier = Modifier) {
    var selectedTab by remember { mutableStateOf(BottomTab.Home) }
    var showNotifications by remember { mutableStateOf(false) }
    var selectedBibleVersion by rememberSaveable { mutableStateOf<String?>(null) }
    var showSelectBibleScreen by rememberSaveable { mutableStateOf(true) }
    var showCreateBlessedMoment by rememberSaveable { mutableStateOf(false) }
    var editingBlessedAlarmId by rememberSaveable { mutableStateOf<String?>(null) }
    var showEditProfile by rememberSaveable { mutableStateOf(false) }
    var showChangeVoice by rememberSaveable { mutableStateOf(false) }
    var showPrivacySettings by rememberSaveable { mutableStateOf(false) }
    var showHelpSupport by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showSavedVerses by rememberSaveable { mutableStateOf(false) }
    var showAllSavedVerses by rememberSaveable { mutableStateOf(false) }
    val blessedAlarms = remember { mutableStateListOf<BlessedMomentAlarm>() }
    val bibleCollections = remember {
        mutableStateListOf(
            BibleCollectionItem(1, "Job Chapter-1"),
            BibleCollectionItem(2, "Job Chapter-2")
        )
    }
    var nextBibleCollectionId by rememberSaveable { mutableStateOf(3) }
    val isDark = isSystemInDarkTheme()

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 0.dp
            ) {
                BottomTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            showNotifications = false
                            selectedTab = tab
                            if (tab != BottomTab.Alarm) {
                                showCreateBlessedMoment = false
                                editingBlessedAlarmId = null
                            }
                            if (tab != BottomTab.Profile) {
                                showEditProfile = false
                                showChangeVoice = false
                                showPrivacySettings = false
                                showHelpSupport = false
                                showAbout = false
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
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = stringResource(tab.titleRes),
                                tint = Color.Unspecified
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Unspecified,
                            unselectedIconColor = Color.Unspecified,
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when {
                showNotifications -> NotificationScreen(onBack = { showNotifications = false })
                selectedTab == BottomTab.Home -> HomeScreen(
                    onOpenNotifications = { showNotifications = true }
                )
                selectedTab == BottomTab.Bible && (selectedBibleVersion == null || showSelectBibleScreen) ->
                    SelectBibleScreen(
                        onBack = {
                            if (selectedBibleVersion == null) {
                                showNotifications = false
                                selectedTab = BottomTab.Home
                            } else {
                                showSelectBibleScreen = false
                            }
                        },
                        onBibleSelected = { bible ->
                            selectedBibleVersion = bible.shortName
                            showSelectBibleScreen = false
                        }
                    )
                selectedTab == BottomTab.Bible -> BibleScreen(
                    selectedBibleShortName = selectedBibleVersion ?: "KJV",
                    onBack = {
                        showNotifications = false
                        selectedTab = BottomTab.Home
                    },
                    onOpenSelectBible = { showSelectBibleScreen = true },
                    bibleCollections = bibleCollections,
                    onCreateBibleCollection = { name ->
                        val id = nextBibleCollectionId
                        bibleCollections.add(BibleCollectionItem(id = id, name = name))
                        nextBibleCollectionId += 1
                        id
                    }
                )
                selectedTab == BottomTab.Alarm && showCreateBlessedMoment -> {
                    val editingId = editingBlessedAlarmId
                    val alarmBeingEdited =
                        editingId?.let { id -> blessedAlarms.find { it.id == id } }
                    key(editingId ?: "new_blessed_moment") {
                        CreateBlessedMomentScreen(
                            initialAlarm = alarmBeingEdited,
                            onBack = {
                                showCreateBlessedMoment = false
                                editingBlessedAlarmId = null
                            },
                            onSave = { saved ->
                                if (editingId != null) {
                                    val i = blessedAlarms.indexOfFirst { it.id == editingId }
                                    if (i >= 0) {
                                        blessedAlarms[i] = saved.copy(id = editingId)
                                    }
                                    editingBlessedAlarmId = null
                                } else {
                                    blessedAlarms.add(0, saved)
                                }
                                showCreateBlessedMoment = false
                            },
                            onDelete = if (editingId != null) {
                                {
                                    blessedAlarms.removeAll { it.id == editingId }
                                    editingBlessedAlarmId = null
                                    showCreateBlessedMoment = false
                                }
                            } else {
                                null
                            }
                        )
                    }
                }
                selectedTab == BottomTab.Alarm -> BlessedMomentsScreen(
                    alarms = blessedAlarms,
                    onAlarmEnabledChange = { id, enabled ->
                        val i = blessedAlarms.indexOfFirst { it.id == id }
                        if (i >= 0) {
                            blessedAlarms[i] = blessedAlarms[i].copy(enabled = enabled)
                        }
                    },
                    onAddBlessedMoment = {
                        editingBlessedAlarmId = null
                        showCreateBlessedMoment = true
                    },
                    onAlarmClick = { alarm ->
                        editingBlessedAlarmId = alarm.id
                        showCreateBlessedMoment = true
                    }
                )
                selectedTab == BottomTab.Collection -> CalendarScreen()
                selectedTab == BottomTab.Profile && showSavedVerses && showAllSavedVerses -> AllSavedVersesScreen(
                    verses = DefaultSavedVersesEntries,
                    collections = bibleCollections,
                    onBack = { showAllSavedVerses = false },
                    onCreateCollectionFromToolbar = { },
                    createCollectionNamed = { name ->
                        val id = nextBibleCollectionId
                        bibleCollections.add(BibleCollectionItem(id = id, name = name))
                        nextBibleCollectionId += 1
                        id
                    },
                    onFilterClick = { }
                )
                selectedTab == BottomTab.Profile && showSavedVerses -> SavedVersesScreen(
                    onBack = {
                        showSavedVerses = false
                        showAllSavedVerses = false
                    },
                    onViewAllVerses = { showAllSavedVerses = true }
                )
                selectedTab == BottomTab.Profile && showAbout -> AboutScreen(
                    onBack = { showAbout = false }
                )
                selectedTab == BottomTab.Profile && showHelpSupport -> HelpSupportScreen(
                    onBack = { showHelpSupport = false }
                )
                selectedTab == BottomTab.Profile && showPrivacySettings -> PrivacySettingsScreen(
                    onBack = { showPrivacySettings = false }
                )
                selectedTab == BottomTab.Profile && showChangeVoice -> ChangeVoiceScreen(
                    onBack = { showChangeVoice = false },
                    onSave = { showChangeVoice = false }
                )
                selectedTab == BottomTab.Profile && showEditProfile -> EditProfileScreen(
                    onBack = { showEditProfile = false },
                    onSave = { showEditProfile = false }
                )
                selectedTab == BottomTab.Profile -> ProfileScreen(
                    onEditHeader = {
                        showEditProfile = true
                        showChangeVoice = false
                        showPrivacySettings = false
                        showHelpSupport = false
                        showAbout = false
                        showSavedVerses = false
                        showAllSavedVerses = false
                    },
                    onMenuItemClick = { option ->
                        if (option == ProfileMenuOption.EditProfile) {
                            showEditProfile = true
                            showChangeVoice = false
                            showPrivacySettings = false
                            showHelpSupport = false
                            showAbout = false
                            showSavedVerses = false
                            showAllSavedVerses = false
                        } else if (option == ProfileMenuOption.ChangeVoice) {
                            showChangeVoice = true
                            showEditProfile = false
                            showPrivacySettings = false
                            showHelpSupport = false
                            showAbout = false
                            showSavedVerses = false
                            showAllSavedVerses = false
                        } else if (option == ProfileMenuOption.PrivacySettings) {
                            showPrivacySettings = true
                            showEditProfile = false
                            showChangeVoice = false
                            showHelpSupport = false
                            showAbout = false
                            showSavedVerses = false
                            showAllSavedVerses = false
                        } else if (option == ProfileMenuOption.Help) {
                            showHelpSupport = true
                            showEditProfile = false
                            showChangeVoice = false
                            showPrivacySettings = false
                            showAbout = false
                            showSavedVerses = false
                            showAllSavedVerses = false
                        } else if (option == ProfileMenuOption.About) {
                            showAbout = true
                            showEditProfile = false
                            showChangeVoice = false
                            showPrivacySettings = false
                            showHelpSupport = false
                            showSavedVerses = false
                            showAllSavedVerses = false
                        } else if (option == ProfileMenuOption.SavedVerses) {
                            showSavedVerses = true
                            showAllSavedVerses = false
                            showEditProfile = false
                            showChangeVoice = false
                            showPrivacySettings = false
                            showHelpSupport = false
                            showAbout = false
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
    }
}
