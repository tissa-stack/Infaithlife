package com.example.infaith.presentation.bible.modal

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun BibleListenPlayerBottomSheet(
    visible: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    onSpeedClick: () -> Unit,
    onCarModeClick: () -> Unit,
    onTimerClick: () -> Unit,
    onSaveClick: () -> Unit
) {
    if (visible) {
        val listenSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = listenSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BibleBottomSheetDragHandle() },
            shape = RoundedCornerShape(0.dp)
        ) {
            BibleListenPlayerContent(
                isDark = isDark,
                progress = progress,
                positionMs = positionMs,
                durationMs = durationMs,
                isPlaying = isPlaying,
                onPlayPause = onPlayPause,
                onSkipBack = onSkipBack,
                onSkipForward = onSkipForward,
                onSpeedClick = onSpeedClick,
                onCarModeClick = onCarModeClick,
                onTimerClick = onTimerClick,
                onSaveClick = onSaveClick
            )
        }
    }
}
