package com.infaithlife.android.domain.model

import java.time.Instant
import java.util.UUID

data class JournalEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String? = null,
    val body: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val mood: String? = null,
)
