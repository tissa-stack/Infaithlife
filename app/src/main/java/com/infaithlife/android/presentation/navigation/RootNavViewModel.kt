package com.infaithlife.android.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.domain.model.AppStartDestination
import com.infaithlife.android.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RootNavViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _startDestination = MutableStateFlow(AppStartDestination.Onboarding)
    val startDestination: StateFlow<AppStartDestination> = _startDestination.asStateFlow()

    fun hydrate() {
        viewModelScope.launch {
            sessionRepository.hydrateAuthFromDisk()
            _startDestination.value = sessionRepository.resolveStartDestination()
            _isReady.value = true
        }
    }
}