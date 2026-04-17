package com.infaithlife.android.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.infaithlife.android.data.remote.api.MusicApiService
import com.infaithlife.android.data.remote.dto.MusicTrackDto
import com.infaithlife.android.domain.repository.MusicRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepositoryImpl @Inject constructor(
    private val api: MusicApiService,
) : MusicRepository {

    override fun getAlarmTracks(search: String?): Flow<PagingData<MusicTrackDto>> =
        Pager(
            config = PagingConfig(
                pageSize = 20,
                prefetchDistance = 5,
                enablePlaceholders = false,
            ),
            pagingSourceFactory = { MusicTrackPagingSource(api, search) },
        ).flow

    override suspend fun getFirstAlarmTrack(): MusicTrackDto? = runCatching {
        api.listTracks(
            allowInAlarms = true,
            search = null,
            page = 1,
            perPage = 1,
        ).data?.firstOrNull()
    }.getOrNull()
}
