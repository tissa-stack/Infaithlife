package com.infaithlife.android.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.infaithlife.android.domain.model.AlarmModel
import com.infaithlife.android.domain.repository.AlarmRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class AlarmRepositoryImpl @Inject constructor(
    @Named("alarm_store")
    private val dataStore: DataStore<Preferences>,
    private val gson: Gson,
) : AlarmRepository {

    private val listType = object : TypeToken<List<AlarmModel>>() {}.type

    override fun observeAlarms(): Flow<List<AlarmModel>> =
        dataStore.data.map { prefs -> decode(prefs[KEY_ALARMS]) }

    override suspend fun upsert(alarm: AlarmModel) {
        dataStore.edit { prefs ->
            val current = decode(prefs[KEY_ALARMS]).toMutableList()
            val idx = current.indexOfFirst { it.id == alarm.id }
            if (idx >= 0) current[idx] = alarm else current.add(0, alarm)
            prefs[KEY_ALARMS] = gson.toJson(current)
        }
    }

    override suspend fun delete(alarmId: String) {
        dataStore.edit { prefs ->
            val current = decode(prefs[KEY_ALARMS]).toMutableList()
            current.removeAll { it.id == alarmId }
            prefs[KEY_ALARMS] = gson.toJson(current)
        }
    }

    override suspend fun getAll(): List<AlarmModel> =
        decode(dataStore.data.first()[KEY_ALARMS])

    private fun decode(json: String?): List<AlarmModel> =
        if (json.isNullOrBlank()) emptyList()
        else runCatching { gson.fromJson<List<AlarmModel>>(json, listType) }.getOrDefault(emptyList())

    companion object {
        private val KEY_ALARMS = stringPreferencesKey("alarms_json")
    }
}
