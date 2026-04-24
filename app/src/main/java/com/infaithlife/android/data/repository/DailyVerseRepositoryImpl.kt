package com.infaithlife.android.data.repository

import android.content.Context
import com.infaithlife.android.data.local.dao.DailyVerseDao
import com.infaithlife.android.data.local.entity.DailyVerseEntity
import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.domain.model.DailyVerse
import com.infaithlife.android.domain.repository.DailyVerseRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyVerseRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
    private val dailyVerseDao: DailyVerseDao,
    @ApplicationContext private val appContext: Context,
) : DailyVerseRepository {

    override suspend fun getTodayVerse(languageCode: String): Result<DailyVerse?> {
        val today = todayIso()

        val weekAgo = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1_000L
        runCatching { dailyVerseDao.deleteOlderThan(weekAgo) }

        // Return a cached verse instantly — audio pre-caching is handled separately
        // by warmAudioCache() so it never delays the shimmer → content transition.
        val cached = dailyVerseDao.getForDate(today, languageCode)
        if (cached != null) {
            return Result.success(cached.toDomain())
        }

        return try {
            val dto = api.getTodayDailyVerse(lang = languageCode)
            val scheduledDate = dto.scheduledDate?.takeIf { it.isNotBlank() }?.take(10) ?: today
            val entity = DailyVerseEntity(
                scheduledDate = scheduledDate,
                languageCode = dto.languageCode?.takeIf { it.isNotBlank() } ?: languageCode,
                id = dto.id.orEmpty(),
                title = dto.title.orEmpty(),
                verseReference = dto.verseReference.orEmpty(),
                verseText = dto.verseText.orEmpty(),
                explanation = dto.explanation.orEmpty(),
                versionName = dto.versionName.orEmpty(),
                imageUrl = dto.imageUrl?.takeIf { it.isNotBlank() },
                audioUrl = dto.audioUrl?.takeIf { it.isNotBlank() },
                audioStatus = dto.audioStatus,
                localAudioPath = null,
                cachedAt = System.currentTimeMillis(),
            )
            // Persist the verse immediately without waiting for the audio download.
            dailyVerseDao.upsert(entity)
            Result.success(entity.toDomain())
        } catch (e: HttpException) {
            if (e.code() == 404) Result.success(null) else Result.failure(e)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    /**
     * Downloads and caches the audio file for today's verse in the background.
     *
     * This is intentionally separated from [getTodayVerse] so that audio I/O never
     * blocks the shimmer → content transition. Call this in a fire-and-forget coroutine
     * after the verse is already displayed. If the audio is already cached locally the
     * method returns instantly; if the download fails the DB row is left unchanged and
     * the next call will retry automatically.
     */
    override suspend fun warmAudioCache(languageCode: String) {
        val today = todayIso()
        val entity = dailyVerseDao.getForDate(today, languageCode) ?: return
        val remote = entity.audioUrl?.takeIf { it.isNotBlank() } ?: return
        val existing = entity.localAudioPath?.trim().orEmpty()
        if (existing.isNotEmpty() && File(existing).exists()) return
        withContext(Dispatchers.IO) {
            val dir = File(appContext.filesDir, "daily_verse_audio").apply { mkdirs() }
            val ext = extensionForAudioUrl(remote)
            val dest = File(dir, "${entity.scheduledDate}_${entity.languageCode}$ext")
            if (downloadToFile(remote, dest)) {
                dailyVerseDao.upsert(entity.copy(localAudioPath = dest.absolutePath))
            }
        }
    }

    private fun extensionForAudioUrl(url: String): String {
        val path = runCatching { URL(url).path }.getOrNull().orEmpty()
        val dot = path.lastIndexOf('.')
        if (dot in 1 until path.lastIndex) {
            val ext = path.substring(dot).take(8).lowercase(Locale.US)
            if (ext.length in 4..8 && ext.all { it == '.' || it.isLetterOrDigit() }) return ext
        }
        return ".audio"
    }

    private fun downloadToFile(url: String, dest: File): Boolean =
        runCatching {
            URL(url).openStream().use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            dest.exists() && dest.length() > 0L
        }.getOrDefault(false)

    private fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

}
