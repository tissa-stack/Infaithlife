package com.infaithlife.android.data.remote.api

import com.infaithlife.android.data.remote.dto.BibleBooksListResponseDto
import com.infaithlife.android.data.remote.dto.BibleChapterAudioDto
import com.infaithlife.android.data.remote.dto.BibleChapterDetailDto
import com.infaithlife.android.data.remote.dto.BibleChapterDto
import com.infaithlife.android.data.remote.dto.BibleLanguageDto
import com.infaithlife.android.data.remote.dto.BibleVersionDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit service for Bible endpoints (separate from [InFaithApiService]).
 */
interface BibleApiService {

    @GET("api/v1/bible/versions")
    suspend fun listVersions(): List<BibleVersionDto>

    @GET("api/v1/bible/languages")
    suspend fun listLanguages(): List<BibleLanguageDto>

    /** `version` is the translation code (e.g. `KJV`), not the version UUID. */
    @GET("api/v1/bible/books")
    suspend fun listBooks(
        @Query("version") version: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
    ): BibleBooksListResponseDto

    @GET("api/v1/bible/books/{book_number}/chapters")
    suspend fun listChapters(
        @Path("book_number") bookNumber: Int,
        @Query("version") version: String,
    ): List<BibleChapterDto>

    @GET("api/v1/bible/books/{book_number}/chapters/{chapter_number}")
    suspend fun getChapter(
        @Path("book_number") bookNumber: Int,
        @Path("chapter_number") chapterNumber: Int,
        @Query("version") version: String,
    ): BibleChapterDetailDto

    @GET("api/v1/bible/books/{book_number}/chapters/{chapter_number}/audio")
    suspend fun getChapterAudio(
        @Path("book_number") bookNumber: Int,
        @Path("chapter_number") chapterNumber: Int,
        @Query("version") version: String,
    ): BibleChapterAudioDto
}
