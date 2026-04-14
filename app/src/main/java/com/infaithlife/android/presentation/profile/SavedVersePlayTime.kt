package com.infaithlife.android.presentation.profile

import com.infaithlife.android.presentation.bible.components.formatClockMs

internal fun savedVersePlayTimeLabel(
    verseId: String,
    audio: SavedVerseAudioUiState?,
    playback: SavedVersePlaybackUi,
): String {
    val isActive = playback.activeVerseId == verseId
    val pos = if (isActive) playback.positionMs else 0L
    val dur = when {
        isActive && playback.durationMs > 0L -> playback.durationMs
        audio != null && audio.durationMs > 0L -> audio.durationMs
        else -> 0L
    }
    return "${formatClockMs(pos)} / ${formatClockMs(dur)}"
}
