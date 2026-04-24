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
import kotlinx.coroutines.withTimeoutOrNull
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

        val cached = dailyVerseDao.getForDate(today, languageCode)
        if (cached != null) {
            val withAudio = ensureOfflineAudioBounded(cached)
            if (withAudio.localAudioPath != cached.localAudioPath) {
                dailyVerseDao.upsert(withAudio)
            }
            return Result.success(withAudio.toDomain())
        }

        return try {
            val dto = api.getTodayDailyVerse(lang = languageCode)
            val scheduledDate = dto.scheduledDate?.takeIf { it.isNotBlank() }?.take(10) ?: today
            val base = DailyVerseEntity(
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
            val withAudio = ensureOfflineAudioBounded(base)
            dailyVerseDao.upsert(withAudio)
            Result.success(withAudio.toDomain())
        } catch (e: HttpException) {
            if (e.code() == 404) Result.success(null) else Result.failure(e)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private suspend fun ensureOfflineAudio(entity: DailyVerseEntity): DailyVerseEntity {
        val remote = entity.audioUrl?.takeIf { it.isNotBlank() } ?: return entity
        val existing = entity.localAudioPath?.trim().orEmpty()
        if (existing.isNotEmpty() && File(existing).exists()) return entity
        return withContext(Dispatchers.IO) {
            val dir = File(appContext.filesDir, "daily_verse_audio").apply { mkdirs() }
            val ext = extensionForAudioUrl(remote)
            val dest = File(dir, "${entity.scheduledDate}_${entity.languageCode}$ext")
            if (downloadToFile(remote, dest)) {
                entity.copy(localAudioPath = dest.absolutePath)
            } else {
                entity
            }
        }
    }

    /**
     * Do not block Home initial render on large/slow audio file downloads.
     * Returns the entity unchanged if caching doesn't finish quickly.
     */
    private suspend fun ensureOfflineAudioBounded(entity: DailyVerseEntity): DailyVerseEntity {
        return withTimeoutOrNull(AUDIO_CACHE_TIMEOUT_MS) {
            ensureOfflineAudio(entity)
        } ?: entity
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

    private companion object {
        private const val AUDIO_CACHE_TIMEOUT_MS = 800L
    }
}
