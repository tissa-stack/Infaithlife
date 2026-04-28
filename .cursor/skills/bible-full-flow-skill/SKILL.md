# Bible tab

Books → chapters → verses, with audio that highlights the current verse as it plays. Version picker. Search.

## Checklist

- [ ] Bible root: book grid (OT/NT toggle, search shortcut, version chip)
- [ ] Books: `BibleRoute.Chapters` push when book tapped
- [ ] Chapters: list with progress per chapter (read indicator, completed checkmark)
- [ ] Chapters: `BibleRoute.Verses` push when chapter tapped
- [ ] Verses: scroll view with chapter nav header (prev/next arrows, chapter title)
- [ ] Verses: long-press a verse → bottom sheet (Save, Share, Copy reference, Open in audio player)
- [ ] Verses: dwell tracking — verse seen after 3s in viewport
- [ ] Verses: scroll-bottom auto-mark chapter complete (also via audio finish, also via every-verse-seen auto-promote)
- [ ] Audio player: lock-screen controls, AirPlay/Cast, sleep timer, speed selector, verse-by-verse highlight
- [ ] Audio player: premium gate caps non-premium at verse 1
- [ ] Search: full-text across user's selected version
- [ ] Versions picker: swap selected version, persist to DataStore
- [ ] Reader settings sheet: font family, font size

---

## Routes

```kotlin
sealed interface BibleRoute {
    @Serializable data object Root : BibleRoute
    @Serializable data class Chapters(val bookNumber: Int, val bookName: String) : BibleRoute
    @Serializable data class Verses(
        val bookNumber: Int, val bookName: String,
        val chapter: Int, val totalChapters: Int
    ) : BibleRoute
    @Serializable data class AudioPlayer(
        val bookNumber: Int, val bookName: String,
        val chapter: Int, val totalChapters: Int
    ) : BibleRoute
    @Serializable data object Versions : BibleRoute
    @Serializable data object Search : BibleRoute
}
```

---

## Bible Root (book list)

- Top bar: title "Bible" (Inter semibold 18), subtitle "Read • Listen • Reflect" (Inter medium 11, `SubHeading`)
- Trailing toolbar actions: search icon, version chip (e.g. "ASV12") tapping pushes `Versions`
- OT/NT segmented control below toolbar
- Grid of book cards (2 columns, 16dp gap):
  - Each card: 12dp corner, `cardBG`, 1dp `Outline` stroke
  - Book number badge (top-left), book name (Inter semibold 14), chapter count (Inter regular 11, `SubHeading`)

API: `GET /api/v1/bible/books?version={version}` (cached aggressively, key `bible_books_{version}`)

Tap → push `Chapters(bookNumber, bookName)`.

---

## Chapter list

- App bar: title `bookName`, subtitle `"{n} chapters"` (e.g. "Genesis • 50 chapters")
- List of chapter rows:
  - Chapter number circle (left, 36dp)
  - Title "Chapter N"
  - Linear progress bar showing seen-verses / total-verses
  - Trailing: "Listen" pill (Bible audio entry) OR completed checkmark
  - Tap → push `Verses(...)`

State sources:
- `Flow<ChapterCompletedRecord>` filtered by book — drives the checkmark
- `Flow<List<VerseSeenRecord>>` filtered by book — drives the per-chapter progress

API: `GET /api/v1/bible/books/{book}/chapters?version={version}` (caches the audio_url + verse_count; no need to re-fetch within a session).

---

## Verse view (the reader)

The most-engaged screen. Visual + behavioral notes:

### Layout
- Top app bar with chapter nav row: `<` prev | "Chapter {N}" centered | `>` next
- Below the app bar: the verse list, scrolls vertically
- Each verse row: number prefix (small `IconFill` superscript), then verse text in user's reader font/size
- Active verse during audio playback: background `VerseHighlight`, soft scale-in animation
- Toolbar trailing actions: ear icon (open audio player), reader settings (font), more (search within chapter)

### Verse-seen tracking
This is a non-trivial pattern; mirror exactly:

1. Each verse row is wrapped in a `Modifier.onGloballyPositioned` capturing its bounds in the scroll viewport's coordinate space.
2. A coroutine watches the set of verses currently intersecting the viewport (computed by intersecting each verse's frame with the visible scroll area).
3. When a verse enters the viewport, a per-verse dwell coroutine is launched. Cancelled if the verse exits before 3 seconds.
4. After 3 seconds of continuous dwell, `bibleReadingRepo.markVerseSeen(book, chapter, verse, totalVerses)` runs. Idempotent (UPSERT by composite key); existing rows have their `seenAt` touched (not their first-seen-time on the server).
5. Auto-promote: when every verse 1..N has been seen for `(book, chapter)`, mark `ChapterCompletedRecord` (idempotent) and fire a celebrate haptic on first-completion.

This is the **only** way Continue Reading on Home gets populated. Drive-by chapter opens (no dwell) intentionally don't update the resume target.

### Long-press verse
Bottom sheet with:
- Save / Unsave (toggles the saved-verse Room row + push to backend)
- Open in audio player (push `AudioPlayer(...)`, scroll to verse start_ms)
- Copy reference (e.g. "Genesis 1:1 (ASV12)")
- Share verse (image + URL + text, same shape as daily verse share)
- Add to collection... (sub-sheet with the user's collections + "New collection" option)

### API
- `GET /api/v1/bible/books/{book}/chapters/{chapter}?version={version}` (cached per-chapter; offline-able)
- `POST /api/v1/bible/verses/{verseId}/save` / `DELETE` for save/unsave
- Verse shares mint the universal-link via `POST /api/v1/daily-verses/...` — actually, verse share has its own endpoint. iOS uses `VerseShareService.createShareLink(book, chapter, verse, version)` which calls `POST /api/v1/bible/share-link` (cap 1.5s, fallback to image+text only). Confirm with backend before relying on this — if missing, drop the URL and ship image+text only.

---

## Audio player

The full-screen Bible audio player (separate from the always-on mini-bar + expanded player). This is the verse-by-verse highlight view, used when user taps "Listen" or long-press → "Open in audio player."

### Visual
- Top app bar: `<` back, title "Genesis 1", trailing AirPlay/Cast button
- Hero "now playing" card with chapter number large, book name below
- Audio scrubber + time / time-remaining
- Transport: skip-back-15, play/pause (large), skip-forward-15
- Sleep timer chip, speed chip (1×, 1.25×, 1.5×, 2×)
- Verse list below — a verse highlights only while the playhead lies inside its `[start_ms, end_ms)` window. During the chapter intro (`0 → verseTimings[0].start_ms`) and during number-announcement gaps in the with-numbers narration variant (`verseTimings[i].end_ms → verseTimings[i+1].start_ms`), no verse is highlighted — show only the chapter heading. See `shared/audio.md` § "Verse-by-verse highlight" for the predicate.

### Premium gate
For non-premium users:
- `PlaybackRules { previewEndSeconds = ms_at_end_of_verse_1 / 1000.0 }`
- When playback reaches that boundary, `AudioPlayerService` pauses, posts `audioPreviewEnded` event, parent scaffold sets `showPaywall = true`, paywall sheet presents
- Daily verse audio is **always free** — no preview cap

### Verse-seen via audio
As the playhead crosses each verse's `[start_ms, end_ms]` window, `bibleReadingRepo.markVerseSeen(...)` fires (same auto-promote logic as text reading). Audio finishing the chapter marks `ChapterCompletedRecord` directly.

### API
- `GET /api/v1/bible/books/{book}/chapters/{chapter}/audio?version={version}` — returns audio URL + `verse_timings` array

### Lock-screen controls (Android: MediaSession)
Use `MediaSessionService` from `androidx.media3.session`. Set:
- Title: "{bookName} {chapter}"
- Artist: "InFaith"
- Album: version_name
- Artwork: rendered "card image" matching iOS — chapter title on cream background, branded
- Actions: `PlayPauseAction`, `SkipPreviousAction`, `SkipNextAction`

Skip-prev/next moves between chapters. Play/pause is shared with the in-app transport.

---

## Search

- Standard search bar at top of `Search` screen
- Debounced query (300ms) calls `GET /api/v1/bible/search?q=...&version=...&page=1`
- Results: list of verses, each tappable → push `Verses(...)` and scroll to that verse via `verseId` param
- Empty state: "Search the Bible" + recent searches (stored in DataStore, cap 10)

---

## Versions picker

Pushed sheet (or full screen). List all versions from `GET /api/v1/bible/versions`. Tap → save selection to DataStore (`selectedBibleVersion` key), pop back. The whole Bible tab re-renders with the new version since reading screens read this StateFlow.

---

## Reader settings sheet

Triggered by toolbar gear icon on the verse view.
- Font family picker: System (Inter), Serif (Playfair), Monospace
- Font size slider (12 → 24 sp)
- Persists to DataStore (`reader_font_family`, `reader_font_size`)
- Live preview as user changes

---

## Edge cases

- **Cold cache, network offline**: chapter list + verse list both gracefully degrade if backend offers a "last-known" cached snapshot (iOS uses `OfflineContentCache.load(cacheKey)` for both books and chapters). For Android, mirror this pattern with DataStore storing JSON blobs keyed by `bible_books_{version}` / `bible_chapter_{version}_{book}_{chapter}`.
- **Chapter changes mid-read**: e.g. user taps next-chapter arrow. `BibleRoute.Verses` argument changes → ViewModel keys re-fetch on the new args. Audio player should switch context cleanly (release current Player item, load new one).
- **Mid-chapter logout**: AuthRepo flips `isLoggedIn = false`. AudioPlayerService.resetForLogout() pauses + clears memory. The chapter view stays mounted but stops persisting to backend.

---

## Screenshots needed

- `bible-root-books.png`
- `bible-chapters.png`
- `bible-verses.png`
- `bible-verse-long-press-sheet.png`
- `bible-audio-player.png`
- `bible-audio-paywall-trip.png` (paywall sheet over audio player after preview cap)
- `bible-versions-picker.png`
- `bible-search.png`
- `bible-reader-settings.png`
