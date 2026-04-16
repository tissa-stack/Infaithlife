package com.infaithlife.android.data.remote.api

import com.infaithlife.android.data.remote.dto.BibleBooksListResponseDto
import com.infaithlife.android.data.remote.dto.BibleChapterAudioDto
import com.infaithlife.android.data.remote.dto.BibleChapterDetailDto
import com.infaithlife.android.data.remote.dto.BibleChapterDto
import com.infaithlife.android.data.remote.dto.BibleLanguageDto
import com.infaithlife.android.data.remote.dto.BibleOfflineDownloadDto
import com.infaithlife.android.data.remote.dto.BibleVersionDto
import com.infaithlife.android.data.remote.dto.BibleVerseAudioDto
import com.infaithlife.android.data.remote.dto.BibleCollectionResponseDto
import com.infaithlife.android.data.remote.dto.BibleSearchResponseDto
import okhttp3.ResponseBody
import retrofit2.Response
import com.infaithlife.android.data.remote.dto.CreateCollectionRequest
import com.infaithlife.android.data.remote.dto.AddCollectionVerseRequest
import com.infaithlife.android.data.remote.dto.LogoutResponse
import com.infaithlife.android.data.remote.dto.SaveVerseRequest
import com.infaithlife.android.data.remote.dto.SaveVerseResponse
import com.infaithlife.android.data.remote.dto.SavedVersesResponseDto
import retrofit2.http.GET
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit service for Bible endpoints (separate from [InFaithApiService]).
 */
interface BibleApiService {

    @GET("api/v1/bible/versions")
    suspend fun listVersions(): List<BibleVersionDto>

    /** Full offline JSON bundle for one translation ([code] is the version short code, e.g. `KJV`). */
    @GET("api/v1/bible/versions/{code}/download")
    suspend fun downloadOfflineBible(
        @Path("code") code: String,
    ): BibleOfflineDownloadDto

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

    @GET("api/v1/bible/search")
    suspend fun searchVerses(
        @Query("q") q: String,
        @Query("version") version: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
    ): BibleSearchResponseDto

    @GET("api/v1/bible/books/{book_number}/chapters/{chapter_number}/audio")
    suspend fun getChapterAudio(
        @Path("book_number") bookNumber: Int,
        @Path("chapter_number") chapterNumber: Int,
        @Query("version") version: String,
    ): BibleChapterAudioDto

    @POST("api/v1/bible/verses/{verse_id}/save")
    suspend fun saveVerse(
        @Path("verse_id") verseId: String,
        @Body body: SaveVerseRequest,
    ): SaveVerseResponse

    @GET("api/v1/bible/verses/saved")
    suspend fun listSavedVerses(
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
        @Query("search") search: String? = null,
        @Query("language_code") languageCode: String? = null,
        @Query("version_code") versionCode: String? = null,
        @Query("book_number") bookNumber: Int? = null,
        @Query("chapter_number") chapterNumber: Int? = null,
        @Query("sort") sort: String = "newest",
    ): SavedVersesResponseDto

    @DELETE("api/v1/bible/verses/{verse_id}/save")
    suspend fun unsaveVerse(
        @Path("verse_id") verseId: String,
    ): LogoutResponse

    @GET("api/v1/bible/verses/{verse_id}/audio")
    suspend fun getVerseAudio(
        @Path("verse_id") verseId: String,
    ): BibleVerseAudioDto
    @POST("api/v1/bible/collections")
    suspend fun createCollection(
        @Body body: CreateCollectionRequest,
    ): BibleCollectionResponseDto

    @GET("api/v1/bible/collections")
    suspend fun listCollections(
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
    ): Response<ResponseBody>

    @GET("api/v1/bible/collections/{collection_id}")
    suspend fun getCollectionDetail(
        @Path("collection_id") collectionId: String,
    ): BibleCollectionResponseDto

    @POST("api/v1/bible/collections/{collection_id}/verses")
    suspend fun addVerseToCollection(
        @Path("collection_id") collectionId: String,
        @Body body: AddCollectionVerseRequest,
    ): SaveVerseResponse

    @DELETE("api/v1/bible/collections/{collection_id}/verses/{verse_id}")
    suspend fun removeVerseFromCollection(
        @Path("collection_id") collectionId: String,
        @Path("verse_id") verseId: String,
    ): LogoutResponse

    @DELETE("api/v1/bible/collections/{collection_id}")
    suspend fun deleteCollection(
        @Path("collection_id") collectionId: String,
    ): LogoutResponse
}

