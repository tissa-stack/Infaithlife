package com.infaithlife.android.data.repository

import com.google.gson.JsonParser
import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.domain.repository.LegalContentRepository
import okhttp3.ResponseBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LegalContentRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
) : LegalContentRepository {

    override suspend fun getPrivacyPolicy(): Result<String> =
        readLegal(api.getPrivacyPolicy())

    override suspend fun getTermsOfService(): Result<String> =
        readLegal(api.getTermsOfService())

    override suspend fun getLicenses(): Result<String> =
        readLegal(api.getLicenses())

    private fun readLegal(body: ResponseBody): Result<String> = runCatching {
        body.use { extractDisplayText(it.string()) }
    }

    private fun extractDisplayText(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) return trimmed
        return try {
            val obj = JsonParser.parseString(trimmed).asJsonObject
            val keys = listOf("html", "content", "body", "text", "markdown", "document")
            for (key in keys) {
                val el = obj.get(key) ?: continue
                if (el.isJsonPrimitive && el.asJsonPrimitive.isString) {
                    val s = el.asString.trim()
                    if (s.isNotBlank()) return s
                }
            }
            trimmed
        } catch (_: Exception) {
            trimmed
        }
    }
}
