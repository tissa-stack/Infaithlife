# Devotion tab

The third bottom-tab. Contains **InFaith alarms** + **Prayer Journal**.

## Checklist

- [ ] Hub screen with two sections: InFaith Alarms + Journal
- [ ] Alarms section header with "+ New" trailing action
- [ ] Empty alarms state (single inline prompt — NOT a full hero card; that read as duplicate of the section's + New)
- [ ] Alarm list preview (max 3 visible, then "X InFaith alarms total" overflow)
- [ ] Set alarm screen (sectioned form)
- [ ] Edit alarm screen (same form, prefilled)
- [ ] Journal section: single tap-target card → push Prayer Journal view

---

## Hub layout

```
┌──────────────────────────────────────┐
│ Devotion                             │  ← AppToolbar
│ InFaith alarms and journal           │
├──────────────────────────────────────┤
│                                      │
│ INFAITH ALARMS              + New    │  ← section header
│                                      │
│ [⏰] 6:30 AM                          │  ← alarm 1
│      Sun · Mon · Tue · Wed · Thu...  │
│                                      │
│ [⏰] 9:00 PM                          │  ← alarm 2
│      Daily                           │
│                                      │
│ ─────────────────────────────────    │
│                                      │
│ PRAYER JOURNAL                       │  ← s
│                                      │
│ ┌────────────────────────────────┐  │ection header
│ │ [📓] Open journal              │  │  ← single CTA card
│ │      Write a prayer or note... │  │
│ └────────────────────────────────┘  │
└──────────────────────────────────────┘
```

---

## InFaith Alarms

iOS labels these "InFaith alarms" — religious-instrumental alarms the user sets to play at specific times. Different from system reminders / push notifications.

### Implementation

Android equivalent: `AlarmManager.setAlarmClock()` for high-priority status-bar alarms.

```kotlin
data class InFaithAlarm(
    val id: String,                  // UUID
    val name: String,                // "InFaith alarm" by default; user-editable
    val time: LocalTime,             // hour + minute
    val repeatDays: Set<DayOfWeek>,  // empty = one-shot, populated = recurring
    val ringtoneId: String,          // selected from a curated list of religious instrumentals
    val isEnabled: Boolean,
    val snoozeEnabled: Boolean,
    val snoozeMinutes: Int = 9,      // default 9, range 1-30
)
```

Storage: Room table `infaith_alarms`. CRUD via DAO; observed by the hub screen via `Flow<List<InFaithAlarm>>`.

### Scheduling

Each alarm gets a `PendingIntent` registered with `AlarmManager.setAlarmClock(triggerAtMillis, showIntent)`. On fire, a foreground service plays the ringtone + posts a high-priority notification with `AlarmClock`-style "STOP" + "SNOOZE" actions.

```kotlin
fun schedule(alarm: InFaithAlarm) {
    val nextTrigger = alarm.nextTriggerInstant() ?: return  // null when disabled or no future occurrence
    val showIntent = PendingIntent.getActivity(...)
    val info = AlarmManager.AlarmClockInfo(nextTrigger.toEpochMilli(), showIntent)
    alarmManager.setAlarmClock(info, alarmFirePendingIntent(alarm.id))
}
```

When the alarm fires:
1. `BroadcastReceiver` catches the intent
2. Starts `AlarmFireService` (foreground)
3. Service plays the selected ringtone via ExoPlayer with audio focus = `AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE`
4. Posts a notification with channel `infaith_alarms` (importance HIGH), full-screen intent for lock-screen display
5. STOP action stops the service. SNOOZE schedules a one-shot 9-minute (or user-set) alarm.

### Permissions
- `SCHEDULE_EXACT_ALARM` (API 31+) or `USE_EXACT_ALARM` (API 33+)
- `POST_NOTIFICATIONS` (API 33+)
- `FOREGROUND_SERVICE_MEDIA_PLAYBACK` (API 34+)
- `WAKE_LOCK`

If `SCHEDULE_EXACT_ALARM` is not granted, fall back to `setWindow()` (less precise, can drift up to a minute) and surface a non-blocking banner: "Tap to enable exact alarm permission."

### Empty state
Single inline prompt (NOT a full hero card — that duplicates the section header's `+ New` and reads as two CTAs):
```
┌──────────────────────────────────────┐
│ + Set your first InFaith alarm       │  ← dashed border, IconFill 18% bg
└──────────────────────────────────────┘
```
Dashed border: `IconFill.copy(alpha = 0.18f)`, 1dp, dash pattern `intervals(6, 4)`.

### Alarm list preview
Show the first 3 alarms (sorted by time-of-day ascending). If more, show overflow text:
```
"X InFaith alarms total"
```
center-aligned, Inter medium 12, `SubHeading`.

### Alarm card (`PrayerAlarmCard`)
- 18dp corner, 1dp `IconFill.copy(alpha=0.2f)` stroke, `cardBG` background
- Time: 26pt rounded weight (use a numeric font or Inter SemiBold rounded)
- Period accent: AM/PM color depends on time-of-day (morning = warm orange tint, evening = soft blue tint)
- Repeat days summary: "Sun · Mon · Tue · Wed · Thu" (compressed if all 7 → "Daily")
- Trailing toggle (the alarm's `isEnabled`)
- Tap card body → push `EditAlarm(alarm.id)`

---

## Set/Edit alarm form

Apple Clock-style sectioned form. NOT a full-screen wizard; it's one scroll view with sections.

### Sections (top to bottom)

1. **Time wheel card** — large time picker, no decoration (clean white card with the wheel inside). Reuse Material's `TimePicker` in input mode, but visually simplified.
2. **Settings card** with rows:
   - **Label** — tap → opens edit-name sheet (text field + Done button)
   - **Repeat** — inline-expand: tapping reveals 7 day-chips (S M T W T F S, multi-select) + presets ("Weekdays", "Weekends", "Daily", "Once")
   - **Sound** — tap → opens ringtone picker sheet (curated list of religious instrumentals)
   - **Snooze** — toggle. When ON, reveals:
     - **Snooze duration** — tap to open duration picker (1, 5, 9, 10, 15, 20, 30 minutes)
3. **Delete button** (edit screen only) — destructive, red text on transparent background, full-width row inside its own card

Sectioned cards use `Color(.secondarySystemGroupedBackground)` on iOS — Android equivalent: a slightly lighter surface (e.g. `MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)`) on the page background.

### Snooze toggle binding (subtle)

The iOS data model uses `repeatInterval > 0` as the snooze flag. Since iOS users can have a non-zero repeat without snooze (edge case), a derived `snoozeEnabledBinding` was used:

```swift
snoozeEnabledBinding = Binding(
    get: { repeatInterval > 0 },
    set: { newValue in
        if newValue { repeatInterval = lastSnoozeDuration }
        else { lastSnoozeDuration = repeatInterval; repeatInterval = 0 }
    }
)
```

On Android, just use a separate `snoozeEnabled: Boolean` field in your view model; mirror the same UX (toggle + conditional duration row).

### Defaults
- Default name: "InFaith alarm"
- Default time: next reasonable time (round up to next hour or +1 hour from now, whichever is later)
- Default repeat: empty (one-shot)
- Default snooze: enabled, 9 minutes (matches Apple's default)

### Save / Cancel
- Top app bar: leading `Cancel` (text), trailing `Save` (text, `IconFill`)
- Toolbar title: "InFaith alarm" (singular)

---

## Prayer Journal

Pushed view. NOT a full timeline editor — it's a calm, simple journal.

### Storage
Room table `journal_entries`:
```kotlin
@Entity(tableName = "journal_entries")
data class JournalEntry(
    @PrimaryKey val id: String,        // UUID
    val title: String?,                // optional
    val body: String,                  // markdown or plain text
    val createdAt: Instant,
    val updatedAt: Instant,
    val mood: String? = null,          // optional emoji
)
```

Local-only on iOS (no sync yet). On Android: same — local-only Room. Add a sync repo later if backend exposes journal endpoints.

### Hub-side card
Single `Open journal` card on the Devotion hub:
- Leading 52×52 tile: `text.book.closed.fill` icon 22sp, `IconFill.copy(alpha = 0.12f)` background, 12dp corner
- Title: "Open journal" (Inter semibold 16)
- Subtitle: "Write a prayer or note. Just for you." (Inter regular 12, `SubHeading`)
- Trailing chevron right
- Tap → push `ProfileRoute.PrayerJournal` (yes — Profile route, presented inside Devotion's nav stack — see "cross-stack navigation" below)

### Cross-stack navigation
The Profile tab also has an entry to PrayerJournal. iOS pushes `ProfileRoute.PrayerJournal` from inside the Devotion tab's nav stack so the back button returns to Devotion, not switches tabs. Mirror this on Android: Devotion's `NavGraph` should declare its own composable for `ProfileRoute.PrayerJournal` so pushing inside Devotion stays inside Devotion's stack.

```kotlin
// In DevotionNavGraph
composable<ProfileRoute.PrayerJournal> { PrayerJournalScreen() }
```

### Journal screen layout
- App bar: "Prayer Journal" / "A quiet record"
- Floating action button (or trailing toolbar `+`): create new entry
- List: cards by reverse chronological (newest first), grouped by month
- Each card: optional mood emoji, optional title, body excerpt clamped 4 lines, footer "Mar 14, 9:42 AM"
- Tap → editor view (full-screen text editor, debounced save)

---

## API

| Endpoint | When |
|---|---|
| (no API) | Alarms, journal — both local-only |

---

## Edge cases

- **System reboot** wipes `AlarmManager` schedules. Register a `BOOT_COMPLETED` receiver that re-schedules every enabled alarm from Room.
- **Date/time changed** by user → re-schedule.
- **Battery optimization** can prevent exact alarms. Surface a banner directing user to settings if `isIgnoringBatteryOptimizations() == false`.
- **App in background, alarm fires**: `setAlarmClock` exempts from Doze. Foreground service must start within 10s of alarm BroadcastReceiver receiving the intent (Android 12+ background activity start restrictions).
- **Alarm conflicts with system alarm**: don't try to coexist visually with system Clock alarms. Our alarms are a separate concept; show in our notification channel only.

---

## Screenshots needed

- `devotion-hub-empty.png`
- `devotion-hub-with-alarms.png`
- `devotion-set-alarm.png`
- `devotion-edit-alarm.png`
- `devotion-edit-alarm-snooze-on.png` (snooze duration row visible)
- `devotion-alarm-firing.png` (lock-screen + notification)
- `devotion-journal-list.png`
- `devotion-journal-editor.png`
