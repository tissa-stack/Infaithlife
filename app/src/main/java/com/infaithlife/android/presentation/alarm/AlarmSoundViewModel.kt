package com.infaithlife.android.presentation.alarm

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.infaithlife.android.data.remote.dto.MusicTrackDto
import com.infaithlife.android.domain.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class AlarmSoundViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val musicRepository: MusicRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _playingTrackId = MutableStateFlow<String?>(null)
    val playingTrackId: StateFlow<String?> = _playingTrackId.asStateFlow()

    private var player: ExoPlayer? = null

    /** Paged track list; refreshes automatically when the search query changes (300 ms debounce). */
    val tracks: Flow<PagingData<MusicTrackDto>> = _searchQuery
        .debounce(300L)
        .flatMapLatest { query ->
            musicRepository.getAlarmTracks(query.ifBlank { null })
        }
        .cachedIn(viewModelScope)

    fun onSearch(query: String) {
        _searchQuery.value = query
    }

    suspend fun fetchFirstAlarmTrack(): MusicTrackDto? = musicRepository.getFirstAlarmTrack()

    fun togglePreview(track: MusicTrackDto) {
        val trackId = track.id ?: return
        val url = track.fileUrl

        if (_playingTrackId.value == trackId) {
            // Stop current preview
            player?.stop()
            _playingTrackId.value = null
            return
        }

        if (url.isNullOrBlank()) return

        // Stop any previous playback
        player?.stop()
        player?.release()

        val exo = ExoPlayer.Builder(context).build().also { player = it }
        exo.setMediaItem(MediaItem.fromUri(url))
        exo.prepare()
        exo.playWhenReady = true
        _playingTrackId.value = trackId
    }

    fun stopPreview() {
        player?.stop()
        _playingTrackId.value = null
    }

    override fun onCleared() {
        player?.stop()
        player?.release()
        player = null
        super.onCleared()
    }
}
