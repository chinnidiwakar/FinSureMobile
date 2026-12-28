package com.finsure.mobile.feature.wealth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.core.util.NetWorthTimeframe
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.InvestmentHoldingDto
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.model.PortfolioSummaryDto
import com.finsure.mobile.data.repository.InvestmentsRepository
import com.finsure.mobile.data.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class WealthUiState(
    val portfolio: PortfolioSummaryDto? = null,
    val history: List<NetWorthPointDto> = emptyList(),
    val accounts: List<HoldingDto> = emptyList(),
    val selectedType: String? = null,
    val timeframe: NetWorthTimeframe = NetWorthTimeframe.SIX_MONTHS,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
) {
    val filteredHistory: List<NetWorthPointDto>
        get() {
            val months = timeframe.months ?: return history
            val cutoff = LocalDate.now().minusMonths(months).toString()
            val sliced = history.filter { it.date >= cutoff }
            return if (sliced.size >= 2) sliced else history.takeLast(2)
        }

    val latestNetWorth: Double
        get() = filteredHistory.lastOrNull()?.let { it.netWorthOwn ?: it.netWorth }
            ?: portfolio?.totalCurrent
            ?: 0.0

    val periodDeltaAmount: Double?
        get() {
            val points = filteredHistory
            if (points.size < 2) return null
            val first = points.first().netWorthOwn ?: points.first().netWorth
            val last = points.last().netWorthOwn ?: points.last().netWorth
            return last - first
        }

    val periodDeltaPercent: Double?
        get() {
            val points = filteredHistory
            if (points.size < 2) return null
            val first = points.first().netWorthOwn ?: points.first().netWorth
            val delta = periodDeltaAmount ?: return null
            return if (kotlin.math.abs(first) > 0.01) delta / kotlin.math.abs(first) * 100.0 else null
        }

    val filteredHoldings: List<InvestmentHoldingDto>
        get() {
            val all = portfolio?.holdings.orEmpty()
            val type = selectedType ?: return all
            return all.filter { it.holdingType == type }
        }
}

@HiltViewModel
class WealthViewModel @Inject constructor(
    private val repository: InvestmentsRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WealthUiState())
    val uiState: StateFlow<WealthUiState> = _uiState.asStateFlow()

    val isPrivacyMasked = preferences.isPrivacyMaskedState

    init {
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        _uiState.update {
            it.copy(
                isInitialLoading = initial && it.portfolio == null,
                isRefreshing = !initial || it.portfolio != null,
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            coroutineScope {
                val portfolioD = async { repository.portfolio() }
                val historyD = async { repository.netWorthHistory() }
                val accountsD = async { repository.holdings(accountsOnly = true) }

                val portfolio = portfolioD.await()
                val history = historyD.await()
                val accounts = accountsD.await()

                val error = portfolio.exceptionOrNull()
                    ?: history.exceptionOrNull()
                    ?: accounts.exceptionOrNull()

                _uiState.update {
                    it.copy(
                        portfolio = portfolio.getOrNull() ?: it.portfolio,
                        history = history.getOrNull() ?: it.history,
                        accounts = accounts.getOrNull() ?: it.accounts,
                        isInitialLoading = false,
                        isRefreshing = false,
                        errorMessage = error?.userMessage(),
                    )
                }
            }
        }
    }

    fun selectType(holdingType: String?) {
        _uiState.update { it.copy(selectedType = if (it.selectedType == holdingType) null else holdingType) }
    }

    fun selectTimeframe(timeframe: NetWorthTimeframe) {
        _uiState.update { it.copy(timeframe = timeframe) }
    }
}
