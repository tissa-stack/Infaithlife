package com.infaithlife.android.data.local

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.infaithlife.android.data.models.BibleVerseLine
import com.infaithlife.android.data.models.SavedVerse
import com.infaithlife.android.data.remote.dto.CalendarItemDto

/** Room TypeConverters for complex fields stored as JSON blobs. */
class Converters {

    private val gson = Gson()

    // ---- BibleVerseLine list ----

    @TypeConverter
    fun versesToJson(verses: List<BibleVerseLine>): String =
        gson.toJson(verses)

    @TypeConverter
    fun jsonToVerses(json: String): List<BibleVerseLine> =
        gson.fromJson(json, object : TypeToken<List<BibleVerseLine>>() {}.type)
            ?: emptyList()

    // ---- CalendarItemDto list ----

    @TypeConverter
    fun calendarItemsToJson(items: List<CalendarItemDto>): String =
        gson.toJson(items)

    @TypeConverter
    fun jsonToCalendarItems(json: String): List<CalendarItemDto> =
        gson.fromJson(json, object : TypeToken<List<CalendarItemDto>>() {}.type)
            ?: emptyList()

    // ---- SavedVerse list (collection verse cache) ----

    @TypeConverter
    fun savedVersesToJson(verses: List<SavedVerse>): String =
        gson.toJson(verses)

    @TypeConverter
    fun jsonToSavedVerses(json: String): List<SavedVerse> =
        gson.fromJson(json, object : TypeToken<List<SavedVerse>>() {}.type)
            ?: emptyList()
}
