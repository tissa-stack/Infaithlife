package com.infaithlife.android.data.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.infaithlife.android.data.remote.api.MusicApiService
import com.infaithlife.android.data.remote.dto.MusicTrackDto

class MusicTrackPagingSource(
    private val api: MusicApiService,
    private val search: String?,
) : PagingSource<Int, MusicTrackDto>() {

    override fun getRefreshKey(state: PagingState<Int, MusicTrackDto>): Int? {
        return state.anchorPosition?.let { anchor ->
            state.closestPageToPosition(anchor)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchor)?.nextKey?.minus(1)
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, MusicTrackDto> {
        val page = params.key ?: 1
        return runCatching {
            val response = api.listTracks(
                allowInAlarms = true,
                search = search?.takeIf { it.isNotBlank() },
                page = page,
                perPage = params.loadSize.coerceAtMost(20),
            )
            val tracks = response.data.orEmpty()
            val totalPages = response.meta?.totalPages ?: 1
            LoadResult.Page(
                data = tracks,
                prevKey = if (page == 1) null else page - 1,
                nextKey = if (page >= totalPages) null else page + 1,
            )
        }.getOrElse { LoadResult.Error(it) }
    }
}
