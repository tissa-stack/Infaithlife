package com.infaithlife.android.presentation.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.domain.model.AppNotificationDetail
import com.infaithlife.android.domain.repository.NotificationsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationDetailUiState(
    val loading: Boolean = true,
    val notification: AppNotificationDetail? = null,
    val error: String? = null,
)

@HiltViewModel
class NotificationDetailViewModel @Inject constructor(
    private val notificationsRepository: NotificationsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationDetailUiState())
    val uiState: StateFlow<NotificationDetailUiState> = _uiState.asStateFlow()

    fun load(
        notificationId: String,
        onUnreadCountsChanged: () -> Unit,
        onMarkedRead: (String) -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { NotificationDetailUiState(loading = true, error = null, notification = null) }
            notificationsRepository.getNotification(notificationId)
                .onSuccess { detail ->
                    _uiState.update {
                        it.copy(loading = false, notification = detail, error = null)
                    }
                    if (!detail.isRead) {
                        notificationsRepository.markRead(notificationId)
                            .onSuccess {
                                onUnreadCountsChanged()
                                onMarkedRead(notificationId)
                                _uiState.update { s ->
                                    val n = s.notification ?: return@update s
                                    s.copy(notification = n.copy(isRead = true))
                                }
                            }
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(loading = false, error = e.message, notification = null)
                    }
                }
        }
    }
}
