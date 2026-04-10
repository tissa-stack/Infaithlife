package com.infaithlife.android.data.auth

import android.util.Base64
import org.json.JSONObject

/**
 * Reads standard OIDC claims from a Google ID token JWT payload (middle segment).
 */
object IdTokenPayloadParser {

    fun parseEmail(idToken: String): String? {
        val json = decodePayload(idToken) ?: return null
        return json.optString("email", "").takeIf { it.isNotBlank() }
    }

    fun parseGivenName(idToken: String): String? {
        val json = decodePayload(idToken) ?: return null
        return json.optString("given_name", "").takeIf { it.isNotBlank() }
    }

    fun parseFamilyName(idToken: String): String? {
        val json = decodePayload(idToken) ?: return null
        return json.optString("family_name", "").takeIf { it.isNotBlank() }
    }

    private fun decodePayload(idToken: String): JSONObject? {
        val parts = idToken.split('.')
        if (parts.size < 2) return null
        return try {
            val payload = parts[1]
            val decoded = Base64.decode(
                payload,
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
            )
            JSONObject(String(decoded, Charsets.UTF_8))
        } catch (_: Exception) {
            null
        }
    }
}
