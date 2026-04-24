package com.infaithlife.android.data.auth

import android.os.SystemClock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Process-wide throttle for high-cost session/bootstrap calls.
 * Keeps startup smooth by avoiding duplicate API bursts from multiple view-models.
 */
@Singleton
class SessionCallThrottle @Inject constructor() {
    private val lock = Any()
    private val lastRunAtMs = mutableMapOf<String, Long>()

    fun shouldRun(key: String, minIntervalMs: Long): Boolean {
        val now = SystemClock.elapsedRealtime()
        synchronized(lock) {
            val last = lastRunAtMs[key]
            if (last != null && now - last < minIntervalMs) return false
            lastRunAtMs[key] = now
            return true
        }
    }
}
