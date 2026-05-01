package com.infaithlife.android.presentation.bible.audio

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.support.v4.media.session.MediaSessionCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import com.infaithlife.android.MainActivity
import com.infaithlife.android.util.writeLog
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Thin wrapper around [ExoPlayer] that exposes playback state as [StateFlow]s.
 * Lives inside [BibleBooksViewModel] and is released in [release].
 * Position is polled every [POSITION_POLL_MS] ms so the seekbar moves smoothly.
 */
class BibleAudioPlayer(
    context: Context,
    private val scope: CoroutineScope,
    sessionId: String,
) {
    private val appContext: Context = context.applicationContext

    companion object {
        /** Tighter polling so UI tracks API windows closer to real time (no smoothing animation in API mode). */
        private const val POSITION_POLL_MS = 100L
        private const val LISTEN_SESSION_ACTIVITY_REQUEST_CODE = 7004
    }

    private val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .setUsage(C.USAGE_MEDIA)
                .build(),
            /* handleAudioFocus = */ true,
        )
        .build()

    /** Routes headset / lock-screen / Bluetooth media keys to [player]. */
    private val mediaSession: MediaSession = createMediaSession(context, player, sessionId)

    /** For [androidx.media.app.NotificationCompat.MediaStyle] on the Bible playback foreground notification. */
    fun sessionCompatToken(): MediaSessionCompat.Token = mediaSession.sessionCompatToken

    /** Lock screen / media hub: resume [MainActivity] without forcing a destination (mini-bar stays). */
    fun resetSessionActivityToDefault() {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            appContext,
            LISTEN_SESSION_ACTIVITY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        mediaSession.setSessionActivity(pi)
    }

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    /** True while the player is buffering/preparing before first playback. */
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private var pollJob: Job? = null

    /** Invoked on [Player.STATE_ENDED] (one shot per ended playback). */
    var onPlaybackEnded: (() -> Unit)? = null

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
                if (playing) startPolling() else stopPolling()
            }

            override fun onPlaybackStateChanged(state: Int) {
                _isLoading.value = when (state) {
                    Player.STATE_READY, Player.STATE_ENDED -> false
                    Player.STATE_BUFFERING -> true
                    else -> _isLoading.value
                }
                if (state == Player.STATE_READY) {
                    val dur = player.duration.takeIf { it > 0L } ?: 0L
                    _durationMs.value = dur
                    _error.value = null
                    if (player.playWhenReady && !player.isPlaying) {
                        player.play()
                    }
                }
                if (state == Player.STATE_ENDED) {
                    _isPlaying.value = false
                    stopPolling()
                    _positionMs.value = _durationMs.value
                    onPlaybackEnded?.invoke()
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                _isLoading.value = false
                _isPlaying.value = false
                _error.value = error.localizedMessage ?: "Playback error"
                stopPolling()
            }
        })
    }

    /**
     * Load a new audio URL; playback starts only once the stream is [Player.STATE_READY]
     * (avoids showing incorrect duration/progress from hints alone).
     */
    @Suppress("UNUSED_PARAMETER")
    fun prepare(
        url: String,
        durationHintMs: Long = 0L,
        title: String = "",
        artist: String = "InFaith",
        album: String? = null,
    ) {
        _error.value = null
        _positionMs.value = 0L
        _durationMs.value = 0L
        _isLoading.value = true
        player.stop()
        player.setMediaItem(
            MediaItem.Builder()
                .setUri(url)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(title)
                        .setArtist(artist)
                        .setAlbumTitle(album)
                        .build(),
                )
                .build(),
        )
        player.playWhenReady = true
        player.prepare()
    }

    /**
     * Re-prepare a previously loaded URL from the beginning, preserving the known duration so
     * the shimmer loading state is suppressed (duration > 0 means the player UI stays stable).
     * Use when the user reopens the listen player for the same chapter that was already loaded.
     */
    fun replay(
        url: String,
        knownDurationMs: Long,
        title: String = "",
        artist: String = "InFaith",
        album: String? = null,
    ) {
        _error.value = null
        _positionMs.value = 0L
        _durationMs.value = knownDurationMs
        _isLoading.value = true
        player.stop()
        player.setMediaItem(
            MediaItem.Builder()
                .setUri(url)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(title)
                        .setArtist(artist)
                        .setAlbumTitle(album)
                        .build(),
                )
                .build(),
        )
        player.playWhenReady = true
        player.prepare()
    }

    fun play() {
        if (player.playbackState == Player.STATE_IDLE) return
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0)
        }
        player.play()
    }

    fun pause() {
        player.pause()
        _positionMs.value = player.currentPosition.coerceAtLeast(0L)
    }

    fun togglePlayPause() {
        if (player.isPlaying) pause() else play()
    }

    fun seekTo(ms: Long) {
        player.seekTo(ms.coerceAtLeast(0L))
        _positionMs.value = ms.coerceAtLeast(0L)
    }

    fun seekRelative(deltaMs: Long) {
        val target = (player.currentPosition + deltaMs).coerceAtLeast(0L)
        seekTo(target)
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        player.setPlaybackSpeed(clamped)
        _playbackSpeed.value = clamped
    }

    fun stop() {
        player.stop()
        player.clearMediaItems()
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = 0L
        _isLoading.value = false
        _error.value = null
        stopPolling()
    }

    fun release() {
        stopPolling()
        mediaSession.release()
        player.release()
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive) {
                _positionMs.value = player.currentPosition.coerceAtLeast(0L)
                delay(POSITION_POLL_MS)
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private fun createMediaSession(
        context: Context,
        player: ExoPlayer,
        requestedId: String,
    ): MediaSession {
        val sessionActivity = PendingIntent.getActivity(
            appContext,
            LISTEN_SESSION_ACTIVITY_REQUEST_CODE,
            Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return try {
            MediaSession.Builder(context, player)
                .setId(requestedId)
                .setSessionActivity(sessionActivity)
                .build()
        } catch (e: IllegalStateException) {
            // Race-safe fallback: during guest->sign-in transitions the old VM may still be clearing
            // while the new VM is created, so Media3 can briefly reject a duplicated session id.
            val fallbackId = "${requestedId}_${UUID.randomUUID()}"
            writeLog("BibleAudioPlayer: duplicate media session id '$requestedId'; fallback '$fallbackId'")
            MediaSession.Builder(context, player)
                .setId(fallbackId)
                .setSessionActivity(sessionActivity)
                .build()
        }
    }
}
