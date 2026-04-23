package com.infaithlife.android.presentation.calendar

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.data.remote.dto.CalendarItemDto
import com.infaithlife.android.domain.repository.CalendarRepository
import com.infaithlife.android.util.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

data class CalendarUiState(
    val displayYear: Int = 0,
    /** 0-based month index matching [java.util.Calendar.MONTH] (January = 0). */
    val displayMonth: Int = 0,
    val monthItems: List<CalendarItemDto> = emptyList(),
    val isLoadingMonth: Boolean = false,
    val monthError: String? = null,
    /** ISO "yyyy-MM-dd" of the day the user tapped; null when no sheet is open. */
    val selectedDate: String? = null,
    val selectedDayItems: List<CalendarItemDto> = emptyList(),
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val calendarRepository: CalendarRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {
    private val monthCache = linkedMapOf<Pair<Int, Int>, List<CalendarItemDto>>()
    private val maxCachedMonths = 13

    private val _uiState = MutableStateFlow(
        Calendar.getInstance().let { now ->
            CalendarUiState(
                displayYear = now.get(Calendar.YEAR),
                displayMonth = now.get(Calendar.MONTH),
            )
        }
    )
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    /** Tracks the in-flight load so rapid taps cancel the previous request. */
    private var loadJob: Job? = null

    init {
        loadMonthCalendar(_uiState.value.displayMonth, _uiState.value.displayYear)
    }

    fun onPreviousMonth() {
        val cal = calendarOf(_uiState.value.displayYear, _uiState.value.displayMonth)
        cal.add(Calendar.MONTH, -1)
        val newYear = cal.get(Calendar.YEAR)
        val newMonth = cal.get(Calendar.MONTH)
        _uiState.update {
            it.copy(
                displayYear = newYear,
                displayMonth = newMonth,
                isLoadingMonth = true,
                monthError = null,
                selectedDate = null,
                selectedDayItems = emptyList(),
            )
        }
        loadMonthCalendar(newMonth, newYear)
    }

    fun onNextMonth() {
        val cal = calendarOf(_uiState.value.displayYear, _uiState.value.displayMonth)
        cal.add(Calendar.MONTH, 1)
        val newYear = cal.get(Calendar.YEAR)
        val newMonth = cal.get(Calendar.MONTH)
        _uiState.update {
            it.copy(
                displayYear = newYear,
                displayMonth = newMonth,
                isLoadingMonth = true,
                monthError = null,
                selectedDate = null,
                selectedDayItems = emptyList(),
            )
        }
        loadMonthCalendar(newMonth, newYear)
    }

    fun onDaySelected(dayOfMonth: Int) {
        val state = _uiState.value
        val dateStr = buildIsoDate(state.displayYear, state.displayMonth, dayOfMonth)
        val items = state.monthItems.filter { it.date == dateStr }
        if (items.isNotEmpty()) {
            _uiState.update { it.copy(selectedDate = dateStr, selectedDayItems = items) }
        }
    }

    fun onDismissBottomSheet() {
        _uiState.update { it.copy(selectedDate = null, selectedDayItems = emptyList()) }
    }

    fun retryLoad() {
        val state = _uiState.value
        _uiState.update { it.copy(monthError = null, isLoadingMonth = true) }
        loadMonthCalendar(state.displayMonth, state.displayYear)
    }

    /**
     * Month and year are passed explicitly so there is zero risk of reading
     * stale state from a previous coroutine still in the queue.
     */
    private fun loadMonthCalendar(month: Int, year: Int) {
        val key = year to month
        monthCache[key]?.let { cached ->
            _uiState.update {
                it.copy(
                    monthItems = cached,
                    isLoadingMonth = false,
                    monthError = null,
                )
            }
            return
        }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMonth = true, monthError = null) }
            calendarRepository.getMonthCalendar(
                month = month + 1,   // API is 1-based; Calendar.MONTH is 0-based
                year = year,
            ).onSuccess { items ->
                cacheMonth(year = year, month = month, items = items)
                _uiState.update { it.copy(monthItems = items, isLoadingMonth = false) }
                prefetchAdjacentMonths(year = year, month = month)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        monthItems = emptyList(),
                        isLoadingMonth = false,
                        monthError = error.userMessage(appContext),
                    )
                }
            }
        }
    }

    private fun cacheMonth(year: Int, month: Int, items: List<CalendarItemDto>) {
        monthCache[year to month] = items
        while (monthCache.size > maxCachedMonths) {
            val firstKey = monthCache.keys.firstOrNull() ?: break
            monthCache.remove(firstKey)
        }
    }

    private fun prefetchAdjacentMonths(year: Int, month: Int) {
        val offsets = listOf(-6, -5, -4, -3, -2, -1, 1, 2, 3, 4, 5, 6)
        offsets.forEach { offset ->
            val cal = calendarOf(year, month)
            cal.add(Calendar.MONTH, offset)
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH)
            val key = y to m
            if (monthCache.containsKey(key)) return@forEach
            viewModelScope.launch {
                calendarRepository.getMonthCalendar(month = m + 1, year = y).onSuccess { items ->
                    cacheMonth(year = y, month = m, items = items)
                }
            }
        }
    }

    private fun calendarOf(year: Int, month: Int) = Calendar.getInstance().apply {
        set(year, month, 1, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }

    companion object {
        fun buildIsoDate(year: Int, month: Int, day: Int): String =
            String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
    }
}
