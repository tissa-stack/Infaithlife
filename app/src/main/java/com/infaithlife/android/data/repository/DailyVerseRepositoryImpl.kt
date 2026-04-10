package com.infaithlife.android.data.repository

import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.domain.model.DailyVerse
import com.infaithlife.android.domain.repository.DailyVerseRepository
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyVerseRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
) : DailyVerseRepository {

    override suspend fun getTodayVerse(languageCode: String): Result<DailyVerse?> =
        try {
            val dto = api.getTodayDailyVerse(lang = languageCode)
            Result.success(
                DailyVerse(
                    id = dto.id.orEmpty(),
                    title = dto.title.orEmpty(),
                    verseReference = dto.verseReference.orEmpty(),
                    verseText = dto.verseText.orEmpty(),
                    explanation = dto.explanation.orEmpty(),
                    versionName = dto.versionName.orEmpty(),
                    languageCode = dto.languageCode.orEmpty(),
                    imageUrl = dto.imageUrl?.takeIf { it.isNotBlank() },
                    audioUrl = dto.audioUrl?.takeIf { it.isNotBlank() },
                    audioStatus = dto.audioStatus,
                )
            )
        } catch (e: HttpException) {
            if (e.code() == 404) {
                Result.success(null)
            } else {
                Result.failure(e)
            }
        } catch (e: Throwable) {
            Result.failure(e)
        }
}
