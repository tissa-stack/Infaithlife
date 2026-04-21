package com.infaithlife.android.presentation.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.domain.model.AppNotification
import com.infaithlife.android.domain.repository.NotificationsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PER_PAGE = 50

data class NotificationsUiState(
    val initialLoading: Boolean = false,
    val loadingMore: Boolean = false,
    val items: List<AppNotification> = emptyList(),
    val listError: String? = null,
    val nextPage: Int = 1,
    val totalPages: Int = 1,
    val hasMore: Boolean = false,
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val notificationsRepository: NotificationsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    fun loadInitial() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    initialLoading = true,
                    listError = null,
                    items = emptyList(),
                    nextPage = 1,
                    totalPages = 1,
                    hasMore = false,
                )
            }
            notificationsRepository.listNotifications(page = 1, perPage = PER_PAGE)
                .onSuccess { page ->
                    _uiState.update {
                        it.copy(
                            initialLoading = false,
                            items = page.items,
                            nextPage = 2,
                            totalPages = page.totalPages,
                            hasMore = page.items.isNotEmpty() && page.page < page.totalPages,
                            listError = null,
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            initialLoading = false,
                            listError = e.message,
                        )
                    }
                }
        }
    }

    fun loadMore() {
        val snap = _uiState.value
        if (snap.initialLoading || snap.loadingMore || !snap.hasMore) return
        val pageToLoad = snap.nextPage
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMore = true) }
            notificationsRepository.listNotifications(page = pageToLoad, perPage = PER_PAGE)
                .onSuccess { page ->
                    val merged = snap.items + page.items.filter { incoming ->
                        snap.items.none { existing -> existing.id == incoming.id }
                    }
                    _uiState.update {
                        it.copy(
                            loadingMore = false,
                            items = merged,
                            nextPage = pageToLoad + 1,
                            totalPages = page.totalPages,
                            hasMore = page.items.isNotEmpty() && pageToLoad < page.totalPages,
                            listError = null,
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(loadingMore = false, listError = e.message)
                    }
                }
        }
    }

    fun markReadLocally(notificationId: String) {
        _uiState.update { state ->
            state.copy(
                items = state.items.map { row ->
                    if (row.id == notificationId) row.copy(isRead = true) else row
                },
            )
        }
    }

    fun markAllRead(onUnreadCountsChanged: () -> Unit) {
        val previous = _uiState.value.items
        if (previous.none { !it.isRead }) return
        _uiState.update { state ->
            state.copy(items = state.items.map { it.copy(isRead = true) })
        }
        viewModelScope.launch {
            notificationsRepository.markAllRead()
                .onSuccess { onUnreadCountsChanged() }
                .onFailure {
                    _uiState.update { s -> s.copy(items = previous) }
                }
        }
    }
}
