package com.infaithlife.android.data.remote.api

import com.infaithlife.android.data.remote.dto.MusicTrackDto
import com.infaithlife.android.data.remote.dto.MusicTracksResponseDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface MusicApiService {

    @GET("api/v1/music/tracks")
    suspend fun listTracks(
        @Query("allow_in_alarms") allowInAlarms: Boolean? = null,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20,
    ): MusicTracksResponseDto

    @GET("api/v1/music/tracks/{track_id}")
    suspend fun getTrack(
        @Path("track_id") trackId: String,
    ): MusicTrackDto
}
