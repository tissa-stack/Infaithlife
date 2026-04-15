package com.infaithlife.android.data.repository

import com.infaithlife.android.data.local.dao.DailyVerseDao
import com.infaithlife.android.data.local.entity.DailyVerseEntity
import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.domain.model.DailyVerse
import com.infaithlife.android.domain.repository.DailyVerseRepository
import retrofit2.HttpException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyVerseRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
    private val dailyVerseDao: DailyVerseDao,
) : DailyVerseRepository {

    override suspend fun getTodayVerse(languageCode: String): Result<DailyVerse?> {
        val today = todayIso()

        // Prune stale entries (older than 7 days) silently
        val weekAgo = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1_000L
        runCatching { dailyVerseDao.deleteOlderThan(weekAgo) }

        // Serve from cache if today's entry exists
        val cached = dailyVerseDao.getForDate(today, languageCode)
        if (cached != null) {
            return Result.success(cached.toDomain())
        }

        // Fetch from network, cache, return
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
                cachedAt = System.currentTimeMillis(),
            )
            dailyVerseDao.upsert(entity)
            Result.success(entity.toDomain())
        } catch (e: HttpException) {
            if (e.code() == 404) Result.success(null) else Result.failure(e)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
}
