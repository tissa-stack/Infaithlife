package com.infaithlife.android.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.domain.model.JournalEntry
import com.infaithlife.android.domain.repository.JournalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PrayerJournalViewModel @Inject constructor(
    private val journalRepository: JournalRepository,
) : ViewModel() {
    val entries: StateFlow<List<JournalEntry>> = journalRepository.observeEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var pendingSaveJob: Job? = null

    fun createDraft(): JournalEntry {
        val now = Instant.now()
        return JournalEntry(
            id = UUID.randomUUID().toString(),
            title = null,
            body = "",
            createdAt = now,
            updatedAt = now,
            mood = null,
        )
    }

    fun scheduleAutosave(entryId: String, title: String?, body: String, mood: String?) {
        pendingSaveJob?.cancel()
        pendingSaveJob = viewModelScope.launch {
            delay(500L)
            val now = Instant.now()
            val existing = entries.value.firstOrNull { it.id == entryId }
            journalRepository.upsert(
                JournalEntry(
                    id = entryId,
                    title = title?.trim()?.ifBlank { null },
                    body = body.trim(),
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                    mood = mood?.trim()?.ifBlank { null },
                ),
            )
        }
    }
}
