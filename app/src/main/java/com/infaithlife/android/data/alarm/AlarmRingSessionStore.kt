package com.infaithlife.android.data.alarm

import android.content.Context
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmRingSessionStore
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val gson: Gson,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun setActive(snapshot: AlarmRingSessionSnapshot) {
        prefs.edit().putString(KEY_JSON, gson.toJson(snapshot)).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_JSON).apply()
    }

    fun peekSnapshot(): AlarmRingSessionSnapshot? {
        val json = prefs.getString(KEY_JSON, null) ?: return null
        return runCatching { gson.fromJson(json, AlarmRingSessionSnapshot::class.java) }.getOrNull()
    }

    private companion object {
        const val PREFS_NAME = "alarm_ring_session"
        const val KEY_JSON = "active"
    }
}
