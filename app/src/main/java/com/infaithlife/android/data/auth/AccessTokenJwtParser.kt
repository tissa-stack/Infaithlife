package com.infaithlife.android.data.auth

import android.util.Base64
import org.json.JSONObject

/**
 * Best-effort JWT `exp` read for access tokens. Returns null if the token is not a JWT or has no exp.
 */
object AccessTokenJwtParser {
    private const val MIN_REMAINING_SEC_TO_SKIP_PROACTIVE_REFRESH = 120L

    /** Epoch seconds when the access token expires, or null if unknown. */
    fun expiryEpochSeconds(accessToken: String?): Long? {
        if (accessToken.isNullOrBlank()) return null
        return runCatching {
            val parts = accessToken.split('.')
            if (parts.size < 2) return@runCatching null
            val payload = parts[1]
            val padded = payload + "=".repeat((4 - payload.length % 4) % 4)
            val jsonBytes = Base64.decode(padded, Base64.URL_SAFE or Base64.NO_WRAP)
            val json = jsonBytes.toString(Charsets.UTF_8)
            val exp = JSONObject(json).optLong("exp", 0L)
            exp.takeIf { it > 0 }
        }.getOrNull()
    }

    /**
     * If the JWT is still valid for longer than [MIN_REMAINING_SEC_TO_SKIP_PROACTIVE_REFRESH],
     * proactive refresh can be skipped.
     */
    fun isStillFresh(accessToken: String?, nowEpochSeconds: Long = System.currentTimeMillis() / 1000): Boolean {
        val exp = expiryEpochSeconds(accessToken) ?: return false
        return exp - nowEpochSeconds > MIN_REMAINING_SEC_TO_SKIP_PROACTIVE_REFRESH
    }
}
