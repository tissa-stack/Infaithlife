package com.infaithlife.android.data.models

/**
 * Local Room snapshot for the signed-in user's saved verses list (unfiltered full sync).
 */
data class UserSavedContentSnapshot(
    val verses: List<SavedVerse>,
    /** From API `meta.total` at last successful sync. */
    val serverTotal: Int,
)
