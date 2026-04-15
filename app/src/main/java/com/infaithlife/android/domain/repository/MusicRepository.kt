package com.infaithlife.android.domain.repository

import androidx.paging.PagingData
import com.infaithlife.android.data.remote.dto.MusicTrackDto
import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    /** Infinite paged stream of tracks filtered by [allowInAlarms] and optional [search]. */
    fun getAlarmTracks(search: String? = null): Flow<PagingData<MusicTrackDto>>
}
