package com.infaithlife.android.domain.repository

import com.infaithlife.android.domain.model.AlarmModel
import kotlinx.coroutines.flow.Flow

interface AlarmRepository {
    fun observeAlarms(): Flow<List<AlarmModel>>
    suspend fun upsert(alarm: AlarmModel)
    suspend fun delete(alarmId: String)
    suspend fun getAll(): List<AlarmModel>
}
