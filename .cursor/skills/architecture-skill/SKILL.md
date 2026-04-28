# Architecture

How state, navigation, persistence, and sync fit together. iOS-side patterns are listed alongside their Android equivalents so the port is mechanical.

---

## Module layout

Recommended Gradle layout (single-module is fine for a v2 rebuild — no need to micro-modularize unless build times explode):

```
app/
├── ui/                  Compose screens, by feature
│   ├── home/
│   ├── bible/
│   ├── devotion/
│   ├── profile/
│   ├── auth/
│   ├── onboarding/
│   ├── paywall/
│   ├── audio/
│   ├── components/      Shared composables (AppToolbar, Cards, AudioMiniBar, ExpandedAudioPlayer, LoginOverlay, PaywallView)
│   └── theme/
├── data/
│   ├── api/             Retrofit interfaces, DTOs, response shapes (matches API.md)
│   ├── db/              Room entities, DAOs, type converters
│   ├── prefs/           DataStore wrappers (SecureStore for tokens)
│   └── sync/            BibleReadingSyncManager, SavedVersesSyncManager, AudioResumeSyncManager
├── domain/
│   ├── auth/            AuthManager (StateFlow-driven session state)
│   ├── audio/           AudioService (MediaSession + ExoPlayer + playback memory)
│   ├── iap/             IAPService (Play Billing wrapper, isPremium flag)
│   ├── notifications/   AlarmManager wrapper, FCM, anniversary scheduler
│   └── reading/         Reading log facade (replaces iOS BibleReadingLog)
└── di/                  Hilt modules
```

---

## State management

### iOS pattern → Android pattern

```
SwiftUI:                    Compose:
@Observable class Service { class Service @Inject constructor(...) {
  var foo: String = ""        private val _foo = MutableStateFlow("")
  func bump() { foo = "x" }   val foo: StateFlow<String> = _foo.asStateFlow()
}                             fun bump() { _foo.value = "x" } }

@Environment(Service.self)    @HiltViewModel-injected, exposed to Composable as
                              hiltViewModel<MyViewModel>().svc.foo.collectAsState()
```

### Singletons that should be Hilt-managed `@Singleton`s

| iOS class | Android equivalent | Why singleton |
|---|---|---|
| `AuthManager` | `AuthRepository` | Token state observed app-wide; one source of truth |
| `IAPService` | `IAPManager` | Play Billing connection persists across screens |
| `AudioService` | `AudioPlayerService` (+ a Foreground `MediaSessionService`) | One ExoPlayer instance, shared state |
| `NotificationService` | `NotificationsManager` | Permissions, FCM token, alarm CRUD |
| `SavedVersesSyncManager` | `SavedVersesRepository` | Wraps Room + Retrofit + sync orchestration |
| `BibleReadingSyncManager` | `BibleReadingRepository` | Same |
| `AudioResumeSyncManager` | `AudioResumeRepository` | Same |
| `NetworkMonitor` | `ConnectivityRepository` | Observes `ConnectivityManager.NetworkCallback` |

Don't over-fragment. iOS keeps these large and observable; do the same.

---

## Navigation

iOS uses `NavigationStack` with **typed route enums** per tab. Android: Compose Navigation 2.8+ with type-safe routes (`@Serializable` data classes + `composable<Route.X>`).

```kotlin
sealed interface HomeRoute {
    @Serializable data object Notifications : HomeRoute
    @Serializable data object Calendar : HomeRoute
}

sealed interface BibleRoute {
    @Serializable data class Chapters(val bookNumber: Int, val bookName: String) : BibleRoute
    @Serializable data class Verses(
        val bookNumber: Int, val bookName: String,
        val chapter: Int, val totalChapters: Int
    ) : BibleRoute
    @Serializable data class AudioPlayer(...) : BibleRoute
    @Serializable data object Versions : BibleRoute
    @Serializable data object Search : BibleRoute
}

sealed interface DevotionRoute {
    @Serializable data object SetAlarm : DevotionRoute
    @Serializable data class EditAlarm(val alarmId: String) : DevotionRoute
}

sealed interface ProfileRoute {
    @Serializable data object EditProfile : ProfileRoute
    @Serializable data object ChangeVoice : ProfileRoute
    @Serializable data object ChangePassword : ProfileRoute
    @Serializable data object SavedVerses : ProfileRoute
    @Serializable data object PrivacySettings : ProfileRoute
    @Serializable data object FAQs : ProfileRoute
    @Serializable data object About : ProfileRoute
    @Serializable data object PrayerJournal : ProfileRoute
    @Serializable data object Subscription : ProfileRoute
}
```

### Tab structure

Bottom nav with 4 destinations, each owning its own `NavController`:

```kotlin
@Composable
fun MainScaffold(...) {
    val homeNav = rememberNavController()
    val bibleNav = rememberNavController()
    val devotionNav = rememberNavController()
    val profileNav = rememberNavController()
    val selectedTab by router.selectedTab.collectAsState()

    Scaffold(
        bottomBar = { BottomNav(...) },
        topBar = { } // no global app bar; each screen handles its own
    ) {
        when (selectedTab) {
            Home -> HomeNavGraph(homeNav)
            Bible -> BibleNavGraph(bibleNav)
            Devotion -> DevotionNavGraph(devotionNav)
            Profile -> ProfileNavGraph(profileNav)
        }
        // Always-mounted overlays:
        AudioMiniBar(...)               // persistent if audio session
        ExpandedAudioPlayer(...)        // overlay when expanded
        OfflineBanner(...)              // top inset
        // PaywallSheet, LoginOverlay — see flows
    }
}
```

### Programmatic routing

iOS has an `AppRouter` `@Observable` singleton with one `path` per tab + a `selectedTab`. On Android, expose `selectedTab` as `MutableStateFlow<Tab>` and provide `homeNav`, `bibleNav`, etc., as composition locals (or hoist them and pass to deeplink handlers).

Cross-tab navigation example: tapping the Continue Reading card on Home should `selectedTab = Bible` and push `BibleRoute.Verses(...)` onto the Bible nav graph.

```kotlin
fun openInBible(route: BibleRoute) {
    selectedTab.value = Tab.Bible
    bibleNav.navigate(route) {
        popUpTo(bibleNav.graph.startDestinationId) { inclusive = false }
    }
}
```

---

## Persistence

### Room entities (replace iOS `@Model` SwiftData)

```kotlin
@Entity(tableName = "verse_seen", indices = [Index(value = ["book","chapter","verse"], unique = true)])
data class VerseSeenRecord(
    val book: Int, val chapter: Int, val verse: Int,
    val seenAt: Instant,
    val isSynced: Boolean = false,
)

@Entity(tableName = "chapter_completed", indices = [Index(value = ["book","chapter"], unique = true)])
data class ChapterCompletedRecord(
    val book: Int, val chapter: Int,
    val completedAt: Instant,
    val isSynced: Boolean = false,
)

@Entity(tableName = "saved_verse", indices = [Index(value = ["verseId"], unique = true)])
data class SavedVerseRecord(
    val verseId: String,
    val bookName: String, val bookNumber: Int,
    val chapterNumber: Int, val verseNumber: Int,
    val verseText: String, val verseReference: String,
    val versionCode: String, val versionName: String,
    val languageCode: String, val languageName: String,
    val audioURL: String?,
    val savedAt: Instant,
    val isSynced: Boolean = false,
    val pendingDelete: Boolean = false,
)
```

Each gets a `Dao` exposing `Flow<List<T>>` queries — these are the `@Query` equivalent for reactivity on the Compose side.

### DataStore + EncryptedSharedPreferences

| iOS storage | Android equivalent | What's in it |
|---|---|---|
| Keychain (token) | EncryptedSharedPreferences | `infaith_access_token`, `infaith_refresh_token`, expiry timestamp |
| UserDefaults (preferences) | DataStore (Preferences) | `selectedBibleVersion`, `bible.reading.dailyVerseCount`, `bibleReadingSync.lastPullCursor.v1`, etc. |
| App Group UserDefaults (widgets) | SharedPreferences with `MODE_MULTI_PROCESS` + ContentProvider OR `androidx.glance.appwidget.state.GlanceStateDefinition` | Daily verse mirror for the home-screen widget |

### iOS-specific persistence to NOT replicate

iOS has separate UserDefaults blobs for `bible.reading.lastRead` and `continueListening.last` — **don't port these**. Android version derives Continue Reading from Room (most-recent `VerseSeenRecord`) and Continue Listening from in-memory audio playback memory + the resume-sync repository. See `flows/home.md`.

---

## Sync managers

Three of them, all bidirectional client ↔ server.

### `BibleReadingRepository` (was iOS `BibleReadingSyncManager`)

- **Push**: every `VerseSeenRecord` and `ChapterCompletedRecord` with `isSynced = false` → `POST /api/v1/me/bible/reading/sync`
- **Pull**: `GET /api/v1/me/bible/reading?since=<ISO8601>` returns rows updated since cursor; UPSERT into Room by composite key. Cursor stored in DataStore.
- **Triggers**: app foreground (debounced 30s), network reconnect, after every local write (debounced 2s)
- **Conflict policy**: server's `seen_at` is authoritative for new pulls; local rows that haven't pushed yet keep their local `seenAt` until next push

### `SavedVersesRepository`

- **Push saves**: every `SavedVerseRecord` with `isSynced = false && pendingDelete = false` → `POST /api/v1/bible/verses/{verseId}/save`
- **Push deletes**: every `SavedVerseRecord` with `pendingDelete = true && isSynced = false` → `DELETE /api/v1/bible/verses/{verseId}/save`
- **Pull**: paginated `GET /api/v1/bible/verses/saved?page=N&per_page=100` until empty; UPSERT by `verseId`
- **Cleanup**: after a push-delete succeeds, delete the row from Room (soft-deleted rows are tombstones, not stored permanently)
- **Triggers**: same as above + on every login transition (`isLoggedIn: false → true`, or `isGuest: true → false`)

### `AudioResumeRepository`

- **Push**: every `audioService.memory[ctx]` (a Map<AudioContext, PlaybackMemory>) → `POST /api/v1/me/audio/resume` (batched as a single request)
- **Pull**: `GET /api/v1/me/audio/resume`; merge into local memory using **last-write-wins by `updatedAt`** (NOT by lastTime — see iOS comment for the rewind-on-iPad case)
- **Push triggers**: every 30s during active playback (throttled), on pause, on stop, on app backgrounded
- **Pull triggers**: app launch, login, foreground

All three managers should:
- Skip entirely when `auth.isGuest == true`
- Capture a `sessionGeneration` int at the start of each round and bail mid-flight if it changed (logout-during-sync race protection)
- 5-second timeouts on each request to avoid blocking foreground transitions

---

## Authentication

`AuthRepository` exposes:
- `isLoggedIn: StateFlow<Boolean>`
- `isGuest: StateFlow<Boolean>`
- `userProfile: StateFlow<UserProfile?>`
- `sessionGeneration: StateFlow<Int>` (increments on every logout; sync managers gate on this)

```kotlin
suspend fun loginWithGoogle(idToken: String, name: String?, email: String?): IsNewUser
suspend fun loginAsGuest()
suspend fun logout()
suspend fun refreshAccessToken(): Boolean    // called from auth interceptor
suspend fun restoreSession()                 // called on app launch
```

### First-launch keychain wipe (iOS) → first-run pref wipe (Android)

iOS's Keychain persists across app delete (Apple design); we detect first-launch via UserDefaults flag `infaith.didCompleteFirstLaunch.v1` and wipe the Keychain when missing. **On Android**, EncryptedSharedPreferences also persists across uninstalls if Auto Backup is enabled. Replicate the fix:

```kotlin
// In MainActivity onCreate or Application onCreate, BEFORE auth restore:
val prefs = context.getSharedPreferences("infaith_runtime", MODE_PRIVATE)
if (!prefs.getBoolean("first_launch_complete", false)) {
    encryptedPrefs.edit().clear().apply()
    googleSignInClient.signOut()
    prefs.edit().putBoolean("first_launch_complete", true).apply()
}
```

### Logout (multi-phase, exactly like iOS)

```kotlin
suspend fun logout() {
    isLoggingOut.value = true
    try {
        bumpSessionGeneration()
        val capturedAccess = encryptedPrefs.getString("access_token", null)
        val capturedRefresh = encryptedPrefs.getString("refresh_token", null)

        // Phase 1 — local state, no async work
        signOutHandler?.invoke()                            // drains: saved-verse sync, downloads, audio reset, clears local stores
        clearProfile()
        isGuest.value = true                                // synchronous flip — sheets gated on !isGuest auto-dismiss
        isLoggedIn.value = false

        // Phase 2 — network, with timeout, ignoring failures
        withTimeoutOrNull(5_000L) {
            api.logout(refreshToken = capturedRefresh, accessToken = capturedAccess)
        }
        withTimeoutOrNull(5_000L) {
            fcm.unregisterDevice(accessToken = capturedAccess)
        }

        // Phase 3 — clear tokens for real (after server logout has access)
        encryptedPrefs.edit().clear().apply()
    } finally {
        isLoggingOut.value = false
    }
}
```

---

## Audio architecture

See `flows/audio.md` for the full picture. Key choices:

- **One `ExoPlayer` instance** owned by a singleton `AudioPlayerService`
- A **foreground `MediaSessionService`** for lock-screen / Bluetooth controls
- **Playback memory** is `Map<AudioContext, PlaybackMemory>` where `AudioContext` is a sealed type:
  - `Bible(book, chapter, version)`
  - `DailyVerse(id)`
  - `SavedVerse(id)`
- Each `PlaybackMemory` has `lastTime`, `duration`, `updatedAt`. Persist to DataStore on every 3s heartbeat; sync to backend every 30s

---

## Premium gating

Single source of truth: `iap.isPremium: StateFlow<Boolean>`.

- Audio play in Bible chapters: gated to verse 1 for non-premium (use `PlaybackRules` with a `previewEndSeconds` cap)
- Daily verse audio: **always free** (it's the engagement hook)
- Continue Listening card: hidden for non-premium (no resume target makes sense when capped at verse 1)
- Audio in Saved Verses, Plans, Reader: gated

When the gate trips during playback: pause, post a `audioPreviewEnded` event (use `SharedFlow<Unit>` from `AudioPlayerService`), and the parent scaffold catches it to set `showPaywall = true`.

---

## Network layer

`APIClient` (Retrofit + Moshi or Kotlinx Serialization).

- Base URL: `https://stage.infaithlife.com` (parameterize per build variant — Debug = stage, Release = production once the prod backend is live)
- **Auth interceptor**: reads access token from `EncryptedSharedPreferences`; on 401, attempts `refreshAccessToken()` once; if that fails, propagates 401 and triggers `AuthRepository.invalidateSession()`
- **Retry policy**: 1 retry on 5xx with exponential backoff. Don't retry on 4xx (other than 401-with-refresh).
- **Timeout**: 30s connect, 30s read for normal endpoints; **5s** for sync push/pull endpoints (so a hung backend doesn't stall foreground UI — important for IAP flow)
- **Logging interceptor**: enabled in Debug only

### `authenticatedRequest` pattern

Mirror the iOS `APIClient.authenticatedRequest` shape with a Kotlin generic:

```kotlin
suspend inline fun <reified T> authenticatedGet(path: String): T
suspend inline fun <reified Body, reified T> authenticatedPost(path: String, body: Body): T
suspend inline fun <reified T> authenticatedDelete(path: String): T
```

---

## Networking observability

iOS prints request/response in `os.Logger` (`Log.network`). On Android, use Timber + the OkHttp `HttpLoggingInterceptor` at `Level.BODY` for Debug builds. Strip in Release with R8.

---

## Build flavors

Two flavors:

| Flavor | `applicationId` | Backend | StoreKit / Billing |
|---|---|---|---|
| **dev** | `com.infaithlife.android.dev` | stage | Sandbox / test products |
| **prod** | `com.infaithlife.android` | (stage for now, swap to prod when API ships) | Real Play Billing |

Don't ship `dev` to Google Play — it's for internal QA distribution via Firebase App Distribution.
