package com.infaithlife.android.data.alarm

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Downloads alarm music tracks into app storage so [AlarmRingService] can play offline.
 */
@Singleton
class AlarmAudioCache @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
) {
    private val cacheDir: File
        get() = File(context.filesDir, "alarm_tracks").also { it.mkdirs() }

    fun localFileForTrack(trackId: String): File =
        File(cacheDir, "${trackId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }}.audio")

    /**
     * Ensures the track exists locally; returns absolute file path on success.
     */
    suspend fun ensureCached(trackId: String, url: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = localFileForTrack(trackId)
            if (file.exists() && file.length() > 0L) {
                return@runCatching file.absolutePath
            }
            val request = Request.Builder().url(url).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("Download failed: HTTP ${response.code}")
                val body = response.body ?: error("Empty body")
                file.outputStream().use { out -> body.byteStream().copyTo(out) }
            }
            file.absolutePath
        }
    }
}
