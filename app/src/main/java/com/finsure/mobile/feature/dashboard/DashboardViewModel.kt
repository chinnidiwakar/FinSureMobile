package com.finsure.mobile.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.util.NetWorthTimeframe
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.repository.DashboardRepository
import com.finsure.mobile.data.repository.DashboardSnapshot
import com.finsure.mobile.data.repository.InsightsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class DashboardUiState(
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val snapshot: DashboardSnapshot? = null,
    val errorMessage: String? = null,
    val isPrivacyMasked: Boolean = false,
    val showGrossNetWorth: Boolean = false,
    val selectedTimeframe: NetWorthTimeframe = NetWorthTimeframe.THREE_MONTHS,
    val lastFetchedAtMillis: Long? = null,
    val hasPlayedEntrance: Boolean = false,
) {
    val filteredHistory: List<NetWorthPointDto>
        get() {
            val all = snapshot?.netWorthHistory ?: return emptyList()
            val months = selectedTimeframe.months ?: return all
            val cutoff = LocalDate.now().minusMonths(months).toString()
            val sliced = all.filter { it.date >= cutoff }
            return if (sliced.size >= 2) sliced else all.takeLast(2)
        }

    val periodDeltaAmount: Double?
        get() {
            val points = filteredHistory
            if (points.size < 2) return null
            val first = if (showGrossNetWorth) points.first().netWorth else (points.first().netWorthOwn ?: points.first().netWorth)
            val last = if (showGrossNetWorth) points.last().netWorth else (points.last().netWorthOwn ?: points.last().netWorth)
            return last - first
        }

    val periodDeltaPercent: Double?
        get() {
            val points = filteredHistory
            if (points.size < 2) return null
            val first = if (showGrossNetWorth) points.first().netWorth else (points.first().netWorthOwn ?: points.first().netWorth)
            val delta = periodDeltaAmount ?: return null
            return if (kotlin.math.abs(first) > 0.01) (delta / kotlin.math.abs(first)) * 100.0 else null
        }
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val dashboardRepository: DashboardRepository,
    private val insightsRepository: InsightsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DashboardUiState(isPrivacyMasked = dashboardRepository.isPrivacyMaskedState.value),
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            dashboardRepository.isPrivacyMaskedState.collect { masked ->
                _uiState.update { it.copy(isPrivacyMasked = masked) }
            }
        }
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        _uiState.update {
            if (initial && it.snapshot == null) {
                it.copy(isInitialLoading = true, errorMessage = null)
            } else {
                it.copy(isRefreshing = true, errorMessage = null)
            }
        }
        viewModelScope.launch {
            val snapshot = try {
                dashboardRepository.fetchDashboardSnapshot()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                // Never let an unexpected refresh failure take the process down —
                // surface it in the inline error banner instead.
                _uiState.update {
                    it.copy(
                        isInitialLoading = false,
                        isRefreshing = false,
                        errorMessage = t.message?.takeIf { msg -> msg.isNotBlank() }
                            ?: "Couldn't refresh the dashboard.",
                    )
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    snapshot = snapshot,
                    errorMessage = if (snapshot.sectionErrors.isEmpty()) {
                        null
                    } else {
                        "Some data couldn't load · ${snapshot.sectionErrors.first()}"
                    },
                    lastFetchedAtMillis = System.currentTimeMillis(),
                )
            }
        }
    }

    fun togglePrivacyMask() {
        val next = !dashboardRepository.isPrivacyMaskedState.value
        viewModelScope.launch {
            dashboardRepository.setPrivacyMasked(next)
        }
    }

    fun toggleGrossNetWorth() {
        _uiState.update { it.copy(showGrossNetWorth = !it.showGrossNetWorth) }
    }

    fun selectTimeframe(timeframe: NetWorthTimeframe) {
        _uiState.update { it.copy(selectedTimeframe = timeframe) }
    }

    fun markEntrancePlayed() {
        if (!_uiState.value.hasPlayedEntrance) {
            _uiState.update { it.copy(hasPlayedEntrance = true) }
        }
    }

    fun acknowledgeInsight(id: String) {
        viewModelScope.launch {
            insightsRepository.acknowledge(id).onSuccess {
                val snapshot = _uiState.value.snapshot ?: return@onSuccess
                _uiState.update {
                    it.copy(snapshot = snapshot.copy(insights = snapshot.insights.filter { insight -> insight.id != id }))
                }
            }
        }
    }
}
