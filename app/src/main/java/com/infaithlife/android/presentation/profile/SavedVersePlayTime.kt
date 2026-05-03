package com.infaithlife.android.presentation.profile

import com.infaithlife.android.presentation.bible.components.formatClockMs

/**
 * Shimmer only while verse audio **metadata** is loading (`getVerseAudio`).
 * Playback buffering happens after the URL is known — do not shimmer then, or every [prepare]
 * would flash the row again when tapping play.
 */
internal fun savedVerseAudioRowLoading(audio: SavedVerseAudioUiState?): Boolean {
    if (audio?.loading == true) return true
    if (audio == null) return true
    return false
}

/**
 * Pause icon whenever this verse owns the player **and** audio is actually playing **or** ExoPlayer
 * is still loading/buffering that request ([SavedVersePlaybackUi.playerPreparing]).
 * Prevents play↔pause flicker after tap (raw [SavedVersePlaybackUi.isPlaying] is false while buffering).
 */
internal fun savedVerseShowsPauseTransport(
    verseId: String,
    playback: SavedVersePlaybackUi,
): Boolean {
    if (playback.activeVerseId != verseId) return false
    return playback.isPlaying || playback.playerPreparing
}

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
