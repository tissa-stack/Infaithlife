# Auth flow

After onboarding completes, users land on the **Auth Choice** screen. Two paths: sign in with Google, or continue as guest.

## Checklist

- [ ] Auth Choice screen — branding hero + Google sign-in button + "Continue as guest" link
- [ ] Google Sign-In via Credential Manager (One-Tap)
- [ ] New-user flow: Enter Full Name → Select Interests
- [ ] Returning-user flow: skip directly to MainScaffold
- [ ] Guest sign-in: backend returns guest token, sets `isGuest = true`, routes to MainScaffold
- [ ] Token storage in EncryptedSharedPreferences
- [ ] Refresh token rotation via interceptor
- [ ] Logout multi-phase (Phase 1 sync + Phase 2 network with timeouts)
- [ ] First-launch wipe of encrypted prefs (replicate iOS keychain wipe)

---

## Screens

### Auth Choice
- **Hero image**: `assets/onboarding/v2_welcome.png` (smaller than onboarding heroes — 160×160dp, centered)
- **Buttons** (vertical stack, 16dp gap):
  1. `Continue with Google` — outline button, 56dp tall, Google logo (24dp) + label, Inter semibold 16
- **Bottom link**: `Continue as guest` — text-only, Inter medium 13, `IconFill` color, centered

### Enter Full Name (new user only)
- Single text field, no validation beyond non-empty
- `Continue` advances to interests

### Select Interests (new user only)
- Grid of 8 interest tiles, each with icon + slug
- Multi-select (no min, no max — but typically 3-5)
- `Continue` calls `PUT /api/v1/users/me/interests` then completes onboarding

---

## State

| State | Owner |
|---|---|
| `accessToken`, `refreshToken`, `expiresAt` | EncryptedSharedPreferences (synchronous read) |
| `isLoggedIn`, `isGuest` | AuthRepository StateFlow |
| `userProfile` | AuthRepository StateFlow (loaded after token validation) |

### Token storage

```kotlin
@Singleton
class TokenStore @Inject constructor(@ApplicationContext ctx: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        ctx, "infaith_auth",
        MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun getAccessToken(): String? = prefs.getString("access_token", null)
    fun getRefreshToken(): String? = prefs.getString("refresh_token", null)
    fun getExpiresAt(): Instant? = prefs.getLong("expires_at_ms", 0L)
        .takeIf { it > 0 }?.let(Instant::ofEpochMilli)

    fun store(access: String, refresh: String, expiresInSec: Long) {
        prefs.edit()
            .putString("access_token", access)
            .putString("refresh_token", refresh)
            .putLong("expires_at_ms", System.currentTimeMillis() + expiresInSec * 1000)
            .apply()
    }

    fun clear() = prefs.edit().clear().apply()
    fun hasTokens(): Boolean = getAccessToken() != null
}
```

---

## Login flows

### Google (Credential Manager + One-Tap)

```kotlin
suspend fun loginWithGoogle(activity: Activity): IsNewUser {
    val credential = CredentialManager.create(activity).getCredential(
        request = GetCredentialRequest.Builder()
            .addCredentialOption(GetGoogleIdOption(/* ...serverClientId... */))
            .build(),
        context = activity,
    ).credential as GoogleIdTokenCredential

    val resp = api.oauthLogin(provider = "google", idToken = credential.idToken)
    tokenStore.store(resp.accessToken, resp.refreshToken, resp.expiresIn)
    isLoggedIn.value = true
    isGuest.value = false
    return IsNewUser(resp.isNewUser)
}
```

### Guest

```kotlin
suspend fun loginAsGuest() {
    val resp = api.guestLogin()
    tokenStore.store(resp.accessToken, resp.refreshToken, resp.expiresIn)
    isLoggedIn.value = true   // guest tokens count as logged-in
    isGuest.value = true
    auth.completeOnboarding()
}
```

After guest sign-in, `RootView` routes to `MainScaffold`. Most read endpoints work; mutations + premium endpoints return 403.

---

## Refresh token interceptor

```kotlin
class AuthInterceptor @Inject constructor(
    private val tokenStore: TokenStore,
    private val authApi: Lazy<AuthApi>,    // Lazy to break cycle
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val tokenized = original.newBuilder()
            .addHeader("Authorization", "Bearer ${tokenStore.getAccessToken().orEmpty()}")
            .build()

        val response = chain.proceed(tokenized)
        if (response.code != 401) return response

        synchronized(this) {
            // Try refresh once. If it fails, propagate 401 → AuthRepository.invalidateSession()
            val refresh = tokenStore.getRefreshToken() ?: return response
            val fresh = runBlocking {
                runCatching { authApi.get().refresh(RefreshBody(refresh)) }.getOrNull()
            } ?: return response

            tokenStore.store(fresh.accessToken, fresh.refreshToken, fresh.expiresIn)
        }

        response.close()
        val retried = original.newBuilder()
            .addHeader("Authorization", "Bearer ${tokenStore.getAccessToken().orEmpty()}")
            .build()
        return chain.proceed(retried)
    }
}
```

---

## Logout

Critical UX rule: state-driven cleanup, no notifications, no custom modal curtain. The user sees the confirm alert with a spinner on the destructive button while async work runs; the alert auto-dismisses on completion. Phase 1 must flip `isGuest = true` synchronously so any open sheets gated on `!isGuest` (paywall, etc.) auto-dismiss in the same render pass.

```kotlin
suspend fun logout() {
    isLoggingOut.value = true
    try {
        bumpSessionGeneration()
        val capturedAccess = tokenStore.getAccessToken()
        val capturedRefresh = tokenStore.getRefreshToken()

        // Phase 1 — local state, drain pending writes
        signOutHandler?.invoke()
        // signOutHandler does, in order:
        //   1. await savedVersesRepo.drainPendingWrites()
        //   2. cancel any in-flight downloads
        //   3. audioPlayer.resetForLogout()
        //   4. notificationsManager.clearAllAlarms()
        //   5. audioResumeRepo.reset()
        //   6. bibleReadingRepo.reset()
        //   7. savedVersesRepo.clearAllLocal()
        //   8. engagementTracker.clearForSignOut()
        //   9. iapManager.resetForSignOut()
        //  10. router.resetForSignOut() (clear nav backstacks)
        clearProfile()
        isGuest.value = true        // synchronous — sheets dismiss this tick
        isLoggedIn.value = false

        // Phase 2 — best-effort network logout, 5s timeout each
        withTimeoutOrNull(5_000L) {
            api.logout(LogoutBody(refreshToken = capturedRefresh), bearer = capturedAccess)
        }
        withTimeoutOrNull(5_000L) {
            fcm.unregisterDevice(token = fcm.currentToken, bearer = capturedAccess)
        }

        // Phase 3 — clear tokens for real
        tokenStore.clear()
        googleCredentialManager.clearCredentialState()
    } finally {
        isLoggingOut.value = false
    }
}
```

---

## API calls

| Endpoint | When |
|---|---|
| `POST /api/v1/auth/oauth` | Google sign-in |
| `POST /api/v1/auth/guest` | Guest button |
| `POST /api/v1/auth/refresh` | Interceptor on 401 |
| `POST /api/v1/auth/logout` | Logout phase 2 |
| `GET /api/v1/users/me` | Post-login profile fetch (parallel with sync managers) |
| `GET /api/v1/users/me/interests` | Post-login interests fetch |
| `GET /api/v1/users/me/activity` | Post-login activity fetch |
| `PUT /api/v1/users/me/interests` | New-user interest selection submit |

---

## Edge cases

- **Network offline during sign-in**: surface error via inline banner inside the auth sheet, not a system Toast.
- **Google account with no email** (rare): backend rejects with 422; show a generic "couldn't sign you in" error.
- **Refresh token expired** (28 days): interceptor's refresh throws; route user back to AuthChoice with a one-shot Snackbar "session expired, please sign in again."
---

## Screenshots needed

- `auth-choice.png`
- `auth-google-credential-sheet.png`
- `auth-name-entry.png`
- `auth-interests.png`
- `auth-loading.png`
