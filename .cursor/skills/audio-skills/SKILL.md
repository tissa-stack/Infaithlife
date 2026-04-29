# Audio architecture

The mini-bar + expanded player + lock-screen controls. The most architecturally complex surface in the app.

## Checklist

- [ ] Single `ExoPlayer` instance owned by a foreground `MediaSessionService`
- [ ] Three `AudioContext` types (Bible chapter, Daily Verse, Saved Verse)
- [ ] `PlaybackMemory` per context — last position + duration + updatedAt
- [ ] Audio mini-bar above the bottom nav, mounted whenever a session exists
- [ ] Tap the mini-bar → expand to full-screen player (Apple Music-style hero)
- [ ] Mini-bar ↔ expanded morph via `SharedTransitionLayout`
- [ ] Lock-screen / Bluetooth / car controls via MediaSession
- [ ] Audio focus + ducking
- [ ] Background play (foreground service)
- [ ] Sleep timer
- [ ] Speed selector
- [ ] AirPlay equivalent → Android Cast (optional in v1)
- [ ] Verse-by-verse highlight when chapter has timings
- [ ] Audio preview gate for non-premium (verse 1 cap)
- [ ] Daily verse audio is intentionally always free — no gate

---

## `AudioContext` (sealed type)

```kotlin
sealed class AudioContext {
    data class Bible(val book: Int, val chapter: Int, val version: String) : AudioContext()
    data class DailyVerse(val id: String) : AudioContext()
    data class SavedVerse(val id: String) : AudioContext()
}
```

`book:chapter:version` for Bible chapters lets us identity per chapter/version, so switching between KJV and ASV remembers separately. Daily verse and saved verse are keyed by their UUIDs.

---

## `PlaybackMemory`

```kotlin
data class PlaybackMemory(
    val lastTime: Double,             // seconds
    val duration: Double,             // seconds
    val updatedAt: Instant?,          // wall-clock; nullable for legacy persisted values
)

val PlaybackMemory.progressFraction: Double
    get() = if (duration > 0) (lastTime / duration).coerceIn(0.0, 1.0) else 0.0
```

`updatedAt` is critical for cross-device merge: last-write-wins by wall-clock, not by lastTime. (iOS rationale: a user rewinds on iPad after listening on iPhone — the iPad pull saw `serverMemory.lastTime > local.lastTime` and clobbered the rewind. Comparing `updatedAt` preserves user intent.)

Persisted to DataStore on every 3s playback heartbeat as a JSON map of context → memory. Hydrated on app launch.

---

## `AudioPlayerService` (singleton wrapper around MediaSessionService)

```kotlin
@Singleton
class AudioPlayerService @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val iap: IAPManager,
    private val resumeRepo: AudioResumeRepository,
) {
    private val player: ExoPlayer = ExoPlayer.Builder(ctx)
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val mediaSession: MediaSession = MediaSession.Builder(ctx, player).build()

    private val _session = MutableStateFlow<PlaybackSession?>(null)
    val session: StateFlow<PlaybackSession?> = _session

    private val _memory = MutableStateFlow<Map<AudioContext, PlaybackMemory>>(emptyMap())
    val memory: StateFlow<Map<AudioContext, PlaybackMemory>> = _memory

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded

    private val _isFullPlayerVisible = MutableStateFlow(false)
    val isFullPlayerVisible: StateFlow<Boolean> = _isFullPlayerVisible

    private val _previewEnded = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val previewEnded: SharedFlow<Unit> = _previewEnded

    fun resumeOrStart(context: AudioContext, item: AudioItem, rules: PlaybackRules = PlaybackRules()) {
        // Set up player with the URL, seek to memory[context].lastTime if present.
    }

    fun pause()
    fun resume()
    fun stop()
    fun seek(toSec: Double)
    fun setSpeed(rate: Float)
    fun resetForLogout()

    fun playbackState(for context: AudioContext): PlaybackState
}
```

### `PlaybackState` (sealed)

```kotlin
sealed class PlaybackState {
    data object Idle : PlaybackState()                                              // never played
    data class Frozen(val time: Double, val duration: Double) : PlaybackState()     // played but session ended
    data class Active(val time: Double, val duration: Double, val isPlaying: Boolean, val isPaused: Boolean) : PlaybackState()
}

val PlaybackState.progress: Double
val PlaybackState.isActuallyPlaying: Boolean
val PlaybackState.duration: Double
val PlaybackState.time: Double
```

### `AudioItem`
```kotlin
data class AudioItem(
    val url: Uri,
    val title: String,
    val artist: String,
    val album: String?,
    val artwork: Artwork? = null,
) {
    data class Artwork(val primary: String, val caption: String, val cacheKey: String)
}
```

The artwork's `primary` text becomes the lock-screen image (rendered via Compose to a Bitmap and cached by `cacheKey`). Match the iOS approach: render the chapter title or verse reference on a cream background with the brand accent.

### `PlaybackRules`

```kotlin
data class PlaybackRules(
    val previewEndSeconds: Double? = null,   // non-premium gate
    val autoAdvanceToNext: Boolean = true,   // chapter 1 → chapter 2 when audio ends
)
```

---

## Mini-bar

Mounted persistently in `MainScaffold` above the `NavigationBar`. Visible whenever:
- `audioService.session != null`
- AND `!audioService.isFullPlayerVisible` (don't double up controls when on the full Bible audio player view)
- AND `!audioService.isPlayerExpanded` (hidden during the morph)

```kotlin
@Composable
fun AudioMiniBarHost(content: @Composable () -> Unit) {
    val session by audioService.session.collectAsState()
    val isFullPlayerVisible by audioService.isFullPlayerVisible.collectAsState()
    val isExpanded by audioService.isPlayerExpanded.collectAsState()

    val visible = session != null && !isFullPlayerVisible && !isExpanded

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) { content() }
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            AudioMiniBar()
        }
        // NavigationBar is below mini-bar
    }
}
```

### Mini-bar layout
- 56dp tall
- Translucent background (`Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))` + `BlurEffect` if API 31+)
- Layout: artwork tile (40dp, 8dp corner) | title (Inter semibold 13) + subtitle (Inter regular 11, `SubHeading`) | play/pause button (36dp circle, `IconFill`) | stop button (30dp circle, neutral)
- Hairline progress strip (2dp) along the bottom showing playback progress
- Tap the row → `audioService.isPlayerExpanded = true` (with `withAnimation { ... }`) → expanded player slides up + mini-bar slides down

---

## Expanded player

Full-screen overlay (NOT a sheet — overlays directly on top of the entire app to enable the matchedGeometry morph). Apple Music-style.

### Layout
- Dimmed backdrop tap to dismiss (or drag down)
- Grabber row at top (visual only — drag is the dismiss gesture)
- Hero artwork (240dp tall, centered, 32dp corner, branded gradient)
- Title (Playfair Bold 24) + artist (Inter medium 14, `SubHeading`)
- Audio scrubber + time / time-remaining
- Transport row (skip-back-15, large play/pause, skip-forward-15)
- Bottom row: AirPlay/Cast | sleep timer chip | speed chip
- "Open chapter — follow along" pill (only when context is `.bible`) — pushes the verse-by-verse highlight player

### Drag-down dismiss
Standard pattern: `draggable(orientation = Orientation.Vertical)` with a velocity threshold. When dismissed, set `isPlayerExpanded = false` (with spring animation), mini-bar morphs back into place.

---

## SharedTransitionLayout (the morph)

Compose 1.7+ provides `SharedTransitionLayout` and `Modifier.sharedElement(...)`. Wire identical IDs between mini-bar and expanded player.

```kotlin
@Composable
fun MainScaffold(...) {
    SharedTransitionLayout {
        val isExpanded by audioService.isPlayerExpanded.collectAsState()

        AnimatedContent(
            targetState = isExpanded,
            transitionSpec = { spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow) togetherWith ... }
        ) { expanded ->
            if (expanded) ExpandedAudioPlayer(this@SharedTransitionLayout)
            else NormalContent(this@SharedTransitionLayout)
        }
    }
}
```

Each "shared" element uses the same key:

```kotlin
// Mini-bar (always isSource = true since it's the persistent anchor)
Image(...)
    .sharedElement(
        state = rememberSharedContentState(key = "audio.art"),
        animatedVisibilityScope = ...,
    )

// Expanded player (always isSource = false — receives from mini-bar)
Image(...)
    .sharedElement(
        state = rememberSharedContentState(key = "audio.art"),
        animatedVisibilityScope = ...,
        zIndexInOverlay = 1f,
    )
```

Three shared keys: `audio.art`, `audio.title`, `audio.playPause`.

**Critical lesson from iOS**: only ONE view per key can be the "source." Mini-bar is always the source (it's persistent). Expanded player is never the source. Don't gate `isSource` on `isPlayerExpanded` — that creates a body-eval lag race where both views think they're the source for one frame, causing "Multiple inserted views ... isSource: true" warnings + janky animation.

---

## Lock-screen + Bluetooth controls (MediaSession)

```kotlin
class InFaithMediaSessionService : MediaSessionService() {
    private lateinit var mediaSession: MediaSession

    override fun onCreate() {
        super.onCreate()
        val player = audioPlayerService.player
        mediaSession = MediaSession.Builder(this, player)
            .setCallback(object : MediaSession.Callback {
                override fun onPlaybackResumption(...) {
                    // Restore last context from memory + hydrate AudioItem
                }
            })
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = mediaSession
}
```

Set the `MediaItem`'s `MediaMetadata` with title, artist, artwork URI / Bitmap. Android automatically renders lock-screen + Bluetooth + Wear controls.

---

## Audio focus

ExoPlayer's `setHandleAudioBecomingNoisy(true)` handles headphone unplug. For audio focus loss / regain (incoming call, navigation prompt), use `AudioAttributes` with `USAGE_MEDIA` + `CONTENT_TYPE_SPEECH`. ExoPlayer's `setAudioAttributes(attrs, handleAudioFocus = true)` does the right thing automatically.

---

## Background play

The `MediaSessionService` is a foreground service. Manifest:

```xml
<service
    android:name=".audio.InFaithMediaSessionService"
    android:foregroundServiceType="mediaPlayback"
    android:exported="true">
    <intent-filter>
        <action android:name="androidx.media3.session.MediaSessionService" />
    </intent-filter>
</service>
```

When the user backgrounds the app, the service stays alive. When playback stops AND notification is dismissed, `stopSelf()`.

---

## Sleep timer

User-selectable durations: 5 min, 15 min, 30 min, 60 min, end of chapter. After the timer, fade audio out over 5 seconds, then pause.

```kotlin
class SleepTimer(scope: CoroutineScope) {
    private var job: Job? = null
    fun set(duration: Duration, onFire: () -> Unit) {
        job?.cancel()
        job = scope.launch { delay(duration); onFire() }
    }
    fun cancel() { job?.cancel(); job = null }
}
```

---

## Speed selector

`ExoPlayer.setPlaybackSpeed(rate)`. Allowed: 1.0×, 1.25×, 1.5×, 2.0×. Stored per-context in `PlaybackMemory` (extend the data class with `speed: Float = 1f`) so resuming preserves the rate.

---

## Cast (optional v1)

For the Android-equivalent of AirPlay, integrate Google Cast SDK. Out of scope for v1 — drop the AirPlay/Cast button initially or stub it as "Coming soon." Add when ready following the standard `MediaSessionService` + `CastContext.getSharedInstance()` integration.

---

## Verse-by-verse highlight

When playing a Bible chapter with timings (`/audio` endpoint provides `verse_timings`), the verse-list scroll view highlights the active verse and auto-scrolls.

**Highlight predicate**: a verse is highlighted only while the playhead lies inside its `[start_ms, end_ms)` window. When no verse contains the current playhead, **nothing is highlighted** — show only the chapter heading above the verse list. Two periods naturally fall out of this rule as "no highlight":

1. **Chapter intro** (always, both narration variants): `0 → verseTimings[0].start_ms`. Audio: "Genesis, chapter one." or "Psalm 117."
2. **Number-announcement gap** (only in the with-numbers variant — see `tabs/profile/bible-narration-screen.md`): `verseTimings[i].end_ms → verseTimings[i+1].start_ms`. Audio: "Two." / "Three."

Both fall out of the same predicate: *"no verse contains the playhead → highlight nothing."*

```kotlin
val activeVerse: Flow<Int?> = audioService.playheadFlow
    .map { posMs ->
        verseTimings
            .firstOrNull { posMs >= it.startMs && posMs < it.endMs }
            ?.verseNumber
    }
    .distinctUntilChanged()
```

⚠️ Don't use `last { startMs <= posMs }` — that keeps verse `i` highlighted through the number-announcement gap until verse `i+1` starts, which reads as "stuck."

In the verse list, the row matching `activeVerse` gets a background `VerseHighlight` color and `Modifier.scale(animateFloatAsState(if (active) 1.02f else 1f).value)`.

`onChange(activeVerse)` triggers `lazyListState.animateScrollToItem(verseNumber - 1)` when the verse moves out of viewport.

---

## Cross-device resume sync

`AudioResumeRepository`:
- **Push** every 30s during active playback + on pause + on stop + on app backgrounded — `POST /api/v1/me/audio/resume`
- **Pull** on app launch + on auth restore — `GET /api/v1/me/audio/resume`
- **Merge**: last-write-wins by `updatedAt` (NOT `lastTime`)

⚠️ Backend endpoints currently 404 on stage. Local memory remains authoritative; cross-device propagation is paused until backend ships.

---

## Logout reset

```kotlin
fun resetForLogout() {
    player.stop()
    player.clearMediaItems()
    _session.value = null
    _memory.value = emptyMap()
    audioMemoryStore.clear()   // wipe DataStore JSON
    _isPlayerExpanded.value = false
    _isFullPlayerVisible.value = false
}
```

Critical: this MUST run during AuthRepository's signOutHandler so two users sharing a phone don't see each other's playback memory.

---

## Edge cases

- **App killed mid-playback**: `MediaSessionService` survives on its own foreground service (notification visible) until user dismisses it or audio finishes.
- **Phone call during playback**: ExoPlayer's audio-focus integration auto-pauses on `AUDIOFOCUS_LOSS_TRANSIENT`, auto-resumes on regain (set `setPauseAtEndOfMediaItems(false)`).
- **Headphones unplugged** (becomes-noisy): auto-pause via `setHandleAudioBecomingNoisy(true)`.
- **Rapid context switches**: clearing the Player and re-loading is expensive; debounce 100ms before swapping audio sources to avoid stutter on chapter-skip.

---

## Screenshots needed

- `audio-mini-bar-light.png`
- `audio-mini-bar-dark.png`
- `audio-expanded-player.png`
- `audio-expanded-player-bible.png` (with "Open chapter" pill)
- `audio-lock-screen.png` (system-rendered, capture from real device)
- `audio-bluetooth-headphone.png` (Wear OS / car display, optional)
- `audio-sleep-timer-sheet.png`
- `audio-speed-sheet.png`
