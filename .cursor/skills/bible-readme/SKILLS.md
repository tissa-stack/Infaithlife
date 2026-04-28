# Bible tab

Read scripture, listen to it, search across versions.

## Screens in this tab

| # | Screen | When pushed | Where to read |
|---|---|---|---|
| 1 | **Books root** | Tab is selected | [`books-screen.md`](books-screen.md) (per-screen UI spec) |
| 2 | **Chapters list** | Tap a book | `_full-flow.md` § "Chapter list" |
| 3 | **Verses (the reader)** | Tap a chapter | `_full-flow.md` § "Verse view (the reader)" |
| 4 | **Audio player** | Tap "Listen" or long-press verse → "Open in audio player" | `_full-flow.md` § "Audio player" |
| 5 | **Versions picker** | Tap version chip in Books toolbar | `_full-flow.md` § "Versions picker" |
| 6 | **Search** | Tap search icon in Books toolbar | `_full-flow.md` § "Search" |
| 7 | **Reader settings** | Tap gear icon in Verses toolbar | `_full-flow.md` § "Reader settings sheet" |

Only `books-screen.md` is split into a dedicated per-screen file. The rest live as sections inside `_full-flow.md` — same content, just not yet pulled out. The format is described in the top-level `README.md`; an Android engineer (or AI agent) can use `books-screen.md` as the template if they prefer one file per screen.

## Tab icon
- Outlined: `assets/tab-icons/bible.svg`
- Filled: `assets/tab-icons/bible-filled.svg`
- Tab label: **Bible**

## Navigation graph

```
BooksRoot
 ├─ Versions picker (push)
 ├─ Search          (push)
 └─ Chapters        (push, with bookNumber + bookName args)
     └─ Verses      (push, with bookNumber + bookName + chapter + totalChapters)
         ├─ Reader settings (sheet)
         └─ Audio player    (push)

External pushes onto this stack:
- Home → daily-verse "Play chapter" → push Verses
- Home → Continue Reading → push Verses
- Home → Continue Listening → push AudioPlayer
- Universal link "infaith://bible/<bookName>/<chapter>" → push Verses
```
