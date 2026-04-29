package com.infaithlife.android.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.infaithlife.android.domain.model.JournalEntry
import java.time.Instant

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val title: String?,
    val body: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val mood: String? = null,
) {
    fun toDomain(): JournalEntry = JournalEntry(
        id = id,
        title = title,
        body = body,
        createdAt = Instant.ofEpochMilli(createdAtEpochMs),
        updatedAt = Instant.ofEpochMilli(updatedAtEpochMs),
        mood = mood,
    )
}

fun JournalEntry.toEntity(): JournalEntryEntity = JournalEntryEntity(
    id = id,
    title = title,
    body = body,
    createdAtEpochMs = createdAt.toEpochMilli(),
    updatedAtEpochMs = updatedAt.toEpochMilli(),
    mood = mood,
)
