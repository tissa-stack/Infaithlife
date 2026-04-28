# Home screen

> **Tab**: Home · **Pushed by**: tab selection (root of Home stack)

![Home — light](../../screenshots/home-loaded-light.png)
![Home — dark](../../screenshots/home-loaded-dark.png)

---

## Layout (top → bottom)

```
┌───────────────────────────────────────────────┐
│ [☁️] GOOD AFTERNOON           [📅] [🔔₃]      │  Header
├───────────────────────────────────────────────┤
│                                                │
│  ┌─────────────────────────────────────────┐  │
│  │  [hero image, 150dp tall, 12dp corner]  │  │  Daily verse hero card
│  │                                         │  │
│  │  Daily Promise                          │  │
│  │  John 15:15 · KJV     [📖 Play chapter] │  │
│  │                                         │  │
│  │  Henceforth I call you not servants;   │  │
│  │  for the servant knoweth not what...   │  │
│  │                                         │  │
│  │  Explanation: God elevates trust...     │  │
│  │                                         │  │
│  │  [▶ Play                ]    [↗]        │  │
│  └─────────────────────────────────────────┘  │
│                                                │
│  ┌──────────────────────────────────────┐     │  Continue Reading (when applicable)
│  │  [📖]  CONTINUE READING        →      │     │
│  │        John 15                        │     │
│  │        Opened 3 hr. ago               │     │
│  └──────────────────────────────────────┘     │
│                                                │
│  ┌──────────────────────────────────────┐     │  Continue Listening (premium only,
│  │  [🎧]  CONTINUE LISTENING             │     │   when applicable)
│  │        John 15                        │     │
│  │        ▓▓▓▓▓░░░░░░ 12 min left  [▶]   │     │
│  └──────────────────────────────────────┘     │
│                                                │
│  ┌──────────────────────────────────────┐     │  Saved Verse Moment (when there
│  │  🔖 FROM YOUR SAVED VERSES            │     │   are saved verses)
│  │      "the day from the night..."     │     │
│  └──────────────────────────────────────┘     │
│                                                │
│  ┌─────────────────────────────────────────┐  │  Refer card (always present)
│  │  [refer-friends image]                  │  │
│  │  Refer InFaith                          │  │
│  │  Your generosity helps our community    │  │
│  │           [↗ Refer now]                 │  │
│  └─────────────────────────────────────────┘  │
└───────────────────────────────────────────────┘
                                                  ↓ bottom nav (always-on)
                                                  ↓ audio mini-bar (above nav, when active)
```

---

## Elements

### Header row
| Property | Value |
|---|---|
| Padding | `(top 10dp, end 20dp, bottom 10dp, start 20dp)` |
| Vertical alignment | center |

**Greeting**: weather glyph 20sp `IconFill` + 8dp gap + text Inter SemiBold 14sp `IconFill`, all-caps. Three text variants by hour:
- 5–11 → `GOOD MORNING`
- 12–16 → `GOOD AFTERNOON`
- else → `GOOD EVENING`

**Calendar button**: 44dp tap target, 20sp `calendar` glyph `IconFill`. Tap → push Calendar screen onto Home stack.

**Notifications bell**: 44dp tap target, 20sp `bell.fill` glyph `IconFill`. With unread badge: min 16×16 red circle, white text Inter Bold 10sp, offset (-6, 6). Tap → push Notifications screen onto Home stack.

Calendar→bell gap: 12dp.

---

### Daily verse hero card

**Container**:
- Outer horizontal margin: 16dp
- Padding: 12dp all sides
- Corner: 24dp
- Background: `cardBG`
- Border: 1dp `IconFill.copy(alpha=0.25f)`
- Shadow: black 8% alpha, blur 12dp, y 4dp

**Image** (top of card):
- Height: 150dp
- Width: fill (within card padding)
- Corner radius: 12dp (concentric — inner radius nests with outer 24dp)
- Source: `dailyVerse.image_url`; cache via Coil disk cache + per-verse cache key
- Fallback: linear gradient `IconFill 15%` topLeading → `IconFill 5%` bottomTrailing, with centered `book.closed.fill` 40sp opacity 0.3

Gap below image: 16dp.

**Title** (optional — only if `dailyVerse.title != null`):
- `Playfair Bold 22sp` line-height 30sp
- Color: `onSurface`
- Multi-line allowed

**Reference + version + Play chapter row**:
- Reference text: Inter SemiBold 13sp `IconFill`
- Version text: Inter Medium 12sp `IconFill`, 8dp gap from reference
- Spacer fills row
- Play chapter pill (trailing):
  - Wraps content
  - Padding `(6dp, 10dp, 6dp, 10dp)`
  - Background: `IconFill`
  - Corner: 999dp (full pill)
  - Content: `book.fill` 10sp white + 4dp gap + "Play chapter" Inter SemiBold 11sp white

**Verse body**:
- Top padding: 4dp
- Font: user's reader-font preference (default Inter Regular 16sp)
- Line-height: 22sp
- Line-spacing extra: 6dp
- Color: `onSurface`

**Explanation** (optional — only if `dailyVerse.explanation != null`):
- Top padding: 6dp
- Label "Explanation: " : Inter SemiBold 14sp `IconFill`
- Body: Inter Regular 14sp `onSurface.copy(alpha=0.85f)`
- Line-spacing extra: 5dp

**Action row** (Play + Share):
- Top padding: 16dp
- Layout: horizontal, 12dp gap

**Play button** (left, fills remaining width):
- Height: 40dp
- Corner: 10dp
- Background: `IconFill`
- Content: label Inter Medium 14sp white + 6dp gap + state icon 12sp white
- State logic:
  - `idle` → label "Play", icon `play.fill`
  - `active(paused=true)` or `frozen` → label "Resume", icon `play.fill`
  - `active(paused=false)` → label "Pause", icon `pause.fill`

**Share button** (right):
- Width 44dp × Height 40dp
- Corner: 10dp
- Background: transparent with 1dp `IconFill` stroke
- Icon: `arrowshape.turn.up.right.fill` (Material `share` filled) 14sp `IconFill`

---

### Continue Reading card

Only renders when `continueReadingEntry != null` (most-recent non-completed `VerseSeenRecord`).

| Property | Value |
|---|---|
| Outer horizontal margin | 20dp |
| Padding | 14dp all sides |
| Corner | 18dp |
| Background | `cardBG` |
| Border | 1dp `IconFill.copy(alpha=0.18f)` |
| Layout | row, 14dp gap |

**Leading tile**: 52×52dp, 12dp corner, `IconFill.copy(alpha=0.12f)` background, centered `book.fill` 22sp `IconFill`.

**Text block** (flex 1):
- Section label: "CONTINUE READING" Inter Medium 11sp tracking 0.6sp uppercase, `SubHeading`
- Title: "{bookName} {chapter}" Inter SemiBold 17sp `onSurface`, 4dp top from label
- Sub: "Opened {time-ago}" Inter Regular 13sp `SubHeading`, 4dp top from title

**Trailing chevron**: 13sp `SubHeading.copy(alpha=0.6f)`.

**Tap behavior**: switch tab → Bible, push `BibleRoute.Verses(book, bookName, chapter, totalChapters)`.

---

### Continue Listening card

Only renders when **all** of:
- `iap.isPremium == true`
- `audioService.memory` has at least one `Bible(...)` context
- That entry's `lastTime / duration < 0.95`

Same chrome as Continue Reading. Differences:

- Leading tile icon: `headphones` 22sp
- Section label: "CONTINUE LISTENING"
- Below title: progress bar + time-remaining
  - Progress bar: 4dp tall capsule, full width minus the time text
    - Track: `IconFill.copy(alpha=0.18f)`
    - Fill: `IconFill`
  - Time text: "{N} min left" or "{N}s left" Inter Medium 11sp `SubHeading`, 8dp left of bar
- Trailing: 36dp circle `IconFill` background, `play.fill` 14sp white

**Tap behavior**: switch tab → Bible, push `BibleRoute.AudioPlayer(...)`.

---

### Saved Verse Moment card

Only renders when there is at least one `SavedVerseRecord`.

| Property | Value |
|---|---|
| Outer horizontal margin | 20dp |
| Padding | 14dp all sides |
| Corner | 18dp |
| Background | `cardBG` |
| Border | 1dp `IconFill.copy(alpha=0.20f)` |

**Header row**:
- `bookmark.fill` icon 16sp `IconFill`
- 8dp gap
- "FROM YOUR SAVED VERSES" Inter Medium 11sp tracking 0.6sp uppercase `IconFill`

**Body**: verse-text excerpt Inter Regular 14sp `onSurface`, max 3 lines + ellipsis, 8dp top from header.

Selection logic: pseudo-random pick using `(dayOfYear + savedVersesCount).hashCode()` as seed — same verse all day, rotates daily.

**Tap behavior**: switch tab → Profile, push `ProfileRoute.SavedVerses`.

---

### Refer card (always at the bottom)

| Property | Value |
|---|---|
| Outer horizontal margin | 16dp |
| Outer bottom margin | 20dp |
| Padding | 12dp all sides |
| Corner | 24dp |
| Background | `cardBG` |
| Border | 1dp `IconFill.copy(alpha=0.25f)` (light) / transparent (dark) |
| Shadow | black 8% alpha blur 12 y 4 |

**Image**: `assets/brand/refer-friends.png`, full-width minus 12dp padding, 126dp tall, 12dp inner corner, `scaledToFill`.

Gap below image: 10dp.

**Title**: "Refer InFaith" Inter SemiBold 18sp `onSurface`, centered.

**Subtitle**: "Your generosity helps our community grow" Inter Regular 14sp `SubHeading`, centered, 4dp top from title.

Gap to button: 6dp.

**Refer button**:
- Width 216dp × Height 36dp
- Corner: 8dp
- Background: `IconFill`
- Content: share icon 18dp + 8dp gap + "Refer now" Inter SemiBold 14sp white

Below button: 6dp bottom padding inside card.

**Tap behavior**: open share intent with text `Check out InFaith App — a daily Bible devotional app for your spiritual journey! Download now.`

---

## Behavior

- **Pull-to-refresh**: refetches the daily verse + unread count.
- **Daily verse share**: pre-resolves a universal-link URL via `POST /api/v1/daily-verses/{id}/share-link` (1.5s timeout, falls through to image+text only on failure), then assembles share intent with image first, URL second, text last.
- **Engagement tracking**: `trackViewStart("daily_verse", id)` on screen mount + when verse id changes; `trackViewEnd(...)` on screen disappear.
- **Skeleton state**: while loading, render shimmer placeholders for all card slots; the Refer card stays visible (it's static).
- **Unavailable state**: API failed AND no cached verse → "Today's verse is on its way / Check back soon" card replaces the daily-verse hero.
- **Guest users**: hide Continue Reading, Continue Listening, and Saved Verse Moment (text reading actually works for guests — the cards just have no rows in Room/memory yet).

---

## Navigation from this screen

| Trigger | Action |
|---|---|
| Tap calendar icon (header) | Push Calendar screen onto Home stack |
| Tap bell icon (header) | Push Notifications screen onto Home stack |
| Tap "Play chapter" pill on daily verse | Switch tab → Bible, push `BibleRoute.Verses(...)` |
| Tap Play / Pause / Resume on daily verse | Toggle daily-verse audio session in `audioService` |
| Tap Share on daily verse | Pre-fetch universal link (1.5s), open share intent |
| Tap Continue Reading card | Switch tab → Bible, push `BibleRoute.Verses(...)` |
| Tap Continue Listening card | Switch tab → Bible, push `BibleRoute.AudioPlayer(...)` |
| Tap Saved Verse Moment card | Switch tab → Profile, push `ProfileRoute.SavedVerses` |
| Tap Refer button | Open share intent with refer text |

---

## API calls

| Trigger | Endpoint |
|---|---|
| Screen mount + pull-to-refresh | `GET /api/v1/daily-verses/today` |
| Screen mount + pull-to-refresh | `GET /api/v1/notifications/unread-count` |
| Daily-verse Share tap | `POST /api/v1/daily-verses/{id}/share-link` (1.5s timeout) |
| View start / end | `POST /api/v1/me/engagement/view` |

See `API.md` for request/response shapes.

---

## State (read by this screen)

| Source | Type | What it provides |
|---|---|---|
| `HomeViewModel.dailyVerse` | `DailyVerseResponse?` | hero card content |
| `HomeViewModel.isLoading` | `Boolean` | skeleton vs content |
| `HomeViewModel.unreadCount` | `Int` | bell badge |
| Room: `verseSeenDao().recentVerses(limit=50)` | `Flow<List<VerseSeenRecord>>` | drives Continue Reading |
| Room: `chapterCompletedDao().completedChaptersFlow()` | `Flow<List<ChapterCompletedRecord>>` | filters out finished chapters |
| `audioService.memory` | `StateFlow<Map<AudioContext, PlaybackMemory>>` | drives Continue Listening |
| `iap.isPremium` | `StateFlow<Boolean>` | gates Continue Listening |
| Room: `savedVerseDao().recentSaved()` | `Flow<List<SavedVerseRecord>>` | drives Saved Verse Moment |
