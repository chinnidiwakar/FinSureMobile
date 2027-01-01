package com.finsure.mobile.feature.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.model.CalendarEventDto
import com.finsure.mobile.data.model.CalendarFeedDto
import com.finsure.mobile.data.model.PaycheckDto
import com.finsure.mobile.data.repository.BillsRepository
import com.finsure.mobile.data.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

data class BillsCalendarState(
    val month: YearMonth = YearMonth.now(),
    val events: List<CalendarEventDto> = emptyList(),
    val paychecks: List<PaycheckDto> = emptyList(),
    val feed: CalendarFeedDto? = null,
    val isLoading: Boolean = true,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
) {
    val monthKey: String get() = month.toString()
    val canGoNext: Boolean get() = month < YearMonth.now()
    val grouped: List<Pair<String, List<CalendarEventDto>>>
        get() = events.groupBy { it.date }.toList().sortedBy { it.first }
    val billTotal: Double get() = events.filter { it.type == "bill" }.sumOf { it.amount }
    val incomeTotal: Double get() = events.filter { it.type == "paycheck" }.sumOf { it.amount }
}

@HiltViewModel
class BillsCalendarViewModel @Inject constructor(
    private val repository: BillsRepository,
    preferences: PreferencesRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(BillsCalendarState())
    val state = _state.asStateFlow()
    val isPrivacyMasked = preferences.isPrivacyMaskedState

    init {
        refresh()
    }

    fun refresh() {
        val month = _state.value.month
        val from = month.atDay(1).toString()
        val to = month.atEndOfMonth().toString()
        _state.update { it.copy(isLoading = it.events.isEmpty(), error = null) }
        viewModelScope.launch {
            coroutineScope {
                val eventsD = async { repository.calendar(from, to) }
                val paychecksD = async { repository.paychecks() }
                val feedD = async { repository.calendarFeed() }
                val events = eventsD.await()
                val paychecks = paychecksD.await()
                val feed = feedD.await()
                if (_state.value.month != month) return@coroutineScope
                val error = events.exceptionOrNull() ?: paychecks.exceptionOrNull()
                _state.update {
                    it.copy(
                        events = events.getOrNull() ?: it.events,
                        paychecks = paychecks.getOrNull() ?: it.paychecks,
                        feed = feed.getOrNull() ?: it.feed,
                        isLoading = false,
                        error = error?.userMessage(),
                    )
                }
            }
        }
    }

    fun previousMonth() {
        _state.update {
            it.copy(month = it.month.minusMonths(1), events = emptyList(), isLoading = true)
        }
        refresh()
    }

    fun nextMonth() {
        if (!_state.value.canGoNext) return
        _state.update {
            it.copy(month = it.month.plusMonths(1), events = emptyList(), isLoading = true)
        }
        refresh()
    }

    fun addPaycheck(label: String, amount: Double, cadence: String, nextDate: String) {
        if (label.isBlank() || amount <= 0.0 || nextDate.isBlank()) return
        _state.update { it.copy(busy = true, error = null, message = null) }
        viewModelScope.launch {
            repository.createPaycheck(label, amount, cadence, nextDate).fold(
                onSuccess = {
                    _state.update { it.copy(busy = false, message = "Paycheck added") }
                    refresh()
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, error = err.userMessage()) }
                },
            )
        }
    }

    fun deletePaycheck(id: String) {
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            repository.deletePaycheck(id).fold(
                onSuccess = {
                    _state.update { it.copy(busy = false, message = "Paycheck removed") }
                    refresh()
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, error = err.userMessage()) }
                },
            )
        }
    }

    fun rotateFeed() {
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            repository.createCalendarFeed().fold(
                onSuccess = { feed ->
                    _state.update { it.copy(busy = false, feed = feed, message = "Calendar feed ready") }
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, error = err.userMessage()) }
                },
            )
        }
    }

    fun revokeFeed() {
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            repository.revokeCalendarFeed().fold(
                onSuccess = {
                    _state.update {
                        it.copy(busy = false, feed = CalendarFeedDto(), message = "Calendar feed revoked")
                    }
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, error = err.userMessage()) }
                },
            )
        }
    }

    fun noteMessage(text: String) = _state.update { it.copy(message = text, error = null) }
}
