package com.infaithlife.android.domain.repository

/**
 * Domain-facing API boundary. Implementations live in `data.repository`.
 */
interface InFaithRepository {

    /** Optional connectivity probe using the configured base URL; remove when obsolete. */
    suspend fun checkConnectivity(): Result<Unit>
}
