package com.infaithlife.android.data.local.offline

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.infaithlife.android.data.models.BibleVerseLine
import com.infaithlife.android.data.models.BibleVerseTiming

class OfflineBibleConverters {

    private val gson = Gson()

    @TypeConverter
    fun verseLinesToJson(verses: List<BibleVerseLine>): String = gson.toJson(verses)

    @TypeConverter
    fun jsonToVerseLines(json: String): List<BibleVerseLine> =
        gson.fromJson(json, object : TypeToken<List<BibleVerseLine>>() {}.type) ?: emptyList()

    @TypeConverter
    fun timingsToJson(t: List<BibleVerseTiming>): String = gson.toJson(t)

    @TypeConverter
    fun jsonToTimings(json: String): List<BibleVerseTiming> =
        gson.fromJson(json, object : TypeToken<List<BibleVerseTiming>>() {}.type) ?: emptyList()
}
