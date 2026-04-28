# Design System

Pixel-perfect parity with the iOS InFaith app. All values below are observed from the live app — no guesswork.

---

## Color tokens

Define in `ui/theme/Color.kt`. Override Material 3's `ColorScheme` so the seed generator doesn't drift the brand.

| Token | Light hex | Dark hex | iOS asset name | Usage |
|---|---|---|---|---|
| **IconFill** | `#FF6A00` | `#FF6A00` | `IconFill` | Brand accent — every CTA, active tab, daily verse reference, link, badge |
| **Background** | `#FFF7EE` | `#0E0E10` | system | Page background |
| **CardBG** | `#FFFFFF` | `#1C1C1F` | `cardBG` | Daily verse hero, list-row backgrounds |
| **DeepNavy** | `#1A2240` | `#E8E5DA` | `.primary` | Body text in light mode, light text in dark |
| **SubHeading** | `#7A6E5E` | `#9A8E78` | `SubHeading` | Section labels (`READING PLAN`, `CONTINUE READING`), subtitle text |
| **Outline** | `#D9D2C2` | `#3D3A33` | `Outline` | Disabled states, dashed borders |
| **VerseHighlight** | `#FFE4CC` | `#3A2614` | derived | Active verse during audio playback |
| **AlertDestructive** | `#E0432C` | `#FF5A4D` | system red | Logout, delete |

**Material 3 setup tip**: build a custom `ColorScheme` rather than `dynamicLightColorScheme()`. The brand's coral-orange clashes with Material You's user-photo-derived tints.

```kotlin
private val LightColors = lightColorScheme(
    primary = IconFill,
    onPrimary = Color.White,
    secondary = DeepNavy,
    background = Background,
    surface = CardBG,
    surfaceVariant = Background, // keep cards on cream
    onBackground = DeepNavy,
    onSurface = DeepNavy,
    error = AlertDestructive,
)
```

---

## Typography

Two font families. Both ship as font files (TTF/OTF), referenced via `R.font.*`.

### Inter (UI / body)

Variable font with five weights. Inter is on Google Fonts — use the Compose Google Fonts loader (`androidx.compose.ui.text.googlefonts`) or download the static OTFs and bundle.

| Weight name | Weight value | Used for |
|---|---|---|
| `regular` | 400 | Body, captions |
| `medium` | 500 | Subtitles, secondary buttons |
| `semibold` | 600 | Section headers, primary buttons, navigation titles |
| `bold` | 700 | Hero CTAs, paywall continue button |
| `black` | 900 | Rare — celebration moments only |

Type scale (size in `sp` for Android):

| Style | Size | Weight | Line height | Used in |
|---|---|---|---|---|
| `headerL` | 22 | semibold | 30 | Daily verse title (Playfair fallback to Inter), section heros |
| `headerM` | 18 | semibold | 26 | Card titles ("Refer InFaith") |
| `bodyL` | 16 | regular | 24 | Verse body, journal entries |
| `bodyM` | 14 | regular | 22 | Default body |
| `caption` | 12 | medium | 18 | Subtitles, "min left" |
| `label` | 11 | semibold | 16 | Section labels — uppercase, tracking +0.6 |
| `tabLabel` | 11 | medium | 14 | Bottom-nav labels |

### Playfair Display (editorial)

Used **only** for editorial hero text:
- Daily verse title (`Daily Promise`, etc.)
- Paywall hero headline
- Saved verse moment hero text
- Welcome screens

Bundle as `playfair_display_regular.ttf` and `playfair_display_bold.ttf`. **Do NOT use Playfair for tab labels, buttons, or toolbar titles** — those are always Inter.

```kotlin
val Playfair = FontFamily(
    Font(R.font.playfair_display_regular, FontWeight.Normal),
    Font(R.font.playfair_display_bold, FontWeight.Bold),
)
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)
```

---

## Spacing scale

iOS uses 4 / 8 / 12 / 14 / 16 / 18 / 20 / 24 / 28 / 32 as the working set. Define on `MaterialTheme.spacing` via a CompositionLocal:

```kotlin
data class AppSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val s: Dp = 12.dp,
    val m: Dp = 14.dp,    // most common card inner padding
    val l: Dp = 16.dp,    // page horizontal padding
    val xl: Dp = 20.dp,   // section padding
    val xxl: Dp = 24.dp,  // hero card padding
    val xxxl: Dp = 32.dp, // paywall section spacing
)
```

---

## Component primitives

### Cards
Outer corner radius **24dp** for hero cards (daily verse, plan hero, paywall sections).
Inner concentric: when an image lives inside a card, the **image's corner radius is 12dp**, padded 12dp from the card edge so the curves flow from the same center. This concentric pattern is applied throughout iOS — preserve it.

Stroke: `IconFill.copy(alpha = 0.25f)`, 1dp.
Shadow: `Color.Black.copy(alpha = 0.08f)`, blur 12dp, y-offset 4dp.

### Buttons

| Button | Background | Foreground | Height | Corner radius |
|---|---|---|---|---|
| Primary CTA | `IconFill` | white | 54dp | 16dp |
| Secondary | transparent | `IconFill` | 44dp | 12dp |
| Pill (small) | `IconFill` | white | 32dp | full (16dp) |
| Outline | transparent w/ 1dp `IconFill` stroke | `IconFill` | 40dp | 10dp |

### List rows (settings / nav rows)
- Height: 56dp minimum, with 14dp vertical padding around content
- Leading icon: 22dp, 14dp leading padding, 14dp gap to text
- Title: `Inter semibold 16`
- Subtitle: `Inter regular 13` in `SubHeading` color
- Trailing chevron: Material `chevron_right` 20dp, opacity 0.4

### App bar (`AppToolbar` equivalent)
- Two-line title: `Inter semibold 16` + `Inter medium 11` subtitle in `SubHeading`
- Back button: system back chevron only (no custom button, no title text on the chevron)
- Trailing action: optional, no Material 3 capsule background

### Bottom nav
- 4 visible tabs: Home, Bible, Devotion, Profile
- Icon: 24dp, tinted `IconFill` when selected, `SubHeading.copy(alpha = 0.7f)` when unselected
- Label: `Inter medium 11` (always visible, both states)
- Selected tab uses an **outlined-pill** background (`IconFill.copy(alpha = 0.12f)`, 999dp corner radius, 8dp horizontal padding around the icon+label group). Match Material 3's `NavigationBarItem` selected indicator.

### Audio mini-bar
- Height: 56dp
- Background: `MaterialTheme.colorScheme.surface` with `Modifier.background(BlurEffect)` if API 31+; fall back to translucent overlay on lower API
- Mounted **above** the nav bar (use `BottomAppBar` or a custom overlay anchored to the bottom inset, padded above the nav bar)
- Tap → expand into full-screen `ExpandedAudioPlayer` via `SharedTransitionLayout`

---

## Iconography

Tab and toolbar icons live in `assets/tab-icons/` as SVGs already converted from Material Symbols to match the iOS SF Symbol semantics. Drop them into `res/drawable/` and reference as `R.drawable.ic_*`.

| iOS SF Symbol | Android Material Symbol | File |
|---|---|---|
| `house` / `house.fill` | `home` / `home_filled` | `home.svg`, `home-filled.svg` |
| `text.book.closed` / `.fill` | `menu_book` / filled variant | `bible.svg`, `bible-filled.svg` |
| `leaf` / `leaf.fill` | `eco` / `spa_filled` | `devotion.svg`, `devotion-filled.svg` |
| `person` / `person.fill` | `person` / `person_filled` | `profile.svg`, `profile-filled.svg` |
| `calendar` | `calendar_month` | `calendar.svg` |
| `bell.fill` | `notifications` | `bell.svg` |
| `headphones` | `headphones` | `headphones.svg` |
| `alarm.fill` | `alarm` | `alarm.svg` |

For other in-app icons (back arrow, share, plus, chevron, etc.) use Material Symbols outlined at 24dp, tinted `IconFill` for active and `DeepNavy` for neutral. Full mapping in `reference/sf-symbol-mapping.md`.

---

## Dark mode

Light mode is the default. Dark mode swaps:
- `Background` → `#0E0E10`
- `CardBG` → `#1C1C1F`
- `DeepNavy` → `#E8E5DA` (text reversed)
- `SubHeading` → `#9A8E78`
- `IconFill` stays the same (coral pops on both backgrounds)

Use `isSystemInDarkTheme()` and the appropriate ColorScheme in `MaterialTheme`.

---

## Animation specs

| Element | Spec |
|---|---|
| Tab switch | Default Compose nav (no custom transition) |
| Sheet present (paywall, login overlay) | `slideInVertically` from bottom, 300ms easeOutCubic |
| Mini-bar → expanded player | `SharedTransitionLayout` shared element, 450ms spring (response 0.45, damping 0.86) — exact match to iOS `.spring(response: 0.45, dampingFraction: 0.86)` |
| Verse highlight pulse | 2-step opacity + scale, 600ms total |
| Pull-to-refresh | Material 3 default `PullToRefreshBox` |
| Audio play/pause icon morph | `Crossfade` with 120ms duration |

---

## Accessibility

- Minimum tap target: **44dp × 44dp**
- All icons have `contentDescription` (matching the iOS `accessibilityLabel`)
- Pinch-to-zoom in the verse reader is **disabled** by design (use the reader settings sheet — font size + font family — instead)
- Reduce-Motion: when `Settings.Global.TRANSITION_ANIMATION_SCALE == 0`, replace shared-element morph with a `Crossfade` and skip celebrate haptics
