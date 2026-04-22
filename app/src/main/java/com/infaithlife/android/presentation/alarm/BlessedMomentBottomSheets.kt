package com.infaithlife.android.presentation.alarm

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.infaithlife.android.R
import com.infaithlife.android.data.remote.dto.MusicTrackDto
import com.infaithlife.android.presentation.onboarding.OnboardingInter

enum class BlessedMomentOptionSheetKind {
    Hidden,
    MessageType,
    AlarmSound,
    RepeatInterval,
    AlarmName
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlessedMomentOptionBottomSheet(
    kind: BlessedMomentOptionSheetKind,
    isDark: Boolean,
    primary: Color,
    onBackground: Color,
    surface: Color,
    onDismiss: () -> Unit,
    messageType: String,
    onMessageTypeSave: (String) -> Unit,
    selectedTrackId: String?,
    selectedTrackName: String,
    onTrackSave: (trackId: String?, trackName: String, trackFileUrl: String?) -> Unit,
    alarmSoundViewModel: AlarmSoundViewModel,
    repeatOptions: List<String>,
    selectedRepeat: String,
    onRepeatSave: (String) -> Unit,
    alarmNameDraft: String,
    onAlarmNameSave: (String) -> Unit,
) {
    if (kind == BlessedMomentOptionSheetKind.Hidden) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val borderColor = if (isDark) primary.copy(alpha = 0.45f) else primary.copy(alpha = 0.55f)

    ModalBottomSheet(
        onDismissRequest = {
            alarmSoundViewModel.stopPreview()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f))
                )
            }
        },
        shape = RoundedCornerShape(0.dp)
    ) {
        when (kind) {
            BlessedMomentOptionSheetKind.MessageType -> {
                val options = listOf("Infaith", "Bible Verse", "Prayer", "Worship")
                var picked by remember(kind, messageType) { mutableStateOf(messageType) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState()),
                ) {
                    SheetHeader(
                        title = stringResource(R.string.blessed_moments_sheet_message_title),
                        primary = primary,
                        onBackground = onBackground,
                        onSave = {
                            onMessageTypeSave(picked)
                            onDismiss()
                        }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        options.forEach { option ->
                            val selected = option == picked
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(0.7.dp, if (selected) primary else borderColor, RoundedCornerShape(10.dp))
                                    .background(if (selected) primary.copy(alpha = 0.18f) else Color.Transparent)
                                    .clickable { picked = option }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { picked = option },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = primary,
                                        unselectedColor = primary
                                    )
                                )
                                Text(
                                    text = option,
                                    color = if (selected) primary else onBackground,
                                    fontSize = 16.sp,
                                    fontFamily = OnboardingInter,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).widthIn(min = 0.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            BlessedMomentOptionSheetKind.RepeatInterval -> {
                var picked by remember(kind, selectedRepeat) { mutableStateOf(selectedRepeat) }
                SheetHeader(
                    title = stringResource(R.string.blessed_moments_sheet_repeat_title),
                    primary = primary,
                    onBackground = onBackground,
                    onSave = {
                        onRepeatSave(picked)
                        onDismiss()
                    }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeatOptions.forEach { label ->
                        val selected = label == picked
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 0.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(0.7.dp, primary, RoundedCornerShape(10.dp))
                                .background(if (selected) primary else Color.Transparent)
                                .clickable { picked = label }
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else onBackground,
                                fontSize = 14.sp,
                                fontFamily = OnboardingInter,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }

            BlessedMomentOptionSheetKind.AlarmName -> {
                var text by remember(kind, alarmNameDraft) { mutableStateOf(alarmNameDraft) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                ) {
                    SheetHeader(
                        title = stringResource(R.string.blessed_moments_sheet_alarm_name_title),
                        primary = primary,
                        onBackground = onBackground,
                        onSave = {
                            onAlarmNameSave(text.trim().ifEmpty { alarmNameDraft })
                            onDismiss()
                        }
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primary,
                            unfocusedBorderColor = borderColor,
                            focusedTextColor = onBackground,
                            unfocusedTextColor = onBackground,
                            cursorColor = primary
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = OnboardingInter,
                            fontSize = 16.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            BlessedMomentOptionSheetKind.AlarmSound -> {
                AlarmSoundSheet(
                    primary = primary,
                    onBackground = onBackground,
                    isDark = isDark,
                    borderColor = borderColor,
                    viewModel = alarmSoundViewModel,
                    selectedTrackId = selectedTrackId,
                    onTrackSave = { trackId, trackName, trackUrl ->
                        alarmSoundViewModel.stopPreview()
                        onTrackSave(trackId, trackName, trackUrl)
                        onDismiss()
                    },
                )
            }

            BlessedMomentOptionSheetKind.Hidden -> {}
        }
    }
}

// ---------------------------------------------------------------------------
// Alarm Sound sheet — API-driven, paginated, with shimmer and play preview
// ---------------------------------------------------------------------------

@Composable
private fun AlarmSoundSheet(
    primary: Color,
    onBackground: Color,
    isDark: Boolean,
    borderColor: Color,
    viewModel: AlarmSoundViewModel,
    selectedTrackId: String?,
    onTrackSave: (trackId: String?, trackName: String, trackFileUrl: String?) -> Unit,
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val playingTrackId by viewModel.playingTrackId.collectAsStateWithLifecycle()
    val tracks: LazyPagingItems<MusicTrackDto> = viewModel.tracks.collectAsLazyPagingItems()

    Text(
        text = stringResource(R.string.blessed_moments_sheet_sound_title),
        color = onBackground,
        fontSize = 18.sp,
        fontFamily = OnboardingInter,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )

    OutlinedTextField(
        value = searchQuery,
        onValueChange = { viewModel.onSearch(it) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        placeholder = {
            Text(
                stringResource(R.string.blessed_moments_search_music),
                color = onBackground.copy(alpha = 0.45f),
                fontFamily = OnboardingInter
            )
        },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(20.dp)
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = primary,
            unfocusedBorderColor = borderColor,
            focusedTextColor = onBackground,
            unfocusedTextColor = onBackground,
            cursorColor = primary
        ),
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .height(360.dp)
            .padding(horizontal = 12.dp),
    ) {
        // Initial load shimmer
        if (tracks.loadState.refresh is LoadState.Loading) {
            items(8) { ShimmerTrackRow(isDark = isDark) }
        }

        // Track rows
        items(
            count = tracks.itemCount,
            key = tracks.itemKey { it.id ?: it.hashCode().toString() },
        ) { index ->
            val track = tracks[index]
            if (track != null) {
                TrackRow(
                    track = track,
                    isSelected = track.id == selectedTrackId,
                    isPlaying = track.id == playingTrackId,
                    primary = primary,
                    onBackground = onBackground,
                    onPlayToggle = { viewModel.togglePreview(track) },
                    onSelect = { onTrackSave(track.id, track.title.orEmpty(), track.fileUrl) },
                )
            } else {
                ShimmerTrackRow(isDark = isDark)
            }
        }

        // Append load shimmer
        if (tracks.loadState.append is LoadState.Loading) {
            items(3) { ShimmerTrackRow(isDark = isDark) }
        }

        // Error state
        if (tracks.loadState.refresh is LoadState.Error) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Failed to load tracks",
                        color = MaterialTheme.colorScheme.error,
                        fontFamily = OnboardingInter,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { tracks.retry() }) {
                        Text("Retry", color = primary, fontFamily = OnboardingInter)
                    }
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun TrackRow(
    track: MusicTrackDto,
    isSelected: Boolean,
    isPlaying: Boolean,
    primary: Color,
    onBackground: Color,
    onPlayToggle: () -> Unit,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(
                onClick = onPlayToggle,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (isPlaying) primary else primary.copy(alpha = 0.12f))
            ) {
                Icon(
                    painter = painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                    contentDescription = if (isPlaying) "Stop preview" else "Play preview",
                    tint = if (isPlaying) MaterialTheme.colorScheme.onPrimary else primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title.orEmpty(),
                    color = if (isSelected) primary else onBackground,
                    fontSize = 15.sp,
                    fontFamily = OnboardingInter,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                )
                if (!track.artist.isNullOrBlank()) {
                    Text(
                        text = track.artist,
                        color = onBackground.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        fontFamily = OnboardingInter,
                        maxLines = 1,
                    )
                }
            }
        }
        RadioButton(
            selected = isSelected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(
                selectedColor = primary,
                unselectedColor = primary.copy(alpha = 0.5f),
            )
        )
    }
}

@Composable
private fun ShimmerTrackRow(isDark: Boolean) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmerAlpha",
    )
    val color = if (isDark) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha * 0.4f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Box(
                modifier = Modifier
                    .width(160.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
            Spacer(modifier = Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .width(100.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun SheetHeader(
    title: String,
    primary: Color,
    onBackground: Color,
    onSave: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = onBackground,
            fontSize = 18.sp,
            fontFamily = OnboardingInter,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
                .widthIn(min = 0.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        TextButton(
            onClick = onSave,
            modifier = Modifier.wrapContentWidth(align = Alignment.End),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(R.string.blessed_moments_save),
                color = primary,
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
    }
}
