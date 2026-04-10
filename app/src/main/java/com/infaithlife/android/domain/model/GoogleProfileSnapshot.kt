package com.infaithlife.android.domain.model

/**
 * Google account fields persisted after sign-in for profile UI.
 */
data class GoogleProfileSnapshot(
    val displayName: String,
    val givenName: String,
    val familyName: String,
    val email: String,
    val photoUrl: String?,
) {
    fun headerDisplayName(): String = when {
        displayName.isNotBlank() -> displayName
        givenName.isNotBlank() || familyName.isNotBlank() ->
            listOf(givenName, familyName).filter { it.isNotBlank() }.joinToString(" ")
        email.isNotBlank() -> email.substringBefore("@").replaceFirstChar { c ->
            if (c.isLowerCase()) c.titlecase() else c.toString()
        }
        else -> ""
    }

    companion object {
        val Empty = GoogleProfileSnapshot("", "", "", "", null)
    }
}
