# API Reference

Every backend endpoint the iOS app calls, with request/response shapes derived from the iOS code (`InfaithApp/Models/APIModels.swift`, `Services/SyncContracts.swift`) and observed live console output. Treat this as the source of truth — if backend disagrees, escalate.

**Base URL**: `https://stage.infaithlife.com` (production: `https://api.infaithlife.com` — not yet integrated)

**Auth**: `Authorization: Bearer <access_token>` header on every authenticated endpoint. Refresh handled by interceptor on 401.

**Pending backend**: Endpoints marked ⚠️ currently return `404 Not Found` on stage; backend hasn't shipped them yet. Local UX must handle 404 gracefully (catch + log, no UI error).

---

## Auth

### `POST /api/v1/auth/oauth`
OAuth login (Google or Apple).

**Request**:
```json
{ "provider": "google", "id_token": "eyJhbGc..." }
```
or
```json
{ "provider": "apple", "id_token": "eyJhbGc..." }
```

**Response 200**:
```json
{
  "access_token": "eyJ...",
  "refresh_token": "eyJ...",
  "token_type": "bearer",
  "is_new_user": false,
  "expires_in": 900
}
```

`is_new_user: true` → push the user into the interest-selection step; `false` → straight into the app.

### `POST /api/v1/auth/refresh`
```
{ "refresh_token": "eyJ..." }
→ { access_token, refresh_token, expires_in }
```

### `POST /api/v1/auth/guest`
Get a guest token. Read-only access to most resources.

### `POST /api/v1/auth/logout`
Sign out server-side. Best-effort with 5s timeout.
```
{ "refresh_token": "..." }
```

---

## User profile

### `GET /api/v1/users/me`
**Response**:
```json
{
  "id": "019d35c3-52e3-7d83-950e-d1e951e059d9",
  "phone": "7983824408",
  "country_code": null,
  "full_name": "Manoj Kumar",
  "email": "manoj@example.com",
  "first_name": "Manoj",
  "last_name": "Kumar",
  "age_group": "25_34",
  "country": "India",
  "zipcode": "505001",
  "avatar_url": "https://infaithstage.b-cdn.net/avatars/.../avatar.jpg",
  "role": "user",
  "is_verified": true,
  "last_login_at": "2026-04-28T09:39:39.581Z",
  "created_at": "2026-03-28T18:44:46.423Z",
  "updated_at": "2026-04-28T09:39:39.583Z"
}
```

### `PATCH /api/v1/users/me`
Update profile fields. Send only changed fields.
```json
{ "full_name": "Manoj K.", "country": "India", "zipcode": "505001", "age_group": "25_34" }
```

### `POST /api/v1/users/me/avatar` (multipart)
Upload avatar. Returns updated user object with new `avatar_url`. iOS uses URLSession upload task with progress; on Android use OkHttp + a custom RequestBody that reports progress.

### `GET /api/v1/users/me/interests`
**Response**:
```json
[
  { "interest_slug": "love_and_relationships", "created_at": "2026-03-28T18:44:53.547Z" },
  { "interest_slug": "faith_and_trust", "created_at": "..." }
]
```

Available slugs (from iOS code): `love_and_relationships`, `faith_and_trust`, `hope_and_encouragement`, `wisdom_and_guidance`, `peace_and_anxiety`, `purpose_and_calling`, `forgiveness_and_grace`, `family_and_parenting`.

### `PUT /api/v1/users/me/interests`
```json
{ "interest_slugs": ["faith_and_trust", "hope_and_encouragement"] }
```

### `GET /api/v1/users/me/activity`
Engagement stats — drives the Profile "Bible Journey" card.
```json
{
  "days_active": 16,
  "current_streak": 8,
  "total_verses_read": 526,
  "total_chapters_read": 45,
  "total_time_spent_sec": 153153,
  "total_content_views": 1189
}
```

### `GET /api/v1/users/me/preferences/bible-audio`
Returns the user's stored Bible-audio variant preference. Default `false` for fresh accounts.
```json
{ "pronounce_verse_numbers": false }
```

### `PATCH /api/v1/users/me/preferences/bible-audio`
Updates the preference. Idempotent. Echoes the new value.
```json
// Request body
{ "pronounce_verse_numbers": true }
// Response 200
{ "pronounce_verse_numbers": true }
```

**Rate limit**: 10/min. The client must debounce (~300ms recommended) before PATCHing on rapid toggle flips.

When this preference is `true`, the chapter-audio endpoint (`GET /api/v1/bible/books/{book}/chapters/{chapter}/audio`) silently returns the with-numbers variant — same response shape, different URL + `audio_duration_ms` + `verse_timings`. The client never sees a `_with_numbers` field; the server picks. **Do NOT add `_with_numbers` to any client model.**

### `POST /api/v1/users/me/devices`
Register FCM device token for push notifications. Idempotent.
```json
{ "device_type": "ios", "fcm_token": "..." }
→ { "success": true, "message": "Device registered" }
```

For Android: `device_type: "android"`.

### `DELETE /api/v1/users/me/devices/{fcm_token}`
Unregister on logout.

---

## Daily verse

### `GET /api/v1/daily-verses/today`
The daily verse hero on Home.
```json
{
  "id": "019d72ea-4c06-7643-8e93-00b7aec5ffa6",
  "title": "Daily Promise",
  "verse_reference": "John 15:15",
  "verse_text": "Henceforth I call you not servants...",
  "explanation": "God elevates trust to friendship by sharing His purposes with us...",
  "version_name": "KJV",
  "language_code": "en",
  "scheduled_date": "2027-08-15",
  "image_url": null,
  "audio_url": "https://infaithstage.b-cdn.net/audio/daily-verses/{id}.mp3",
  "audio_status": "ready",
  "category": "Faith & Trust",
  "tags": null
}
```

### `POST /api/v1/daily-verses/{id}/share-link`
Mint a universal-link URL for sharing. Returns the link to embed in the iOS UIActivityViewController / Android Intent.ACTION_SEND.
```json
{ "url": "https://infaithlife.com/v/John/15/15" }
```

---

## Bible

### `GET /api/v1/bible/versions`
```json
[
  { "id": "019d4488-...", "code": "ASV12", "name": "American Standard Version", "language_code": "en", "sort_order": 0 },
  { "id": "...", "code": "NIV", "name": "New International Version", "language_code": "en", "sort_order": 0 },
  { "id": "...", "code": "KJV", "name": "King James Version", "language_code": "en", "sort_order": 1 }
]
```

### `GET /api/v1/bible/books?version=ASV12&page=1&per_page=100`
Books for a version.
```json
{
  "success": true,
  "data": [
    { "id": "...", "book_number": 1, "name": "Genesis", "abbreviation": "Gen", "testament": "OT", "chapter_count": 50 },
    ...
  ]
}
```

Cache key: `bible_books_{version}` in DataStore. Books rarely change; aggressive cache is fine.

### `GET /api/v1/bible/books/{bookNumber}/chapters?version=ASV12`
List of chapters for a book with audio metadata.
```json
[
  {
    "id": "019d4488-...",
    "chapter_number": 1,
    "verse_count": 31,
    "audio_url": "https://infaithstage.b-cdn.net/audio/bible/chapters/{id}.mp3",
    "audio_status": "ready"
  },
  ...
]
```

### `GET /api/v1/bible/books/{bookNumber}/chapters/{chapterNumber}?version=ASV12`
Verses for a chapter.
```json
{
  "id": "019d4488-...",
  "chapter_number": 1,
  "verse_count": 31,
  "book_name": "Genesis",
  "book_number": 1,
  "version_code": "ASV12",
  "verses": [
    {
      "id": "019d4488-ef8b-7e10-a775-f20d8e03dfc9",
      "verse_number": 1,
      "text": "In the beginning God created the heavens and the earth.",
      "audio_url": "https://infaithstage.b-cdn.net/audio/bible/verses/{id}_female.mp3",
      "audio_status": "ready"
    },
    ...
  ]
}
```

Cache key: `bible_chapter_{version}_{book}_{chapter}`. Cache aggressively for offline reading.

### `GET /api/v1/bible/books/{book}/chapters/{chapter}/audio?version=ASV12`
Audio with verse-by-verse timings (used by the audio player for highlight sync).
```json
{
  "chapter_id": "...",
  "book_name": "Genesis",
  "book_number": 1,
  "chapter_number": 1,
  "audio_url": "https://...mp3",
  "audio_status": "ready",
  "audio_duration_ms": 84047,
  "verse_timings": [
    { "verse_number": 1, "start_ms": 0, "end_ms": 1137 },
    { "verse_number": 2, "start_ms": 1137, "end_ms": 3906 },
    ...
  ]
}
```

### `GET /api/v1/bible/search?q=love&version=ASV12&page=1&per_page=20`
Full-text verse search.

---

## Saved verses

### `GET /api/v1/bible/verses/saved?page=1&per_page=100`
Paginated list of saved verses.
```json
{
  "success": true,
  "data": [
    {
      "id": "019dca79-...",
      "verse_id": "019d4488-...",
      "note": null,
      "created_at": "2026-04-26T15:47:56.866Z",
      "verse": {
        "id": "...", "verse_number": 24, "text": "And God said, Let the earth bring forth...",
        "audio_url": "...", "audio_status": "ready",
        "book_name": "Genesis", "book_number": 1, "chapter_number": 1,
        "verse_reference": "Genesis 1:24", "version_code": "ASV12", "version_name": "American Standard Version",
        "language_code": "en", "language_name": "English"
      }
    }
  ],
  "meta": { "total": 15, "page": 1, "per_page": 100, "total_pages": 1 }
}
```

### `POST /api/v1/bible/verses/{verseId}/save`
Save a verse. Server-side UPSERT (idempotent).

### `DELETE /api/v1/bible/verses/{verseId}/save`
Unsave.

---

## Verse collections (folders the user creates)

### `GET /api/v1/bible/collections`
```json
[
  { "id": "...", "name": "Promises", "verse_count": 12, "cover_verse_id": "...", "updated_at": "..." }
]
```

### `POST /api/v1/bible/collections`
```json
{ "name": "New collection" }
```

### `PATCH /api/v1/bible/collections/{id}`
Rename.

### `DELETE /api/v1/bible/collections/{id}`

### `POST /api/v1/bible/collections/{id}/verses/{verseId}`
Add verse to collection.

### `DELETE /api/v1/bible/collections/{id}/verses/{verseId}`
Remove verse from collection.

---

## Bible reading state (cross-device sync) — ⚠️ pending backend

### `POST /api/v1/me/bible/reading/sync`
Push delta of verses-seen and chapters-completed.
```json
{
  "verses_seen": [
    { "book": 1, "chapter": 1, "verse": 1, "seen_at": "2026-04-28T09:39:53.148Z", "source": null, "updated_at": null }
  ],
  "chapters_completed": [
    { "book": 1, "chapter": 1, "completed_at": "...", "updated_at": null }
  ]
}
→ { "success": true, "applied_count": 1 }
```

### `GET /api/v1/me/bible/reading?since={ISO8601}`
Pull rows updated since the cursor. Server returns `server_time` to use as next cursor.
```json
{
  "verses_seen": [...],
  "chapters_completed": [...],
  "server_time": "2026-04-28T09:40:00.000123Z"
}
```

Cursor MUST support fractional seconds (FastAPI default). Use ISO8601 with `.SSSXXX` format.

---

## Audio resume sync — ⚠️ pending backend

### `POST /api/v1/me/audio/resume`
Push current playback positions across all contexts.
```json
{
  "items": [
    {
      "kind": "bible",
      "book": 1, "chapter": 1, "version": "ASV12",
      "daily_verse_id": null, "saved_verse_id": null,
      "last_time_sec": 4.5, "duration_sec": 84.0,
      "updated_at": "2026-04-28T09:39:54.382Z"
    },
    {
      "kind": "daily_verse",
      "book": null, "chapter": null, "version": null,
      "daily_verse_id": "019d72ea-...", "saved_verse_id": null,
      "last_time_sec": 30.5, "duration_sec": 60.0,
      "updated_at": "..."
    }
  ]
}
→ { "success": true }
```

### `GET /api/v1/me/audio/resume`
Pull all positions for hydration.
```json
{
  "items": [...]   // same shape as push
}
```

---

## In-app purchase — ⚠️ pending backend

### `POST /api/v1/iap/transaction`
Push the JWS-signed StoreKit transaction (or Play Billing equivalent) for server-side verification + cross-device entitlement mirroring.
```json
{
  "platform": "ios",   // or "android"
  "jws": "eyJhcHBUcmFuc2FjdGlvbklkIjoi..."   // for Android: the purchase JSON + signature
}
→ {
  "is_premium": true,
  "product_id": "com.infaithlife.audiobible.yearly",
  "expiration_date": "2027-04-28T...",
  "original_purchase_date": "2026-04-28T..."
}
```

**Critical**: this endpoint's response is supplementary. Local Play Billing entitlement check is the source of truth for client gating. **Do NOT block UI on this endpoint's response.**

### `GET /api/v1/me/iap`
Pull current server-mirrored entitlement (used on app launch + foreground).
```json
{
  "is_premium": true,
  "product_id": "...",
  "expiration_date": "..."
}
```

---

## Notifications

### `GET /api/v1/notifications/unread-count`
Drives the bell badge on Home header.
```json
{ "unread_count": 3 }
```

### `GET /api/v1/notifications?page=1&per_page=20`
Notifications list (the inbox screen pushed from the bell).
```json
{
  "success": true,
  "data": [
    {
      "id": "...",
      "title": "Your daily verse is here",
      "body": "John 15:15 — ...",
      "type": "daily_verse",
      "deep_link": "infaith://daily-verse",
      "created_at": "2026-04-28T07:00:00Z",
      "read_at": null
    }
  ]
}
```

### `POST /api/v1/notifications/{id}/read`
Mark a notification read. Send on tap.

### `POST /api/v1/notifications/mark-all-read`
"Mark all read" button in the Notifications screen.

---

## Calendar

### `GET /api/v1/calendar/month?month=4&year=2026`
Christian holidays + church events for a month. Drives the Calendar screen pushed from Home.
```json
[
  { "id": "...", "title": "Easter Sunday", "type": "holiday", "date": "2026-04-05", "description": "..." },
  { "id": "...", "title": "Good Friday", "type": "holiday", "date": "2026-04-03", "description": "..." }
]
```

---

## Engagement tracking

### `POST /api/v1/me/engagement/view`
Track view start/end (used for analytics + the activity stats above).
```json
{
  "content_type": "daily_verse",   // or "bible_chapter", "saved_verse", etc.
  "content_id": "019d72ea-...",
  "event": "start",                // or "end"
  "duration_sec": 4,               // on "end" only
  "client_at": "2026-04-28T..."
}
```

Batched client-side (engagement events are flushed every 30s and on background).

### `POST /api/v1/me/engagement/share`
Track shares.
```json
{ "content_type": "daily_verse", "content_id": "...", "channel": "whatsapp" }
```

Channels: `whatsapp`, `instagram`, `facebook`, `x`, `link`, `other`.

---

## Common error responses

```json
{ "detail": "Unauthorized - please login again" }       // 401
{ "detail": "Forbidden" }                                // 403 (often guest-token + premium endpoint)
{ "detail": "Not Found" }                                // 404
{ "detail": "Validation error", "errors": [...] }        // 422 FastAPI default
{ "detail": "Internal server error" }                    // 500
```

The iOS `APIClient` decodes errors into `APIError` cases; mirror with a sealed Kotlin class:
```kotlin
sealed class APIError : Exception() {
    data class HttpError(val status: Int, val message: String): APIError()
    data class Network(val cause: Throwable): APIError()
    data object Unauthorized : APIError()
    data object Cancelled : APIError()
}
```
