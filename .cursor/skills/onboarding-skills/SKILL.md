# Onboarding flow

Three educational + permission-priming cards before account selection. Shown to every fresh-install user (or anyone who hasn't completed onboarding yet — `auth.hasFinishedOnboarding == false`).

## Checklist

- [ ] Splash mirror: launch screen image scaled to 175×165dp, centered on system background. Same image used while session restore runs.
- [ ] Step 1: Read & Listen — illustration + title + 3 bullets + Next CTA
- [ ] Step 2: Daily Verse permission primer — illustration + body + Enable Notifications + Not Now (skip)
- [ ] Step 3: InFaith Alarms permission primer — illustration + body + Enable Alarms (3 different copy variants based on permission state) + Not Now / Skip / Open Settings
- [ ] Step indicator dots (3 dots, current is filled, color = `IconFill`)
- [ ] Back button on steps 2 and 3 (system back chevron, no text label)
- [ ] On Skip / Done at step 3 → mark onboarding finished, push to Auth Choice screen

---

## Screens

### Step 1: Read & Listen
- **Illustration**: `assets/onboarding/v2_read_and_listen.png` — woman reading an open Holy Bible at a sunlit table. Cream background.
- **Title**: `"Your Bible, always with you"` — Playfair Display Bold 22sp
- **Bullets** (each with checkmark icon `check_circle_filled` 20dp in `IconFill`):
  - "Available offline"
  - "Lock-screen audio controls"
  - "Save verses, sync across devices"
- **Primary CTA**: `Next` — full-width primary button (54dp, `IconFill`, white text, 16dp corner radius)
- **No secondary CTA** (back button only, top-left)

### Step 2: Daily Verse
- **Illustration**: `assets/onboarding/v2_daily_verse.png` — phone on table with sunrise mountains visible.
- **Title**: `"Find God's word daily"` — Playfair Display Bold 22sp
- **Body**: `"Receive a daily promise of God's love and blessings."` — Inter regular 14sp
- **Primary CTA**: `Enable Notifications` — taps the system notification permission prompt (`POST_NOTIFICATIONS` runtime permission on Android 13+). Always proceed to Step 3 regardless of grant outcome — we carry the granted state forward to Step 3.
- **Secondary CTA**: `Not Now` — proceeds to Step 3 with `notificationsGranted = false`

**Permission flow on Android**:
```kotlin
val permissionState = rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)
val notificationsGranted = permissionState.status.isGranted
```
If denied permanently, falsey through to Step 3's "declined" copy variant.

### Step 3: InFaith Alarms
- **Illustration**: `assets/onboarding/v2_prayer_alarms.png` — calm bedroom-with-phone scene at dawn.
- **Title (all variants)**: `"Set InFaith alarms"` — Playfair Display Bold 22sp.
- Three copy variants depending on permission state:

| Variant key | When to use | Body | Primary CTA | Secondary |
|---|---|---|---|---|
| `alarmKit` | iOS 26+ AlarmKit (no direct Android equivalent — see below) | "Create an alarm for any time of day to play religious instrumentals." | `Enable Alarms` | `Not Now` |
| `notificationsGranted` | Android: notifications permission already granted | same body | `Finish` | (none) |
| `notificationsDeclined` | Android: notifications denied or not-determined | same body | `Open Settings` | `Skip for now` |

**Android adaptation**: AlarmKit doesn't exist; alarms are scheduled via `AlarmManager.setAlarmClock()` (high-priority, shows in status bar like the system Clock app). The permission story:
- API 31+: alarms need `SCHEDULE_EXACT_ALARM` (or `USE_EXACT_ALARM` on API 33+ which is auto-granted but easy-revocable in Settings)
- API 33+: notifications need `POST_NOTIFICATIONS` runtime permission

So the Android "alarmKit" variant is when you have BOTH `SCHEDULE_EXACT_ALARM` and `POST_NOTIFICATIONS`. Otherwise it's `notificationsDeclined`.

**Primary CTA actions**:
- `Enable Alarms` — request both permissions (notifications + exact alarm) sequentially
- `Finish` — call `auth.completeOnboarding()` and route to Auth Choice
- `Open Settings` — `Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)` (or `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` on 31+)

After any path: `auth.completeOnboarding()` flips `hasFinishedOnboarding = true` and `RootView` re-routes to `AuthChoice`.

---

## State

| State | Type | Lives in | Purpose |
|---|---|---|---|
| `notificationsGranted` | Boolean | OnboardingViewModel | Carried Step 2 → Step 3 to pick the right copy variant |
| `path` | NavController state | navGraph | Standard nav back stack |
| `hasFinishedOnboarding` | StateFlow<Boolean> | AuthRepository (DataStore-backed) | Gates RootView routing — true = leave onboarding forever |

---

## Navigation

`OnboardingNavGraph` is a sub-graph of the root nav. Routes:

```kotlin
sealed interface OnboardingRoute {
    @Serializable data object ReadAndListen : OnboardingRoute
    @Serializable data object DailyVerse : OnboardingRoute
    @Serializable data object PrayerAlarms : OnboardingRoute    // step 3
}
```

`startDestination = ReadAndListen`. Top-level `RootView` decides which sub-graph is active:
```kotlin
when {
    !sessionRestored -> SplashScreen()
    !hasFinishedOnboarding -> OnboardingGraph()
    !isLoggedIn -> AuthChoiceGraph()
    else -> MainScaffold()
}
```

---

## API calls

None during onboarding — it's pure local state + permission prompts.

---

## Edge cases

- **Permission denied permanently**: tapping `Enable Alarms` opens system settings. When the user returns, re-check the permissions in `LaunchedEffect(Unit)` keyed on lifecycle resume; if granted, auto-advance.
- **User uninstalls + reinstalls**: see `ARCHITECTURE.md` "first-launch keychain wipe" — wipe encrypted prefs, set `hasFinishedOnboarding = false`, re-show onboarding.

---

## Screenshots needed

Drop the following PNGs into `screenshots/` with the exact filename:

- `onboarding-1-read-and-listen.png`
- `onboarding-2-daily-verse.png`
- `onboarding-3-prayer-alarms-alarmkit.png`
- `onboarding-3-prayer-alarms-granted.png`
- `onboarding-3-prayer-alarms-declined.png`
