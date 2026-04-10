package com.infaithlife.android.navigation

import javax.inject.Inject
import javax.inject.Singleton

/**
 * After Google sign-in from the guest gate, restores the tab / flow the user was in.
 */
sealed class GuestLoginReturn {
    data object AlarmTab : GuestLoginReturn()
    data object ProfileTab : GuestLoginReturn()
    data class BibleDownload(val bibleId: String) : GuestLoginReturn()
}

@Singleton
class GuestLoginReturnCoordinator @Inject constructor() {
    private var pending: GuestLoginReturn? = null

    fun setPending(target: GuestLoginReturn) {
        pending = target
    }

    fun consumePending(): GuestLoginReturn? {
        val p = pending
        pending = null
        return p
    }
}
