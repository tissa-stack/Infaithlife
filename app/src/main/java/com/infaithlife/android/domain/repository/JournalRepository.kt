package com.infaithlife.android.domain.repository

import com.infaithlife.android.domain.model.JournalEntry
import kotlinx.coroutines.flow.Flow

interface JournalRepository {
    fun observeEntries(): Flow<List<JournalEntry>>
    suspend fun upsert(entry: JournalEntry)
    suspend fun deleteById(entryId: String)
}
