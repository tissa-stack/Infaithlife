package com.infaithlife.android.presentation.alarm

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import androidx.compose.foundation.lazy.LazyListState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.presentation.onboarding.OnboardingPlayfairDisplay
import com.infaithlife.android.presentation.popup.DestructiveConfirmationDialog
import com.infaithlife.android.presentation.profile.ShimmerBox
import com.infaithlife.android.ui.theme.InFaithTheme

private fun Int.toggleDayBit(dayIndex: Int): Int = xor(1 shl dayIndex)
private fun Int.isDayBitSelected(dayIndex: Int): Boolean = (this shr dayIndex) and 1 != 0

/** Hour wheel index (0–11), minute (0–59), and AM flag for a brand-new alarm. */
private fun defaultLocalTimeIndicesForNewAlarm(): Triple<Int, Int, Boolean> {
    val cal = Calendar.getInstance()
    val h24 = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    val isAm = h24 < 12
    val hour12 = when (val h = h24 % 12) {
        0 -> 12
        else -> h
    }
    return Triple((hour12 - 1).coerceIn(0, 11), minute.coerceIn(0, 59), isAm)
}

/** Bit 0 = Monday … bit 6 = Sunday — only today's weekday selected. */
private fun todayOnlyDaysMask(): Int {
    val bit = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        Calendar.SUNDAY -> 6
        else -> 0
    }
    return 1 shl bit
}

private const val HOUR_WHEEL_CYCLES = 500
private const val MINUTE_WHEEL_CYCLES = 300
private const val HOUR_WHEEL_ITEM_COUNT = 12 * HOUR_WHEEL_CYCLES
private const val MINUTE_WHEEL_ITEM_COUNT = 60 * MINUTE_WHEEL_CYCLES

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBlessedMomentScreen(
    initialAlarm: BlessedMomentAlarm? = null,
    onBack: () -> Unit,
    onSave: (BlessedMomentAlarm) -> Unit = {},
    onDelete: (() -> Unit)? = null,
    alarmSoundViewModel: AlarmSoundViewModel? = null,
    mutationLoading: Boolean = false,
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val surface = MaterialTheme.colorScheme.surface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = if (isDark) primary.copy(alpha = 0.28f) else primary.copy(alpha = 0.36f)
    val mutationScrim = MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f)
    val scope = rememberCoroutineScope()
    val saveKey = initialAlarm?.id ?: "new_alarm"

    val hours = remember { (1..12).map { "%02d".format(it) } }
    val minutes = remember { (0..59).map { "%02d".format(it) } }
    val newAlarmTimeDefaults = remember(saveKey) {
        if (initialAlarm == null) defaultLocalTimeIndicesForNewAlarm() else null
    }
    var selectedHourIndex by rememberSaveable(saveKey) {
        mutableIntStateOf(
            initialAlarm?.let { (it.hour12 - 1).coerceIn(0, 11) }
                ?: (newAlarmTimeDefaults?.first ?: 2),
        )
    }
    var selectedMinuteIndex by rememberSaveable(saveKey) {
        mutableIntStateOf(
            initialAlarm?.minute?.coerceIn(0, 59)
                ?: (newAlarmTimeDefaults?.second ?: 58),
        )
    }
    var isAm by rememberSaveable(saveKey) {
        mutableStateOf(initialAlarm?.isAm ?: (newAlarmTimeDefaults?.third ?: true))
    }
    val alarmTimeValue =
        "${hours[selectedHourIndex]}:${minutes[selectedMinuteIndex]} ${if (isAm) "AM" else "PM"}"

    val hourListState = rememberLazyListState()
    val minuteListState = rememberLazyListState()
    val meridiemListState = rememberLazyListState()
    val hourSnap = rememberSnapFlingBehavior(lazyListState = hourListState)
    val minuteSnap = rememberSnapFlingBehavior(lazyListState = minuteListState)
    val meridiemSnap = rememberSnapFlingBehavior(lazyListState = meridiemListState)

    LaunchedEffect(Unit) {
        val hourFlat = (HOUR_WHEEL_CYCLES / 2) * 12 + selectedHourIndex
        val minuteFlat = (MINUTE_WHEEL_CYCLES / 2) * 60 + selectedMinuteIndex
        hourListState.scrollToItem(hourFlat.coerceIn(0, HOUR_WHEEL_ITEM_COUNT - 1))
        minuteListState.scrollToItem(minuteFlat.coerceIn(0, MINUTE_WHEEL_ITEM_COUNT - 1))
        meridiemListState.scrollToItem(if (isAm) 0 else 1)
    }

    LaunchedEffect(hourListState) {
        snapshotFlow { hourListState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { !it }
            .collect {
                val idx = hourListState.centerItemIndex() ?: return@collect
                val logical = idx.positiveMod(12)
                if (logical != selectedHourIndex) {
                    selectedHourIndex = logical
                }
            }
    }

    LaunchedEffect(minuteListState) {
        snapshotFlow { minuteListState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { !it }
            .collect {
                val idx = minuteListState.centerItemIndex() ?: return@collect
                val logical = idx.positiveMod(60)
                if (logical != selectedMinuteIndex) {
                    selectedMinuteIndex = logical
                }
            }
    }

    LaunchedEffect(meridiemListState) {
        snapshotFlow { meridiemListState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { !it }
            .collect {
                val idx = meridiemListState.centerItemIndex() ?: return@collect
                val am = idx == 0
                if (am != isAm) {
                    isAm = am
                }
            }
    }

    val pickerRowHeight = 40.dp
    val pickerHeight = pickerRowHeight * 7
    val wheelPadding = (pickerHeight - pickerRowHeight) / 2

    val hourCenterFlatIndex by remember { derivedStateOf { hourListState.centerItemIndex() } }
    val minuteCenterFlatIndex by remember { derivedStateOf { minuteListState.centerItemIndex() } }
    val meridiemCenterFlatIndex by remember { derivedStateOf { meridiemListState.centerItemIndex() } }

    var selectedDaysMask by rememberSaveable(saveKey) {
        mutableIntStateOf(initialAlarm?.selectedDaysMask ?: todayOnlyDaysMask())
    }
    var sheetKindOrdinal by rememberSaveable(saveKey) {
        mutableIntStateOf(BlessedMomentOptionSheetKind.Hidden.ordinal)
    }
    val activeSheetKind = BlessedMomentOptionSheetKind.entries.toList().getOrNull(sheetKindOrdinal)
        ?: BlessedMomentOptionSheetKind.Hidden

    var messageTypeValue by rememberSaveable(saveKey) {
        mutableStateOf(initialAlarm?.messageType ?: "Infaith")
    }
    var alarmSoundValue by rememberSaveable(saveKey) {
        mutableStateOf(initialAlarm?.soundName ?: "")
    }
    var selectedTrackId by rememberSaveable(saveKey) { mutableStateOf(initialAlarm?.trackId) }
    var selectedTrackFileUrl by rememberSaveable(saveKey) { mutableStateOf(initialAlarm?.trackFileUrl) }
    var repeatIntervalValue by rememberSaveable(saveKey) {
        mutableStateOf(initialAlarm?.repeatInterval ?: "5 min")
    }
    var alarmNameValue by rememberSaveable(saveKey) {
        mutableStateOf(initialAlarm?.title ?: "Healthy sleep")
    }
    var showDeleteConfirm by rememberSaveable(saveKey) { mutableStateOf(false) }

    LaunchedEffect(initialAlarm?.id, alarmSoundViewModel) {
        if (initialAlarm != null) return@LaunchedEffect
        val vm = alarmSoundViewModel ?: return@LaunchedEffect
        val track = vm.fetchFirstAlarmTrack() ?: return@LaunchedEffect
        val id = track.id ?: return@LaunchedEffect
        if (selectedTrackId == null && alarmSoundValue.isBlank()) {
            selectedTrackId = id
            selectedTrackFileUrl = track.fileUrl
            alarmSoundValue = track.title.orEmpty()
        }
    }

    val repeatIntervalOptions = listOf(
        stringResource(R.string.blessed_moments_repeat_5),
        stringResource(R.string.blessed_moments_repeat_10),
        stringResource(R.string.blessed_moments_repeat_15),
        stringResource(R.string.blessed_moments_repeat_20)
    )

    fun dismissSheet() {
        sheetKindOrdinal = BlessedMomentOptionSheetKind.Hidden.ordinal
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp + statusBarsTopPadding,
                    bottom = 12.dp,
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    enabled = !mutationLoading,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.blessed_moments_back),
                        tint = onBackground,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.blessed_moments_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = OnboardingPlayfairDisplay,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = onBackground,
                        fontSize = 22.sp
                    )
                    Text(
                        text = stringResource(R.string.blessed_moments_subtitle_caps),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                        color = onBackground,
                        fontSize = 13.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                        .clickable(enabled = !mutationLoading) {
                            val hour12 = selectedHourIndex + 1
                            onSave(
                                BlessedMomentAlarm(
                                    id = initialAlarm?.id ?: UUID.randomUUID().toString(),
                                    hour12 = hour12,
                                    minute = selectedMinuteIndex,
                                    isAm = isAm,
                                    title = alarmNameValue,
                                    enabled = initialAlarm?.enabled ?: true,
                                    selectedDaysMask = selectedDaysMask,
                                    messageType = messageTypeValue,
                                    soundName = alarmSoundValue,
                                    trackId = selectedTrackId,
                                    trackFileUrl = selectedTrackFileUrl,
                                    trackLocalPath = initialAlarm?.trackLocalPath,
                                    repeatInterval = repeatIntervalValue
                                )
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_small),
                        contentDescription = stringResource(R.string.blessed_moments_save),
                        tint = primary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = contentBottomPadding)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) surfaceVariant.copy(alpha = 0.32f) else surface,
                    tonalElevation = if (isDark) 0.dp else 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.5.dp, borderColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .fillMaxWidth()
                            .height(pickerHeight)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(pickerRowHeight)
                                .align(Alignment.Center)
                                .clip(RoundedCornerShape(6.dp))
                                .background(primary)
                                .then(
                                    if (!isDark) {
                                        Modifier.border(
                                            width = 0.3.dp,
                                            color = primary.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()) {
                                LazyColumn(
                                    state = hourListState,
                                    flingBehavior = hourSnap,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(vertical = wheelPadding),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    userScrollEnabled = true
                                ) {
                                    items(HOUR_WHEEL_ITEM_COUNT) { index ->
                                        val logicalHour = index.positiveMod(12)
                                        val label = hours[logicalHour]
                                        Box(
                                            modifier = Modifier
                                                .height(pickerRowHeight)
                                                .fillMaxWidth()
                                                .clickable {
                                                    scope.launch {
                                                        hourListState.animateScrollToItem(index)
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                modifier = Modifier.width(42.dp),
                                                color = if (index == hourCenterFlatIndex) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    onBackground
                                                },
                                                fontSize = 18.sp,
                                                fontFamily = OnboardingInter,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                            Box(modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()) {
                                LazyColumn(
                                    state = minuteListState,
                                    flingBehavior = minuteSnap,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(vertical = wheelPadding),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    userScrollEnabled = true
                                ) {
                                    items(MINUTE_WHEEL_ITEM_COUNT) { index ->
                                        val logicalMinute = index.positiveMod(60)
                                        val label = minutes[logicalMinute]
                                        Box(
                                            modifier = Modifier
                                                .height(pickerRowHeight)
                                                .fillMaxWidth()
                                                .clickable {
                                                    scope.launch {
                                                        minuteListState.animateScrollToItem(index)
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                modifier = Modifier.width(44.dp),
                                                color = if (index == minuteCenterFlatIndex) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    onBackground
                                                },
                                                fontSize = 18.sp,
                                                fontFamily = OnboardingInter,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                            Box(modifier = Modifier
                                .width(46.dp)
                                .fillMaxSize()) {
                                LazyColumn(
                                    state = meridiemListState,
                                    flingBehavior = meridiemSnap,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(vertical = wheelPadding),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    userScrollEnabled = true
                                ) {
                                    itemsIndexed(listOf("AM", "PM")) { index, label ->
                                        Box(
                                            modifier = Modifier
                                                .height(pickerRowHeight)
                                                .fillMaxWidth()
                                                .clickable {
                                                    scope.launch {
                                                        meridiemListState.animateScrollToItem(index)
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                modifier = Modifier.width(46.dp),
                                                color = if (index == meridiemCenterFlatIndex) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    onBackground
                                                },
                                                fontSize = 18.sp,
                                                fontFamily = OnboardingInter,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) surfaceVariant.copy(alpha = 0.32f) else surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .border(0.5.dp, borderColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "Mo",
                            "Tu",
                            "We",
                            "Th",
                            "Fr",
                            "Sa",
                            "Su"
                        ).forEachIndexed { index, day ->
                            val selected = selectedDaysMask.isDayBitSelected(index)
                            Box(
                                modifier = Modifier
                                    .size(width = 30.dp, height = 26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) primary else Color.Transparent)
                                    .border(
                                        width = if (selected) 0.dp else 0.7.dp,
                                        color = if (isDark) Color.White.copy(alpha = 0.65f) else onBackground.copy(
                                            alpha = 0.28f
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        selectedDaysMask = selectedDaysMask.toggleDayBit(index)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else onBackground,
                                    fontSize = 10.sp,
                                    fontFamily = OnboardingInter,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) surfaceVariant.copy(alpha = 0.32f) else surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.5.dp, borderColor, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(R.drawable.ic_moon_sleep),
                                contentDescription = null,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.blessed_moments_alarm_time_label),
                                color = primary,
                                fontSize = 11.sp,
                                fontFamily = OnboardingInter
                            )
                        }
                        Text(
                            text = alarmTimeValue,
                            color = onBackground,
                            fontSize = 15.sp,
                            fontFamily = OnboardingInter,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(primary.copy(alpha = 0.25f))
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        AlarmOptionRow(
                            iconRes = R.drawable.ic_message,
                            title = stringResource(R.string.blessed_moments_option_message_type),
                            value = messageTypeValue,
                            showChevron = false,
                            primary = primary,
                            onBackground = onBackground,
                            onClick = {
                                sheetKindOrdinal = BlessedMomentOptionSheetKind.MessageType.ordinal
                            }
                        )
                        AlarmOptionRow(
                            iconRes = R.drawable.ic_music,
                            title = stringResource(R.string.blessed_moments_option_sound),
                            value = alarmSoundValue,
                            showChevron = true,
                            primary = primary,
                            onBackground = onBackground,
                            onClick = {
                                sheetKindOrdinal = BlessedMomentOptionSheetKind.AlarmSound.ordinal
                            }
                        )
                        AlarmOptionRow(
                            iconRes = R.drawable.ic_timer,
                            title = stringResource(R.string.blessed_moments_option_repeat),
                            value = repeatIntervalValue,
                            showChevron = true,
                            primary = primary,
                            onBackground = onBackground,
                            onClick = {
                                sheetKindOrdinal =
                                    BlessedMomentOptionSheetKind.RepeatInterval.ordinal
                            }
                        )
                        AlarmOptionRow(
                            iconRes = R.drawable.ic_name,
                            title = stringResource(R.string.blessed_moments_option_name),
                            value = alarmNameValue,
                            showChevron = true,
                            primary = primary,
                            onBackground = onBackground,
                            drawBottomDivider = false,
                            onClick = {
                                sheetKindOrdinal = BlessedMomentOptionSheetKind.AlarmName.ordinal
                            }
                        )
                    }
                }

                if (onDelete != null) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .widthIn(max = 400.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFB71C1C))
                                .clickable(enabled = !mutationLoading) { showDeleteConfirm = true }
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = stringResource(R.string.blessed_moments_delete_alarm),
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.blessed_moments_delete_alarm),
                                color = Color.White,
                                fontSize = 14.sp,
                                fontFamily = OnboardingInter,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        DestructiveConfirmationDialog(
            visible = showDeleteConfirm,
            onDismissRequest = { if (!mutationLoading) showDeleteConfirm = false },
            title = stringResource(R.string.blessed_moments_delete_confirm_title),
            message = stringResource(R.string.blessed_moments_delete_confirm_message),
            confirmButtonLabel = stringResource(R.string.profile_dialog_delete),
            onConfirm = {
                showDeleteConfirm = false
                onDelete?.invoke()
            },
        )

        if (alarmSoundViewModel != null) {
            BlessedMomentOptionBottomSheet(
                kind = activeSheetKind,
                isDark = isDark,
                primary = primary,
                onBackground = onBackground,
                surface = if (isDark) surfaceVariant.copy(alpha = 0.98f) else surface,
                onDismiss = { dismissSheet() },
                messageType = messageTypeValue,
                onMessageTypeSave = { messageTypeValue = it },
                selectedTrackId = selectedTrackId,
                selectedTrackName = alarmSoundValue,
                onTrackSave = { trackId, trackName, trackUrl ->
                    selectedTrackId = trackId
                    selectedTrackFileUrl = trackUrl
                    alarmSoundValue = trackName
                },
                alarmSoundViewModel = alarmSoundViewModel,
                repeatOptions = repeatIntervalOptions,
                selectedRepeat = repeatIntervalValue,
                onRepeatSave = { repeatIntervalValue = it },
                alarmNameDraft = alarmNameValue,
                onAlarmNameSave = { alarmNameValue = it }
            )
        }

        if (mutationLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(mutationScrim),
                contentAlignment = Alignment.TopCenter,
            ) {
                CreateBlessedMomentMutationShimmer(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp + statusBarsTopPadding,
                            bottom = 12.dp,
                        ),
                )
            }
        }
    }
}

@Composable
private fun CreateBlessedMomentMutationShimmer(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShimmerBox(
                modifier = Modifier.size(28.dp),
                shape = RoundedCornerShape(8.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(22.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.4f)
                        .height(12.dp),
                    shape = RoundedCornerShape(4.dp),
                )
            }
            ShimmerBox(
                modifier = Modifier.size(32.dp),
                shape = RoundedCornerShape(12.dp),
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            shape = RoundedCornerShape(12.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        repeat(5) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(10.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private fun Int.positiveMod(m: Int): Int = ((this % m) + m) % m

private fun LazyListState.centerItemIndex(): Int? {
    val layoutInfo = layoutInfo
    if (layoutInfo.visibleItemsInfo.isEmpty()) return null
    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
    return layoutInfo.visibleItemsInfo.minByOrNull { info ->
        val itemCenter = info.offset + info.size / 2
        abs(itemCenter - viewportCenter)
    }?.index
}

@Composable
private fun AlarmOptionRow(
    iconRes: Int,
    title: String,
    value: String,
    showChevron: Boolean,
    primary: Color,
    onBackground: Color,
    drawBottomDivider: Boolean = true,
    onClick: () -> Unit = {}
) {
    val divider = primary.copy(alpha = 0.25f)
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.7.dp, primary, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(12.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp)
            ) {
                Text(
                    text = title,
                    color = onBackground.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontFamily = OnboardingInter,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    color = onBackground,
                    fontSize = 15.sp,
                    fontFamily = OnboardingInter,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showChevron) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_right),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (drawBottomDivider) {
            Box(modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(divider))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
private fun CreateBlessedMomentScreenLightPreview() {
    InFaithTheme(darkTheme = false) {
        CreateBlessedMomentScreen(onBack = {})
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
private fun CreateBlessedMomentScreenDarkPreview() {
    InFaithTheme(darkTheme = true) {
        CreateBlessedMomentScreen(onBack = {})
    }
}
