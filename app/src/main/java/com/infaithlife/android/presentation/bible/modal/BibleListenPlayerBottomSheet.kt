package com.infaithlife.android.presentation.bible.modal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun BibleListenPlayerBottomSheet(
    visible: Boolean,
    /** When true, the sheet body shows speed controls instead of the main player chrome. */
    showSpeedPanel: Boolean,
    /** When true, the sheet body shows timer controls instead of the main player chrome. */
    showTimerPanel: Boolean,
    /** When true, the sheet body shows save-to-collection controls. */
    showSavePanel: Boolean,
    /** Invoked when leaving a sub-panel (speed or timer) to return to the main player UI. */
    onExitSubPanel: () -> Unit,
    /** Invoked when the whole listen sheet is dismissed (only when the main player is showing). */
    onDismiss: () -> Unit,
    isDark: Boolean,
    playbackSpeed: Float,
    onPlaybackSpeedChange: (Float) -> Unit,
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
    onSaveClick: () -> Unit,
    timerSelectedOption: BibleTimerOption,
    onTimerOptionSelected: (BibleTimerOption) -> Unit,
    timerEndOfChapterCount: Int,
    onTimerEndOfChapterCountChange: (Int) -> Unit,
    timerCustomMinutesText: String,
    onTimerCustomMinutesTextChange: (String) -> Unit,
    onTimerStart: () -> Unit,
    saveVerseText: String,
    saveVerseReference: String,
    savedHeaderText: String = "",
    timerRunning: Boolean = false,
    timerRemainingMs: Long? = null,
    collections: List<BibleCollectionItem>,
    onCreateCollection: (String, (Result<String>) -> Unit) -> Unit,
    onSaveToCollection: (String, (Result<Unit>) -> Unit) -> Unit,
    onSeek: (Float) -> Unit = {},
    /** When true (main player only), show loading placeholders instead of progress/controls. */
    showMainPlayerShimmer: Boolean = false,
    /** Max chapters for end-of-chapters timer (e.g. min(5, chapters left in book)). */
    timerEndOfChapterCountMax: Int = 5,
) {
    if (visible) {
        // ModalBottomSheet animates to Hidden before onDismissRequest; without blocking that transition,
        // the sheet stays dismissed while `visible` is still true. Block hide while a sub-panel is open
        // and only swap content via onExitSubPanel. rememberUpdatedState avoids stale flags inside
        // the remembered confirmValueChange lambda.
        val showSpeedPanelNow by rememberUpdatedState(showSpeedPanel)
        val showTimerPanelNow by rememberUpdatedState(showTimerPanel)
        val showSavePanelNow by rememberUpdatedState(showSavePanel)
        val onExitSubPanelNow by rememberUpdatedState(onExitSubPanel)
        val onDismissNow by rememberUpdatedState(onDismiss)
        val listenSheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { newValue ->
                val subPanelOpen = showSpeedPanelNow || showTimerPanelNow || showSavePanelNow
                if (subPanelOpen && newValue == SheetValue.Hidden) {
                    onExitSubPanelNow()
                    false
                } else {
                    true
                }
            }
        )
        ModalBottomSheet(
            onDismissRequest = {
                val subPanelOpen = showSpeedPanelNow || showTimerPanelNow || showSavePanelNow
                if (subPanelOpen) {
                    onExitSubPanelNow()
                } else {
                    onDismissNow()
                }
            },
            sheetState = listenSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            dragHandle = { BibleBottomSheetDragHandle() },
            shape = RoundedCornerShape(0.dp)
        ) {
            val subPanelOpen = showSpeedPanel || showTimerPanel || showSavePanel
            BackHandler(enabled = subPanelOpen) {
                onExitSubPanel()
            }
            when {
                showSpeedPanel -> BiblePlaybackSpeedSheetContent(
                    speed = playbackSpeed,
                    onSpeedChange = onPlaybackSpeedChange,
                    modifier = Modifier.padding(bottom = 28.dp)
                )
                showTimerPanel -> BibleListenTimerSheetContent(
                    selectedOption = timerSelectedOption,
                    onOptionSelected = onTimerOptionSelected,
                    endOfChapterCount = timerEndOfChapterCount,
                    endOfChapterCountMax = timerEndOfChapterCountMax,
                    onEndOfChapterCountChange = onTimerEndOfChapterCountChange,
                    customMinutesText = timerCustomMinutesText,
                    onCustomMinutesTextChange = onTimerCustomMinutesTextChange,
                    onStart = onTimerStart
                )
                showSavePanel -> BibleSaveToCollectionSheetContent(
                    verseText = saveVerseText,
                    verseReference = saveVerseReference,
                    savedHeaderText = savedHeaderText,
                    collections = collections,
                    onDone = onExitSubPanel,
                    onCreateCollection = onCreateCollection,
                    onSaveToCollection = onSaveToCollection
                )
                else -> if (showMainPlayerShimmer) {
                    BibleListenPlayerShimmer()
                } else {
                    BibleListenPlayerContent(
                        isDark = isDark,
                        playbackSpeed = playbackSpeed,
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
                        onSaveClick = onSaveClick,
                        timerRunning = timerRunning,
                        timerRemainingMs = timerRemainingMs,
                        onSeek = onSeek,
                    )
                }
            }
        }
    }
}

