package com.finsure.mobile.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.repository.AuthRepository
import com.finsure.mobile.data.repository.DashboardRepository
import com.finsure.mobile.data.repository.DashboardSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class NetWorthTimeframe(val label: String, val months: Long?) {
    ONE_MONTH("1M", 1),
    THREE_MONTHS("3M", 3),
    SIX_MONTHS("6M", 6),
    ONE_YEAR("1Y", 12),
    ALL("ALL", null),
}

data class DashboardUiState(
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val snapshot: DashboardSnapshot? = null,
    val errorMessage: String? = null,
    val isPrivacyMasked: Boolean = false,
    val showGrossNetWorth: Boolean = false,
    val selectedTimeframe: NetWorthTimeframe = NetWorthTimeframe.THREE_MONTHS,
    val userName: String = "",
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
            val pts = filteredHistory
            if (pts.size < 2) return null
            val first = if (showGrossNetWorth) pts.first().netWorth else (pts.first().netWorthOwn ?: pts.first().netWorth)
            val last = if (showGrossNetWorth) pts.last().netWorth else (pts.last().netWorthOwn ?: pts.last().netWorth)
            return last - first
        }

    val periodDeltaPercent: Double?
        get() {
            val pts = filteredHistory
            if (pts.size < 2) return null
            val first = if (showGrossNetWorth) pts.first().netWorth else (pts.first().netWorthOwn ?: pts.first().netWorth)
            val delta = periodDeltaAmount ?: return null
            return if (kotlin.math.abs(first) > 0.01) (delta / kotlin.math.abs(first)) * 100.0 else null
        }
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val dashboardRepository: DashboardRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            dashboardRepository.isPrivacyMaskedFlow.collect { masked ->
                _uiState.update { it.copy(isPrivacyMasked = masked) }
            }
        }
        viewModelScope.launch {
            val me = authRepository.checkExistingSession()
            if (me != null) {
                _uiState.update { it.copy(userName = me.name) }
            }
        }
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                if (initial && it.snapshot == null) {
                    it.copy(isInitialLoading = true, errorMessage = null)
                } else {
                    it.copy(isRefreshing = true, errorMessage = null)
                }
            }
            val result = dashboardRepository.fetchDashboardSnapshot()
            result.fold(
                onSuccess = { snap ->
                    _uiState.update {
                        it.copy(
                            isInitialLoading = false,
                            isRefreshing = false,
                            snapshot = snap,
                            errorMessage = null,
                            lastFetchedAtMillis = System.currentTimeMillis(),
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isInitialLoading = false,
                            isRefreshing = false,
                            errorMessage = err.localizedMessage ?: "Couldn't refresh dashboard",
                        )
                    }
                },
            )
        }
    }

    fun togglePrivacyMask() {
        val next = !_uiState.value.isPrivacyMasked
        viewModelScope.launch {
            dashboardRepository.setPrivacyMasked(next)
        }
    }

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch {
            dashboardRepository.setDarkTheme(isDark)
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

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onLoggedOut()
        }
    }
}
