package com.infaithlife.android.data.repository

import com.infaithlife.android.data.local.dao.JournalEntryDao
import com.infaithlife.android.data.local.entity.toEntity
import com.infaithlife.android.domain.model.JournalEntry
import com.infaithlife.android.domain.repository.JournalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class JournalRepositoryImpl @Inject constructor(
    private val journalEntryDao: JournalEntryDao,
) : JournalRepository {
    override fun observeEntries(): Flow<List<JournalEntry>> =
        journalEntryDao.observeAll().map { entries -> entries.map { it.toDomain() } }

    override suspend fun upsert(entry: JournalEntry) {
        journalEntryDao.upsert(entry.toEntity())
    }

    override suspend fun deleteById(entryId: String) {
        journalEntryDao.deleteById(entryId)
    }
}
