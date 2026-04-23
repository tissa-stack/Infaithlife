package com.infaithlife.android.data.remote.dto

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken

/** One row from `GET /api/v1/bible/collections` list responses. */
data class BibleCollectionSummaryDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("verse_count") val verseCount: Int? = null,
)

data class ParsedCollectionsPage(
    val items: List<BibleCollectionSummaryDto>,
    val totalPages: Int,
)

/**
 * Parses list endpoint JSON whether the backend returns a root array, `{ items: [] }`,
 * `{ data: [] }`, or `{ data: { items: [], total_pages: N } }` (common for this API).
 */
object BibleCollectionsListParser {

    private val listType = object : TypeToken<List<BibleCollectionSummaryDto>>() {}.type

    fun parse(gson: Gson, raw: String): ParsedCollectionsPage {
        val root = runCatching { JsonParser.parseString(raw) }.getOrNull()
            ?: return ParsedCollectionsPage(emptyList(), 1)
        when {
            root.isJsonArray -> {
                val list = runCatching {
                    gson.fromJson<List<BibleCollectionSummaryDto>>(root, listType)
                }.getOrNull().orEmpty().filter { !it.id.isNullOrBlank() }
                return ParsedCollectionsPage(list, 1)
            }
            root.isJsonObject -> {
                val obj = root.asJsonObject
                val success = obj.get("success")?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asBoolean
                if (success == false) {
                    val msg = obj.get("message")?.takeIf { it.isJsonPrimitive }?.asString
                    error(msg?.takeIf { it.isNotBlank() } ?: "Collections list failed")
                }
                val items = extractSummaries(gson, obj)
                val totalPages = extractTotalPages(obj).coerceAtLeast(1)
                return ParsedCollectionsPage(items, totalPages)
            }
            else -> return ParsedCollectionsPage(emptyList(), 1)
        }
    }

    private fun extractSummaries(gson: Gson, obj: JsonObject): List<BibleCollectionSummaryDto> {
        val arrayKeys = listOf("items", "collections", "results")
        for (key in arrayKeys) {
            obj.get(key)?.takeIf { it.isJsonArray }?.let { arr ->
                val parsed = parseArray(gson, arr)
                if (parsed.isNotEmpty()) return parsed
            }
        }
        obj.get("data")?.let { dataEl ->
            if (dataEl.isJsonArray) {
                val parsed = parseArray(gson, dataEl)
                if (parsed.isNotEmpty()) return parsed
            }
            if (dataEl.isJsonObject) {
                val dataObj = dataEl.asJsonObject
                for (key in arrayKeys) {
                    dataObj.get(key)?.takeIf { it.isJsonArray }?.let { arr ->
                        val parsed = parseArray(gson, arr)
                        if (parsed.isNotEmpty()) return parsed
                    }
                }
            }
        }
        return emptyList()
    }

    private fun parseArray(gson: Gson, array: com.google.gson.JsonElement): List<BibleCollectionSummaryDto> =
        runCatching {
            gson.fromJson<List<BibleCollectionSummaryDto>>(array, listType)
        }.getOrNull().orEmpty().filter { !it.id.isNullOrBlank() }

    private fun extractTotalPages(obj: JsonObject): Int {
        fun fromMeta(meta: JsonObject): Int? {
            meta.get("total_pages")?.takeIf { it.isJsonPrimitive }?.asInt?.let { return it }
            meta.get("totalPages")?.takeIf { it.isJsonPrimitive }?.asInt?.let { return it }
            return null
        }
        obj.get("meta")?.takeIf { it.isJsonObject }?.asJsonObject?.let { fromMeta(it) }?.let { return it }
        obj.get("data")?.takeIf { it.isJsonObject }?.asJsonObject?.let { data ->
            data.get("total_pages")?.takeIf { it.isJsonPrimitive }?.asInt?.let { return it }
            data.get("totalPages")?.takeIf { it.isJsonPrimitive }?.asInt?.let { return it }
            data.get("meta")?.takeIf { it.isJsonObject }?.asJsonObject?.let { fromMeta(it) }?.let { return it }
        }
        obj.get("total_pages")?.takeIf { it.isJsonPrimitive }?.asInt?.let { return it }
        return 1
    }
}
