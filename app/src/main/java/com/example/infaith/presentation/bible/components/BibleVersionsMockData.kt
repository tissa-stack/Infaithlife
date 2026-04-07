package com.example.infaith.presentation.bible.components

import com.example.infaith.data.models.Bible
import com.example.infaith.data.models.BibleLanguage
import com.example.infaith.data.models.DownloadStatus

/** Placeholder until API + paging; swap for repository flow. */
object BibleVersionsMockData {

    val languages: List<BibleLanguage> = listOf(
        BibleLanguage("ar", "Arabic"),
        BibleLanguage("eu", "Basque"),
        BibleLanguage("bn-in", "Bengali (India)"),
        BibleLanguage("bho-in", "Bhojpuri (India)"),
        BibleLanguage("bg", "Bulgarian"),
        BibleLanguage("yue-hk", "Cantonese (Hong Kong)"),
        BibleLanguage("ca", "Catalan"),
        BibleLanguage("hr", "Croatian"),
        BibleLanguage("cs", "Czech"),
        BibleLanguage("da", "Danish"),
        BibleLanguage("nl-be", "Dutch (Belgium)"),
        BibleLanguage("en-in", "English (India)"),
        BibleLanguage("en-us", "English (US)")
    )

    private val niv = Bible("niv", "NIV", "New International Version")
    private val csb = Bible("csb", "CSB", "Christian Standard Bible")
    private val nasb = Bible("nasb", "NASB", "New American Standard Bible")
    private val msg = Bible("msg", "MSG", "The Message")
    private val kjv = Bible("kjv", "KJV", "King James Version")
    private val esv = Bible("esv", "ESV", "English Standard Version")
    private val nlt = Bible("nlt", "NLT", "New Living Translation")

    /** Already on device at startup (includes items marked downloaded in the catalog). */
    val initialDownloadedBibles: List<Bible> = listOf(niv, csb, nasb, msg)

    /** Catalog entries not yet merged into [initialDownloadedBibles]. */
    val initialAvailableBibles: List<Bible> = listOf(kjv, esv, nlt)

    fun initialDownloadStatuses(): Map<String, DownloadStatus> = mapOf(
        "kjv" to DownloadStatus.NOT_DOWNLOADED,
        "esv" to DownloadStatus.DOWNLOADING,
        "nlt" to DownloadStatus.NOT_DOWNLOADED
    )
}
