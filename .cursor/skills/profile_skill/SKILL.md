# Profile tab

Account, activity, sub-screens, subscription, settings. Guest users see a non-dismissible login overlay.

## Checklist

- [ ] Profile root: avatar + name + email, Bible Journey card, sectioned settings list
- [ ] Edit Profile sub-screen
- [ ] Saved Verses sub-screen with collection management + filter sheet
- [ ] Saved Verses (all) deep view
- [ ] Prayer Journal sub-screen (also reachable from Devotion)
- [ ] Privacy Settings sub-screen
- [ ] FAQs sub-screen
- [ ] About sub-screen
- [ ] Subscription detail (when premium) — plan name + renewal date + Manage subscription button
- [ ] Change Voice (audio voice picker — Female / Male, persists to DataStore)
- [ ] Logout button with confirm alert + spinner-on-button progress
- [ ] Login overlay for guests (non-dismissible)

---

## Profile root layout

```
┌──────────────────────────────────────┐
│ [back]    Profile                    │  ← AppToolbar
├──────────────────────────────────────┤
│                                      │
│  ┌────────────────────────────────┐ │
│  │     [avatar 92dp]               │ │  ← header card
│  │                                  │ │
│  │     Manoj Kumar                  │ │
│  │     manoj@example.com            │ │
│  │     [Edit profile]               │ │
│  └────────────────────────────────┘ │
│                                      │
│  ┌────────────────────────────────┐ │
│  │ BIBLE JOURNEY                   │ │  ← stats card
│  │                                  │ │
│  │ 526 verses · 45 chapters         │ │
│  │ ▓▓▓▓░░░░░░ 3.8% of the Bible     │ │
│  │ 8-day streak · 16 days active    │ │
│  └────────────────────────────────┘ │
│                                      │
│  ACCOUNT                             │
│  [✏️] Edit Profile                   │
│                                      │
│  ACTIVITY                            │
│  [📓] Prayer Journal                  │
│  [🔖] Saved Verses                    │
│                                      │
│  SUBSCRIPTION                        │
│  [✨] InFaith Premium                 │  ← if premium: subtitle "Active — view & manage"
│                                       │     if not: subtitle "Audio Bible, voiced daily verse, more"
│                                      │
│  SETTINGS                            │
│  [🎤] Change Voice                    │
│  [🛡] Privacy Settings                │
│  [❓] FAQs                            │
│  [ℹ️] About                           │
│                                      │
│  [⏻ Logout]                          │  ← destructive, full-width
│                                      │
└──────────────────────────────────────┘
```

---

## Header card

- 92dp circular avatar (`avatar_url` from profile, fallback to initials over `IconFill.copy(alpha=0.15f)` background)
- Name: Inter semibold 22sp, primary
- Email: Inter regular 14sp, `SubHeading`
- "Edit profile" pill: 32dp tall, `IconFill.copy(alpha=0.12f)` background, `IconFill` text, 16dp corner
- Card: 24dp corner, 1dp `IconFill.copy(alpha=0.18f)` stroke, `cardBG`, padding 24dp

---

## Bible Journey card (stats)

Drives off `GET /api/v1/users/me/activity`:
- Big number: `total_verses_read` verses · `total_chapters_read` chapters
- Progress bar: `total_chapters_read / 1189` (Protestant canon total)
- Footer row: streak · days_active

Refresh on screen mount + on every tab-switch back to Profile.

---

## Settings rows (`SettingsRow`)

Reusable composable:
```kotlin
@Composable
fun SettingsRow(
    iconRes: Int, title: String, subtitle: String? = null,
    onClick: () -> Unit = {}, trailing: @Composable () -> Unit = { ChevronRight() }
) { /* ... */ }
```
Each row is 56dp min, 14dp vertical padding, 14dp leading, leading icon 22dp tinted `IconFill`.

Section labels above groups: Inter medium 11 uppercase tracking 0.6, `SubHeading`, padded 24dp horizontal + 12dp top.

---

## Logout

Tapping Logout shows an `AlertManager` confirm alert:
- Title: "Sign out?"
- Body: "You'll be signed out of your account. Saved verses sync first."
- Cancel | Sign out (destructive, red)

The destructive button wires its async work through `AlertManager.onConfirm: suspend () -> Unit`, with `isWorking: Boolean` driving:
- A spinner inside the button alongside the text "Sign out…" (per Apple HIG)
- Cancel button disabled
- Tap-to-dismiss disabled
- Auto-dismiss on completion

```kotlin
fun showLogoutAlert() {
    alertManager.show(
        title = "Sign out?",
        body = "You'll be signed out of your account. Saved verses sync first.",
        actionTitle = "Sign out",
        actionStyle = AlertActionStyle.Destructive,
        onConfirm = { authRepo.logout() }
    )
}
```

See `flows/auth.md` for the full logout state machine.

---

## Sub-screens

### Edit Profile
- Form fields: full name, age group (segmented), country (picker), zipcode
- Avatar picker: tap avatar → photo picker (Photos via `PickVisualMediaRequest`)
- Upload progress bar overlays the avatar during upload
- Save button (top app bar trailing, disabled until form is dirty)
- API: `PATCH /api/v1/users/me`, `POST /api/v1/users/me/avatar` (multipart with progress)

### Saved Verses
- Top: filter sheet trigger ("All • By book • By collection")
- List: each card shows reference + version + verse text excerpt + saved-at date
- Long-press: edit-mode (multi-select for delete or move to collection)
- Tap a verse → push verse view in Bible tab (book, chapter, scrolled to that verse)
- Empty state: "Save verses you love. They'll show up here." + open Bible CTA
- API: drives off `SavedVersesRepository`'s Room flow (already synced in background)

### Saved Verses (All) — deep dive
Single ungrouped scroll of all saved verses. Filterable.

### Prayer Journal
See `flows/devotion.md` § "Prayer Journal."

### Privacy Settings
- Toggle: "Push notifications" (deep-link to system app settings if denied)
- Toggle: "Audio in Notification" (whether daily-verse audio plays in lock-screen rich notifications — Android-specific, iOS doesn't have)
- Link: Privacy Policy (open external URL via `Intent.ACTION_VIEW`)
- Link: Terms of Use

### FAQs
- Static accordion list (markdown content bundled with the app)

### About
- App version (build config)
- "Made with ❤️ in India" or similar tagline
- Link to website
- Open-source licenses screen (use `OssLicensesMenuActivity` from Play Services or a custom Compose screen)

### Subscription Detail
Only shown if `iap.isPremium == true`.
- Plan name: "InFaith Premium · Yearly" / "Monthly"
- Renewal date / expiration date
- "Manage subscription" button → opens Play Store subscription management:
  ```kotlin
  val intent = Intent(Intent.ACTION_VIEW,
      Uri.parse("https://play.google.com/store/account/subscriptions?sku=$productId&package=$packageName"))
  ```

### Change Voice
- Two-option card list: Female (default) / Male
- Persists to DataStore (`audio_voice_preference`); next chapter audio request uses this voice's CDN URL pattern
- Naming convention: `{verse_id}_female.mp3` vs `{verse_id}_male.mp3`

---

## Guest overlay

Guest users (`isGuest == true`) accessing Profile see a non-dismissible login overlay covering the screen:

```
┌──────────────────────────────────────┐
│         [InFaith logo, 80dp]         │
│                                      │
│    Sign in to view your profile      │
│    Save verses, sync across devices  │
│                                      │
│    [Continue with Google]            │
│    [Continue with phone]             │
│                                      │
│        Continue browsing             │  ← takes them back to Home (not dismissable here)
└──────────────────────────────────────┘
```

iOS uses `LoginOverlayModifier` with `isPresented = isGuest && selectedTab == .profile`, `isDismissable = false`.

Android equivalent: a `ModalBottomSheet` with `properties = ModalBottomSheetProperties(securePolicy = ..., shouldDismissOnBackPress = false)` OR an overlay Box that intercepts touches:

```kotlin
@Composable
fun LoginOverlay(visible: Boolean, onSignIn: () -> Unit, onContinueBrowsing: () -> Unit) {
    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) { /* consume all gestures */ awaitPointerEventScope { while (true) { awaitPointerEvent() } } }) {
            // content
        }
    }
}
```

Tapping "Continue browsing" sets `selectedTab = Tab.Home` (which un-mounts the overlay since it was gated on the Profile tab).

---

## API

| When | Endpoint |
|---|---|
| Profile mount | `GET /api/v1/users/me` |
| Profile mount | `GET /api/v1/users/me/activity` |
| Profile mount (premium) | `GET /api/v1/me/iap` |
| Edit profile save | `PATCH /api/v1/users/me` |
| Avatar upload | `POST /api/v1/users/me/avatar` |
| Logout | `POST /api/v1/auth/logout` (5s timeout) |

---

## Screenshots needed

- `profile-root-light.png`
- `profile-root-dark.png`
- `profile-root-guest.png` (with login overlay)
- `profile-edit.png`
- `profile-saved-verses.png`
- `profile-saved-verses-edit-mode.png`
- `profile-saved-verses-filter.png`
- `profile-prayer-journal.png`
- `profile-prayer-journal-editor.png`
- `profile-privacy.png`
- `profile-faqs.png`
- `profile-about.png`
- `profile-subscription-detail.png`
- `profile-change-voice.png`
- `profile-logout-confirm.png` (alert with spinner)
