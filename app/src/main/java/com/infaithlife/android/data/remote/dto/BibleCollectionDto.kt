package com.infaithlife.android.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/**
 * Core collection fields (used inside [BibleCollectionResponseDto.data] or at JSON root when the API
 * returns the object directly).
 */
data class BibleCollectionBodyDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("verse_count") val verseCount: Int? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
    /**
     * Full collection entries returned by GET collection (same shape as saved verses list items).
     */
    @SerializedName("items") val items: JsonElement? = null,
    @SerializedName("preview_verses") val previewVerses: JsonElement? = null,
    /**
     * Alternate key some APIs use; parsed leniently in the repository.
     */
    @SerializedName("verses") val verses: JsonElement? = null,
)

/**
 * Handles both wrapped responses (`success` + `data`) and raw collection JSON at the root
 * (common for GET-by-id / POST create).
 */
data class BibleCollectionResponseDto(
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: BibleCollectionBodyDto? = null,
    // Root-level fields when the body is not nested under `data`
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("verse_count") val verseCount: Int? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
    @SerializedName("items") val items: JsonElement? = null,
    @SerializedName("preview_verses") val previewVerses: JsonElement? = null,
    @SerializedName("verses") val verses: JsonElement? = null,
) {
    fun resolveBody(): BibleCollectionBodyDto? {
        if (data != null) return data
        val rid = id?.trim().orEmpty()
        if (rid.isNotEmpty()) {
            return BibleCollectionBodyDto(
                id = rid,
                name = name?.trim().orEmpty(),
                description = description,
                verseCount = verseCount,
                createdAt = createdAt,
                updatedAt = updatedAt,
                items = items,
                previewVerses = previewVerses,
                verses = verses,
            )
        }
        return null
    }
}

data class CreateCollectionRequest(
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String,
)

data class AddCollectionVerseRequest(
    @SerializedName("verse_id") val verseId: String,
    @SerializedName("note") val note: String,
)
