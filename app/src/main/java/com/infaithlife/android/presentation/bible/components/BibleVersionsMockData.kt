package com.infaithlife.android.presentation.bible.components

import com.infaithlife.android.data.models.Bible
import com.infaithlife.android.data.models.BibleLanguage
import com.infaithlife.android.data.models.DownloadStatus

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

    /** Two default translations on device; guests may use these without signing in. */
    val initialDownloadedBibles: List<Bible> = listOf(niv, csb)

    /** Additional catalog entries (downloading new ones requires a full account). */
    val initialAvailableBibles: List<Bible> = listOf(nasb, msg, kjv, esv, nlt)

    fun initialDownloadStatuses(): Map<String, DownloadStatus> = mapOf(
        "nasb" to DownloadStatus.NOT_DOWNLOADED,
        "msg" to DownloadStatus.NOT_DOWNLOADED,
        "kjv" to DownloadStatus.NOT_DOWNLOADED,
        "esv" to DownloadStatus.DOWNLOADING,
        "nlt" to DownloadStatus.NOT_DOWNLOADED
    )
}
