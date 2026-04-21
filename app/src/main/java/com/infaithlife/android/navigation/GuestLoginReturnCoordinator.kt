package com.infaithlife.android.navigation

import javax.inject.Inject
import javax.inject.Singleton

/**
 * After Google sign-in from the guest gate, restores the tab / flow the user was in.
 */
sealed class GuestLoginReturn {
    data object AlarmTab : GuestLoginReturn()
    data object ProfileTab : GuestLoginReturn()
    data object CollectionTab : GuestLoginReturn()
    /** Open the notifications overlay after signing in from the home bell. */
    data object Notifications : GuestLoginReturn()
    /** Return to the Bible reader after signing in from a guest-only Bible action. */
    data object BibleTab : GuestLoginReturn()
    data class BibleDownload(val bibleId: String) : GuestLoginReturn()
}

@Singleton
class GuestLoginReturnCoordinator @Inject constructor() {
    private var pending: GuestLoginReturn? = null

    fun setPending(target: GuestLoginReturn) {
        pending = target
    }

    fun peekPending(): GuestLoginReturn? = pending

    fun consumePending(): GuestLoginReturn? {
        val p = pending
        pending = null
        return p
    }
}
