package com.infaithlife.android.presentation.alarm

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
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
    selectedRingtone: String,
    onRingtoneSave: (String) -> Unit,
    repeatOptions: List<String>,
    selectedRepeat: String,
    onRepeatSave: (String) -> Unit,
    alarmNameDraft: String,
    onAlarmNameSave: (String) -> Unit
) {
    if (kind == BlessedMomentOptionSheetKind.Hidden) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val borderColor = if (isDark) primary.copy(alpha = 0.45f) else primary.copy(alpha = 0.55f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                val options = stringArrayResource(R.array.blessed_moments_message_type_options).toList()
                var picked by remember(kind, messageType) { mutableStateOf(messageType) }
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
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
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
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeatOptions.forEach { label ->
                        val selected = label == picked
                        Text(
                            text = label,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(0.7.dp, primary, RoundedCornerShape(10.dp))
                                .background(if (selected) primary else Color.Transparent)
                                .clickable { picked = label }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else onBackground,
                            fontSize = 14.sp,
                            fontFamily = OnboardingInter,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }

            BlessedMomentOptionSheetKind.AlarmName -> {
                var text by remember(kind, alarmNameDraft) { mutableStateOf(alarmNameDraft) }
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
                Spacer(modifier = Modifier.height(28.dp))
            }

            BlessedMomentOptionSheetKind.AlarmSound -> {
                val allRingtones = stringArrayResource(R.array.blessed_moments_ringtone_names).toList()
                var query by remember(kind) { mutableStateOf("") }
                val filtered =
                    if (query.isBlank()) allRingtones
                    else allRingtones.filter { it.contains(query.trim(), ignoreCase = true) }
                fun selectRingtone(name: String) {
                    onRingtoneSave(name)
                    onDismiss()
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                ) {
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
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
                            .height(320.dp)
                            .padding(horizontal = 12.dp)
                    ) {
                        items(filtered, key = { it }) { name ->
                            val selected = name == selectedRingtone
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectRingtone(name) }
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_play),
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = name,
                                        color = onBackground,
                                        fontSize = 16.sp,
                                        fontFamily = OnboardingInter
                                    )
                                }
                                RadioButton(
                                    selected = selected,
                                    onClick = { selectRingtone(name) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = primary,
                                        unselectedColor = primary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            BlessedMomentOptionSheetKind.Hidden -> {}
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
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = onBackground,
            fontSize = 18.sp,
            fontFamily = OnboardingInter,
            fontWeight = FontWeight.Bold
        )
        TextButton(onClick = onSave) {
            Text(
                text = stringResource(R.string.blessed_moments_save),
                color = primary,
                fontFamily = OnboardingInter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }
    }
}
