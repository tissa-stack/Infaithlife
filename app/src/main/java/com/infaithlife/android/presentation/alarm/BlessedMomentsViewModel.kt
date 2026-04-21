package com.infaithlife.android.presentation.alarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.data.alarm.AlarmAudioCache
import com.infaithlife.android.data.alarm.AlarmScheduler
import com.infaithlife.android.domain.model.AlarmModel
import com.infaithlife.android.domain.repository.AlarmRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class BlessedMomentsViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler,
    private val alarmAudioCache: AlarmAudioCache,
) : ViewModel() {

    val alarms: StateFlow<List<AlarmModel>> = alarmRepository.observeAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _alarmMutationLoading = MutableStateFlow(false)
    val alarmMutationLoading: StateFlow<Boolean> = _alarmMutationLoading.asStateFlow()

    fun save(alarm: AlarmModel, onFinished: () -> Unit = {}) {
        viewModelScope.launch {
            _alarmMutationLoading.value = true
            try {
                val ready = ensureCachedAlarm(alarm)
                alarmRepository.upsert(ready)
                alarmScheduler.schedule(ready)
                onFinished()
            } finally {
                _alarmMutationLoading.value = false
            }
        }
    }

    fun setEnabled(alarmId: String, enabled: Boolean) {
        viewModelScope.launch {
            val alarm = alarms.value.find { it.id == alarmId } ?: return@launch
            var updated = alarm.copy(enabled = enabled)
            if (enabled) {
                updated = ensureCachedAlarm(updated)
            }
            alarmRepository.upsert(updated)
            if (enabled) alarmScheduler.schedule(updated) else alarmScheduler.cancel(alarm)
        }
    }

    fun delete(alarmId: String, onFinished: () -> Unit = {}) {
        viewModelScope.launch {
            _alarmMutationLoading.value = true
            try {
                val alarm = alarms.value.find { it.id == alarmId }
                alarmRepository.delete(alarmId)
                alarm?.let { alarmScheduler.cancel(it) }
                onFinished()
            } finally {
                _alarmMutationLoading.value = false
            }
        }
    }

    private suspend fun ensureCachedAlarm(alarm: AlarmModel): AlarmModel {
        val tid = alarm.trackId?.takeIf { it.isNotBlank() } ?: return alarm
        val url = alarm.trackFileUrl?.takeIf { it.isNotBlank() } ?: return alarm
        val existing = alarm.trackLocalPath?.takeIf { it.isNotBlank() }
        if (existing != null && File(existing).exists() && File(existing).length() > 0L) {
            return alarm
        }
        return alarmAudioCache.ensureCached(tid, url).fold(
            onSuccess = { path -> alarm.copy(trackLocalPath = path) },
            onFailure = { alarm },
        )
    }
}
