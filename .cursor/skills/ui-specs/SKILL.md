# UI specs — per-screen padding / sizing tables

Concrete dp values measured from the iOS app at the iPhone 17 Pro reference resolution. Each section is a screen; each table is "build this exactly." Use these alongside `DESIGN_SYSTEM.md` (which has the global tokens).

---

## Conventions

- All values are **dp** (Compose `.dp`) unless the unit is `sp` (font size) or `°` (rotation).
- Padding format: **`(top, end, bottom, start)`** — Material/Android convention. When all four values are the same, written as a single number.
- Text styles: `family / weight / size sp / line-height sp / tracking sp`.
- Tokens (`IconFill`, `cardBG`, etc.) are defined in `reference/colors.kt`.

---

## Bottom navigation (always-on)

| Element | Value |
|---|---|
| Height | 80dp + bottom safe-area inset |
| Background | `MaterialTheme.colorScheme.surface` with 80% alpha + blur |
| Items | 4 (`Home`, `Bible`, `Devotion`, `Profile`) |
| Item layout | Icon (24dp) above label, 4dp gap |
| Selected indicator | Pill background `IconFill.copy(alpha=0.12f)`, 999dp corner, hugs icon+label with 12dp horizontal padding, 4dp vertical |
| Selected icon tint | `IconFill` |
| Selected label | Inter Medium 11sp, `IconFill` |
| Unselected icon tint | `MaterialTheme.colorScheme.onSurface.copy(alpha=0.65f)` |
| Unselected label | Inter Medium 11sp, same color as icon |
| Top hairline | 1dp `Outline.copy(alpha=0.3f)` |

---

## Audio mini-bar (above bottom nav, when session active)

| Element | Value |
|---|---|
| Height | 56dp (excluding 2dp progress strip) |
| Horizontal margin | 12dp on each side (iOS 17/18 — no margin in iOS 26 accessory slot) |
| Bottom margin from nav bar | 0dp (sits flush above nav) |
| Background | `MaterialTheme.colorScheme.surface.copy(alpha=0.95f)` + `BlurEffect(20dp, 20dp)` if API ≥ 31 |
| Border | 1dp `IconFill.copy(alpha=0.18f)` |
| Corner radius | 14dp |
| Internal padding | (0, 10, 0, 10) horizontal; vertical 6dp |
| Artwork tile | 40dp × 40dp, 8dp corner, `IconFill.copy(alpha=0.15f)` background, centered initial letter Inter Bold 18sp `IconFill` |
| Title | Inter SemiBold 13sp, max 1 line, `onSurface` |
| Subtitle | Inter Regular 11sp, max 1 line, `onSurface.copy(alpha=0.6f)` |
| Title-subtitle row gap | 2dp |
| Play/pause button | 36dp circle, `IconFill` background, white icon 16sp |
| Stop button | 30dp circle, `IconFill.copy(alpha=0.10f)` background, `onSurface.copy(alpha=0.6f)` icon 11sp |
| Progress strip (bottom) | 2dp tall, `IconFill` fill, full width minus 1dp horizontal margin |

---

## Header (Home tab)

| Element | Value |
|---|---|
| Outer padding | (10, 20, 10, 20) |
| Vertical alignment | center |
| Greeting icon | 20sp, `IconFill` (`cloud_sun_fill` or platform alt) |
| Greeting text | Inter SemiBold 14sp, all-caps, `IconFill`, 8dp gap from icon |
| Calendar icon button | 44dp tap target, 20sp glyph, `IconFill` |
| Notifications bell button | 44dp tap target, 20sp glyph, `IconFill` |
| Bell badge | min 16dp × 16dp circle, `red`, white text Inter Bold 10sp, offset (-6, 6) from glyph |
| Spacer between greeting and trailing icons | flexible (filled to align right) |
| Gap between calendar and bell | 12dp |

---

## Daily verse hero card (Home)

```
[ outer card ]                        ← 24dp corner, IconFill 25% stroke 1dp, 8% black shadow blur 12 y4
  ┌──────────────────────────────┐
  │ [ image, 12dp inner corner ] │   ← height 150dp, full width minus 12dp inner padding
  └──────────────────────────────┘
  ┌──────────────────────────────┐
  │ Title (optional)             │
  │ Reference · Version  [pill]  │
  │                              │
  │ Verse body (reader font)     │
  │                              │
  │ Explanation: …               │
  │                              │
  │ [ Play  ]   [↗]              │
  └──────────────────────────────┘
```

| Element | Value |
|---|---|
| Outer horizontal margin | 16dp |
| Card padding | 12dp (all sides) |
| Card corner radius | 24dp |
| Card background | `cardBG` |
| Card border | 1dp `IconFill.copy(alpha=0.25f)` |
| Card shadow | `Color.Black.copy(alpha=0.08f)`, blur 12dp, y 4dp |
| Spacing between image and title block | 16dp (the image's bottom to the next element's top) |
| Image height | 150dp |
| Image corner radius | 12dp |
| Image fallback (no URL) | linear gradient `IconFill 0.15` topLeading → `IconFill 0.05` bottomTrailing, centered `book.closed.fill` 40sp opacity 0.3 |
| Title (when present) | Playfair Bold 22sp, line-height 30sp, `onSurface`, multiline |
| Reference + Version row top padding | 0 (uses block's natural gap) |
| Reference text | Inter SemiBold 13sp, `IconFill` |
| Version text | Inter Medium 12sp, `IconFill`, 8dp gap from reference |
| Play chapter pill | wraps content, padding (6, 10, 6, 10), 999dp corner, `IconFill` background, white text Inter SemiBold 11sp + book.fill icon 10sp at 4dp gap |
| Verse body padding-top | 4dp |
| Verse body | reader font (default Inter Regular 16sp), line-height 22sp, line-spacing 6dp, `onSurface` |
| Explanation padding-top | 6dp |
| Explanation label "Explanation: " | Inter SemiBold 14sp, `IconFill` |
| Explanation body | Inter Regular 14sp, line-height 21sp, `onSurface.copy(alpha=0.85f)` |
| Action row top padding | 16dp |
| Action row layout | Play button + 12dp gap + Share button |
| Play button | flexible width (fills remaining), height 40dp, 10dp corner, `IconFill` background, white text Inter Medium 14sp + icon 12sp |
| Share button | 44dp × 40dp, 10dp corner with 1dp `IconFill` stroke, no fill, `IconFill` icon 14sp |

---

## Continue Reading card (Home)

| Element | Value |
|---|---|
| Outer horizontal margin | 20dp |
| Card padding | 14dp all sides |
| Card corner radius | 18dp |
| Card background | `cardBG` |
| Card border | 1dp `IconFill.copy(alpha=0.18f)` |
| Leading tile | 52dp × 52dp, 12dp corner, `IconFill.copy(alpha=0.12f)` background, `book.fill` icon 22sp `IconFill` |
| Tile-text gap | 14dp |
| Section label | "CONTINUE READING" Inter Medium 11sp tracking 0.6 uppercase, `SubHeading` |
| Title | "{bookName} {chapter}" Inter SemiBold 17sp, `onSurface`, 4dp top from label |
| Sub | "Opened {timeAgo}" Inter Regular 13sp, `SubHeading`, 4dp top from title |
| Trailing chevron | 13sp, `SubHeading.copy(alpha=0.6f)`, 14dp leading gap |

---

## Continue Listening card (Home, premium only)

Same chrome as Continue Reading. Differences:

| Element | Value |
|---|---|
| Leading tile icon | `headphones` 22sp `IconFill` |
| Section label | "CONTINUE LISTENING" |
| Below title — progress bar | 4dp tall capsule, `IconFill.copy(alpha=0.18f)` track, `IconFill` fill, top padding 6dp |
| Minutes-left text | Inter Medium 11sp, `SubHeading`, 8dp left of progress bar (or below if narrow) |
| Trailing | 36dp circle, `IconFill` background, `play.fill` icon 14sp white |

---

## Saved Verse Moment card (Home)

| Element | Value |
|---|---|
| Outer margin | 20dp |
| Card padding | 14dp all sides |
| Card corner radius | 18dp |
| Card border | 1dp `IconFill.copy(alpha=0.20f)` |
| Bookmark icon | 16sp `IconFill`, 8dp gap to label |
| Section label | "FROM YOUR SAVED VERSES" Inter Medium 11sp tracking 0.6 uppercase, `IconFill` |
| Body | verse excerpt Inter Regular 14sp `onSurface`, 3-line max with ellipsis, top padding 8dp |

---

## Refer InFaith card (Home, bottom)

| Element | Value |
|---|---|
| Outer margin | 16dp horizontal, 20dp bottom |
| Card padding | 12dp all sides |
| Card corner radius | 24dp |
| Card border | 1dp `IconFill.copy(alpha=0.25f)` (light) / `Color.Transparent` (dark) |
| Hero image | full width, 126dp tall, 12dp corner, `scaledToFill` |
| Image-title gap | 10dp |
| Title | "Refer InFaith" Inter SemiBold 18sp, `onSurface`, centered |
| Subtitle | "Your generosity helps our community grow" Inter Regular 14sp, `SubHeading`, 4dp top from title, centered |
| Subtitle to button gap | 6dp |
| Refer button | 216dp wide × 36dp tall, 8dp corner, `IconFill` background, white Inter SemiBold 14sp + share icon 18dp at 8dp gap |
| Button-bottom padding | 6dp |

---

## App bar (`AppToolbar`)

iOS uses the project's custom `appToolbar(title, subtitle, trailing?)` pattern. Android equivalent should match exactly:

| Element | Value |
|---|---|
| Height | 56dp + status-bar inset |
| Background | `surface` |
| Hairline (bottom) | 1dp `Outline.copy(alpha=0.4f)` (light) / 1dp `Outline.copy(alpha=0.3f)` (dark) |
| Leading back button | system back chevron only, 44dp tap target, `onSurface` |
| Title | Inter SemiBold 16sp, `onSurface`, max 1 line |
| Subtitle | Inter Medium 11sp, `SubHeading`, max 1 line |
| Title-subtitle gap | 2dp |
| Title block alignment | leading on iOS 17/18, principal on iOS 26+ — Android: leading (matches iOS 17/18) |
| Trailing action | optional, 44dp tap target, no Material 3 capsule background |

The leading back chevron is the system one — **no text label** (the screen the user came from is implied).

---

## Devotion hub

| Element | Value |
|---|---|
| Page outer padding | (8, 0, 24, 0) (top, end, bottom, start) — sections handle their own horizontal |
| Section block (alarms / journal) | 20dp horizontal padding, 24dp gap between sections |
| Section label | "INFAITH ALARMS" / "PRAYER JOURNAL" Inter SemiBold 11sp tracking 0.6 uppercase, `SubHeading` |
| Section header row | label flex 1 + trailing action ("+ New" or none) |
| "+ New" trailing | Inter SemiBold 12sp `IconFill`, with leading `+` icon 12sp |
| Section header to content gap | 12dp |

### Empty alarms inline prompt
| Element | Value |
|---|---|
| Container padding | (14, 14, 14, 14) |
| Background | `IconFill.copy(alpha=0.06f)` |
| Border | 1dp `IconFill.copy(alpha=0.18f)` dashed (intervals 6dp dash, 4dp gap) |
| Corner radius | 14dp |
| Layout | row, 10dp gap |
| Icon | `plus.circle.fill` 16sp medium, `IconFill` |
| Text | "Set your first InFaith alarm" Inter Medium 14sp, `IconFill` |

### Alarm card
| Element | Value |
|---|---|
| Card padding | 16dp |
| Corner radius | 18dp |
| Background | `cardBG` |
| Border | 1dp `IconFill.copy(alpha=0.20f)` |
| Time | Inter SemiBold 26sp rounded, `onSurface` |
| Repeat-days summary | Inter Medium 13sp, `SubHeading`, 4dp top from time |
| Time-period accent | morning (5–11): `IconFill`; afternoon: `Color(0xFFE89E5F)`; evening (17+): `Color(0xFF6B7BA3)` — small dot 8dp left of time |
| Trailing toggle | Material `Switch`, `IconFill` thumb when on |

### Journal "Open journal" card
| Element | Value |
|---|---|
| Card padding | 14dp |
| Corner radius | 18dp |
| Background | `cardBG` |
| Border | 1dp `IconFill.copy(alpha=0.18f)` |
| Leading tile | 52dp × 52dp, 12dp corner, `IconFill.copy(alpha=0.12f)`, `text.book.closed.fill` 22sp `IconFill` |
| Title | "Open journal" Inter SemiBold 16sp, `onSurface` |
| Subtitle | "Write a prayer or note. Just for you." Inter Regular 12sp, `SubHeading`, 4dp top |
| Trailing chevron | 13sp, `SubHeading.copy(alpha=0.6f)` |

---

## Set / Edit alarm form

The form is a vertical scroll of cards on the page background (`MaterialTheme.colorScheme.surfaceVariant`).

| Element | Value |
|---|---|
| Page padding | 16dp horizontal, 24dp top, 24dp bottom |
| Card spacing | 16dp gap between cards |
| Card padding | 16dp all sides |
| Card corner radius | 18dp |
| Card background | `MaterialTheme.colorScheme.surface` |

### Time wheel card
- Just hosts a `TimePicker` (Material 3 `TimePicker(state, layoutType = TimePickerLayoutType.Vertical)`) centered. No additional decoration.

### Settings card rows
| Element | Value |
|---|---|
| Row min height | 56dp |
| Row vertical padding | 14dp |
| Row leading icon | 22dp, `IconFill` |
| Icon-text gap | 14dp |
| Row title | Inter SemiBold 16sp `onSurface` |
| Trailing value text | Inter Regular 14sp `SubHeading` |
| Row separator (between rows in same card) | 1dp `Outline.copy(alpha=0.2f)` from icon-end to row-end |
| Tap state | ripple |

### Repeat row inline expand
- Tap the Repeat row → row reveals below a chip group:
  - 7 day chips (S M T W T F S) — 32dp height, 32dp width each, 8dp corner, multi-select. Selected: `IconFill` filled, white text. Unselected: transparent with 1dp `Outline` border.
  - Below chips, 4 preset buttons in a row with 8dp gap: "Once", "Weekdays", "Weekends", "Daily" — same chip styling.
  - Animated expand/collapse: 200ms easeInOut

### Snooze toggle row
- Same row layout
- Trailing = `Switch`
- When ON, reveals a "Snooze duration" row below with current value + chevron-right (tap → opens duration picker sheet)

### Delete (edit screen only)
- Bottom card, full-width destructive button
- Height 56dp
- Background `cardBG`, border 1dp `AlertDestructive.copy(alpha=0.4f)`, corner 14dp
- Text "Delete" Inter SemiBold 16sp `AlertDestructive`

---

## Profile root

| Element | Value |
|---|---|
| Page background | `surfaceVariant` (cream) |
| Top padding | 0 (under app bar) |
| Header card outer margin | 16dp horizontal, 16dp top |
| Header card padding | 24dp all sides |
| Header card corner | 24dp |
| Header card border | 1dp `IconFill.copy(alpha=0.18f)` |
| Avatar | 92dp circle, centered |
| Avatar fallback | initials letter Playfair Bold 36sp `IconFill` over `IconFill.copy(alpha=0.15f)` background |
| Name | Inter SemiBold 22sp `onSurface`, 16dp top from avatar |
| Email | Inter Regular 14sp `SubHeading`, 4dp top from name |
| Edit Profile pill | 32dp height, padding (8, 16, 8, 16), 16dp corner, `IconFill.copy(alpha=0.12f)`, text `IconFill` Inter SemiBold 13sp, 12dp top from email |
| Bible Journey card outer margin | 16dp horizontal, 16dp top |
| Bible Journey card padding | 24dp |
| Section label | Inter SemiBold 11sp tracking 0.6 uppercase, `SubHeading`, padding (12, 24, 6, 24) above each section |
| Settings row container | full-width, no horizontal margin (rows have their own internal padding) |

### Settings row
| Element | Value |
|---|---|
| Min height | 56dp |
| Vertical padding | 14dp |
| Horizontal padding | 24dp |
| Leading icon | 22dp `IconFill` |
| Icon-text gap | 14dp |
| Title | Inter SemiBold 16sp `onSurface` |
| Subtitle (when present) | Inter Regular 13sp `SubHeading`, 2dp top |
| Trailing chevron | 20dp, `SubHeading.copy(alpha=0.4f)` |
| Tap state | ripple, no bounce |
| Row separator (between rows in same group) | 1dp `Outline.copy(alpha=0.2f)`, indent 60dp from start |

### Logout button (full-width)
| Element | Value |
|---|---|
| Outer margin | 16dp horizontal, 24dp top, 32dp bottom |
| Height | 56dp |
| Corner | 16dp |
| Background | transparent |
| Border | 1dp `AlertDestructive.copy(alpha=0.4f)` |
| Text + icon | "Logout" Inter SemiBold 16sp `AlertDestructive`, leading icon `power` 18sp same color |
| Press state | `AlertDestructive.copy(alpha=0.08f)` background fade |

---

## Paywall sheet

Full-screen modal. Backdrop is a soft gradient (warm peach in light, warm graphite in dark).

| Element | Value |
|---|---|
| Backdrop light | linear top→bottom: `Color(0xFFFFF7EE)` → `Color(0xFFFFE4D9)` with `IconFill.copy(alpha=0.04f)` overlay |
| Backdrop dark | linear top→bottom: `Color(0xFF1A1416)` → `Color(0xFF0F0B0C)` with `IconFill.copy(alpha=0.06f)` overlay |
| Top safe-area | grabber at 8dp from top |
| Grabber | 36dp wide × 5dp tall pill, `onSurface.copy(alpha=0.3f)`, 999dp corner |
| Outer scroll padding | (28, 0, 32, 0) |
| Hero block padding | 24dp horizontal, 4dp top |
| Hero headline | Playfair Bold 32sp line-height 40sp `onSurface`, multiline |
| Hero subtitle | Inter Regular 15sp line-height 22sp `SubHeading`, 12dp top from headline |
| Feature list padding | 28dp horizontal |
| Feature row | icon (`check_circle_filled` 18sp `IconFill`) + 12dp gap + text Inter Medium 15sp `onSurface`, 14dp vertical between rows |
| Product list padding | 20dp horizontal, 28dp top from features |
| Product card | full width, padding 16dp, 16dp corner, `cardBG`, 12dp gap between cards |
| Product card border (selected) | 2dp `IconFill` |
| Product card border (unselected) | 1dp `Outline` |
| Product plan name | Inter SemiBold 17sp `onSurface` |
| Product price | Inter Bold 22sp `onSurface` |
| Best-value badge | Inter Bold 10sp uppercase `IconFill`, padding (4, 8, 4, 8), 999dp corner, `IconFill.copy(alpha=0.12f)` background |
| Intro-offer pill | Inter Medium 12sp `IconFill`, padding (4, 10, 4, 10), 999dp corner, transparent with 1dp `IconFill` stroke |
| Error banner | full-width, 14dp padding, 14dp corner, `AlertDestructive.copy(alpha=0.12f)` background, `AlertDestructive` text Inter Medium 13sp |
| CTA button | full width, 54dp height, 16dp corner, `IconFill` background, white Inter Bold 16sp + icon 13sp at 8dp gap |
| Restore button | 36dp tap target, Inter Medium 13sp `IconFill` |
| Legal block | Inter Regular 11sp `onSurface.copy(alpha=0.55f)`, centered |

---

## Calendar

| Element | Value |
|---|---|
| Page padding | 16dp horizontal, 8dp top |
| Calendar card outer margin | 20dp horizontal |
| Calendar card padding | 24dp all sides |
| Calendar card border | 2dp `IconFill.copy(alpha=0.4f)` dashed (intervals 8/6) |
| Calendar card corner | 24dp |
| Card background | transparent (page background shows through) |
| Month nav row gap | 0dp (icons + month name fill row evenly) |
| Prev/next chevron | 16sp SemiBold, `IconFill`, 44dp tap target |
| Month name | Inter SemiBold 20sp `onSurface`, centered |
| Day-name row | 7-column even split, label "Sun" "Mon" etc. Inter Medium 14sp `SubHeading`, height 32dp |
| Day cell | 40dp × 40dp tap target |
| Day number | Inter Medium 14sp |
| Day with event background | `IconFill` filled, white text |
| Day without event | transparent, `SubHeading` text |
| Day cell corner | 8dp |
| Day grid row spacing | 10dp |
| Loading | `CircularProgressIndicator` size 32dp `IconFill`, centered with 16dp top from grid |

---

## Bible verse view (reader)

| Element | Value |
|---|---|
| Page background | `surface` |
| Chapter nav row height | 44dp |
| Chapter nav row padding | (0, 16, 0, 16) |
| Prev/next chevron | 18sp SemiBold, 44dp tap target, `IconFill` (disabled = `Outline`) |
| Chapter name | "Chapter {N}" Inter SemiBold 17sp `onSurface`, centered (flexible width) |
| Verses scroll padding | 16dp horizontal, 16dp top, 100dp bottom (clear of mini-bar) |
| Verse row internal padding | 4dp top, 12dp bottom |
| Verse number | superscript Inter SemiBold 11sp `IconFill`, baseline-aligned with verse start |
| Verse number to text gap | 4dp |
| Verse text | reader font + size (default Inter Regular 16sp), line-height 24sp, `onSurface` |
| Active verse highlight background | `VerseHighlight`, 8dp corner, padding (8, 12, 8, 12) |
| Active verse highlight transition | 240ms ease, scale 1.0 → 1.02 |

---

## Bible audio player

The full-screen verse-by-verse audio player (separate from the always-on mini-bar / expanded player).

| Element | Value |
|---|---|
| Top app bar | as `AppToolbar`, title = book + chapter (e.g. "Genesis 1") |
| Trailing app bar action | AirPlay/Cast button, 24dp `IconFill` |
| Hero "now playing" card outer margin | 16dp horizontal, 16dp top |
| Hero card padding | 24dp |
| Hero card corner | 24dp |
| Hero card background | gradient `IconFill.copy(alpha=0.12f)` to `IconFill.copy(alpha=0.04f)` topLeading→bottomTrailing |
| Hero chapter number | Playfair Bold 56sp `IconFill`, centered |
| Hero book name | Inter SemiBold 16sp `onSurface`, 8dp top from chapter |
| Audio scrubber outer margin | 16dp horizontal, 24dp top |
| Scrubber height | 4dp track + 16dp thumb |
| Scrubber active color | `IconFill` |
| Scrubber inactive color | `IconFill.copy(alpha=0.18f)` |
| Time / time-remaining | Inter Regular 12sp `SubHeading`, 8dp top from scrubber, edges padding 16dp |
| Transport row outer padding | 24dp horizontal, 32dp top |
| Skip-back-15 button | 44dp tap target, icon 28sp `onSurface` |
| Play/pause button (large) | 76dp circle, `IconFill` background, white icon 30sp |
| Skip-forward-15 button | same as skip-back-15, 32dp gap on each side of play/pause |
| Bottom row outer padding | 16dp horizontal, 24dp top |
| Sleep timer / speed chip | wraps content, padding (6, 12, 6, 12), 12dp corner, transparent with 1dp `Outline`, Inter Medium 13sp `onSurface` |

---

## Layout invariants (apply everywhere)

- **Status bar**: never style; let the system render.
- **Safe areas**: respect `WindowInsets.systemBars` everywhere; never hard-set status-bar height.
- **Tap targets**: minimum 44dp × 44dp.
- **Hit-slop**: small icon buttons should expand their touchable area to the 44dp minimum even if visual is smaller.
- **Ripple**: Material 3 `LocalRippleConfiguration` with `IconFill.copy(alpha=0.20f)` color so default ripple matches brand.
- **Edge-to-edge**: app is edge-to-edge (no system bar background colors). Set `WindowCompat.setDecorFitsSystemWindows(window, false)` and use `Modifier.systemBarsPadding()` or `safeDrawingPadding()` per surface.
- **RTL**: app is LTR-only in v1. Don't waste cycles testing RTL.
