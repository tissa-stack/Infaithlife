package com.infaithlife.android.domain.repository

/**
 * Public legal documents (no auth required on the server).
 */
interface LegalContentRepository {
    suspend fun getPrivacyPolicy(): Result<String>

    suspend fun getTermsOfService(): Result<String>

    suspend fun getLicenses(): Result<String>
}
