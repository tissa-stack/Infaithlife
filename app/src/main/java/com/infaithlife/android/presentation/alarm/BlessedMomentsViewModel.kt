package com.infaithlife.android.presentation.alarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.data.alarm.AlarmScheduler
import com.infaithlife.android.domain.model.AlarmModel
import com.infaithlife.android.domain.repository.AlarmRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BlessedMomentsViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler,
) : ViewModel() {

    val alarms: StateFlow<List<AlarmModel>> = alarmRepository.observeAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(alarm: AlarmModel) {
        viewModelScope.launch {
            alarmRepository.upsert(alarm)
            alarmScheduler.schedule(alarm)
        }
    }

    fun setEnabled(alarmId: String, enabled: Boolean) {
        viewModelScope.launch {
            val alarm = alarms.value.find { it.id == alarmId } ?: return@launch
            val updated = alarm.copy(enabled = enabled)
            alarmRepository.upsert(updated)
            if (enabled) alarmScheduler.schedule(updated) else alarmScheduler.cancel(alarmId)
        }
    }

    fun delete(alarmId: String) {
        viewModelScope.launch {
            alarmRepository.delete(alarmId)
            alarmScheduler.cancel(alarmId)
        }
    }
}
