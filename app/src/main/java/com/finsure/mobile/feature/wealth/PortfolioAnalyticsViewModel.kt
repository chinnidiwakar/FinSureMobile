package com.finsure.mobile.feature.wealth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.model.PortfolioAllocationDto
import com.finsure.mobile.data.model.PortfolioPerformanceDto
import com.finsure.mobile.data.model.PortfolioXrayDto
import com.finsure.mobile.data.model.TargetInputDto
import com.finsure.mobile.data.repository.InvestmentsRepository
import com.finsure.mobile.data.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PortfolioAnalyticsState(
    val period: String = "1Y",
    val performance: PortfolioPerformanceDto? = null,
    val xray: PortfolioXrayDto? = null,
    val allocation: PortfolioAllocationDto? = null,
    val isLoading: Boolean = true,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

@HiltViewModel
class PortfolioAnalyticsViewModel @Inject constructor(
    private val repository: InvestmentsRepository,
    preferences: PreferencesRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(PortfolioAnalyticsState())
    val state = _state.asStateFlow()
    val isPrivacyMasked = preferences.isPrivacyMaskedState

    init {
        refresh()
    }

    fun refresh() {
        val period = _state.value.period
        _state.update { it.copy(isLoading = it.performance == null, error = null) }
        viewModelScope.launch {
            coroutineScope {
                val perfD = async { repository.analyticsPerformance(period) }
                val xrayD = async { repository.analyticsXray() }
                val allocD = async { repository.analyticsAllocation() }
                val perf = perfD.await()
                val xray = xrayD.await()
                val alloc = allocD.await()
                if (_state.value.period != period) return@coroutineScope
                val err = perf.exceptionOrNull() ?: xray.exceptionOrNull() ?: alloc.exceptionOrNull()
                _state.update {
                    it.copy(
                        performance = perf.getOrNull() ?: it.performance,
                        xray = xray.getOrNull() ?: it.xray,
                        allocation = alloc.getOrNull() ?: it.allocation,
                        isLoading = false,
                        error = err?.userMessage(),
                    )
                }
            }
        }
    }

    fun setPeriod(period: String) {
        if (_state.value.period == period) return
        _state.update { it.copy(period = period, isLoading = true) }
        refresh()
    }

    fun saveTargets(values: Map<String, Double?>) {
        _state.update { it.copy(busy = true, error = null, message = null) }
        viewModelScope.launch {
            val targets = values.map { (bucket, pct) -> TargetInputDto(bucket = bucket, targetPct = pct) }
            repository.saveTargets(targets).fold(
                onSuccess = { alloc ->
                    _state.update {
                        it.copy(busy = false, allocation = alloc, message = "Allocation targets saved")
                    }
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, error = err.userMessage()) }
                },
            )
        }
    }
}
