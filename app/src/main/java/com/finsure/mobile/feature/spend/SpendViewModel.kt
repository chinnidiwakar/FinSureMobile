package com.finsure.mobile.feature.spend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.model.CashflowSummaryDto
import com.finsure.mobile.data.model.SpendSummaryDto
import com.finsure.mobile.data.model.SpendingVsNormalDto
import com.finsure.mobile.data.model.TransactionDto
import com.finsure.mobile.data.repository.PreferencesRepository
import com.finsure.mobile.data.repository.SpendRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

sealed interface DrilldownTarget {
    val title: String
    data class Category(val name: String) : DrilldownTarget {
        override val title: String get() = name
    }
    data object Review : DrilldownTarget {
        override val title: String get() = "Needs review"
    }
}

data class DrilldownState(
    val target: DrilldownTarget,
    val items: List<TransactionDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
) {
    val hasMore: Boolean get() = items.size < total
}

data class SpendUiState(
    val month: YearMonth = YearMonth.now(),
    val summary: SpendSummaryDto? = null,
    val cashflow: CashflowSummaryDto? = null,
    val vsNormal: SpendingVsNormalDto? = null,
    val biggestExpenses: List<TransactionDto> = emptyList(),
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val isIncomeView: Boolean = false,
    val drilldown: DrilldownState? = null,
) {
    val monthKey: String get() = month.toString()
    val canGoNext: Boolean get() = month < YearMonth.now()
    val visibleCategories
        get() = if (isIncomeView) summary?.incomeCategories.orEmpty() else summary?.categories.orEmpty()
}

@HiltViewModel
class SpendViewModel @Inject constructor(
    private val repository: SpendRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {

    private companion object {
        const val PAGE_SIZE = 50
    }

    private val _uiState = MutableStateFlow(SpendUiState())
    val uiState: StateFlow<SpendUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null
    private var drilldownJob: Job? = null

    val isPrivacyMasked = preferences.isPrivacyMaskedState

    init {
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        val monthKey = _uiState.value.monthKey
        refreshJob?.cancel()
        _uiState.update {
            it.copy(
                isInitialLoading = initial && it.summary == null,
                isRefreshing = !initial || it.summary != null,
                errorMessage = null,
            )
        }
        refreshJob = viewModelScope.launch {
            coroutineScope {
                val summaryD = async { repository.summary(monthKey) }
                val cashflowD = async { repository.cashflow(monthKey) }
                val vsNormalD = async { repository.vsNormal(monthKey) }
                val biggestD = async { repository.biggestExpenses(monthKey) }
                val summary = summaryD.await()
                val cashflow = cashflowD.await()
                val vsNormal = vsNormalD.await()
                val biggest = biggestD.await()

                // A previous month's response must never overwrite the month the
                // user is currently viewing.
                if (_uiState.value.monthKey != monthKey) return@coroutineScope

                summary.fold(
                    onSuccess = { data ->
                        _uiState.update {
                            it.copy(
                                summary = data,
                                cashflow = cashflow.getOrNull(),
                                vsNormal = vsNormal.getOrNull(),
                                biggestExpenses = biggest.getOrNull()?.items.orEmpty(),
                                isInitialLoading = false,
                                isRefreshing = false,
                                errorMessage = null,
                            )
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                isInitialLoading = false,
                                isRefreshing = false,
                                errorMessage = err.userMessage(),
                            )
                        }
                    },
                )
            }
        }
    }

    private fun switchMonth(next: YearMonth) {
        refreshJob?.cancel()
        drilldownJob?.cancel()
        _uiState.update {
            it.copy(
                month = next,
                summary = null,
                cashflow = null,
                vsNormal = null,
                biggestExpenses = emptyList(),
                drilldown = null,
                isInitialLoading = true,
                isRefreshing = false,
                errorMessage = null,
            )
        }
        refresh(initial = true)
    }

    fun previousMonth() {
        switchMonth(_uiState.value.month.minusMonths(1))
    }

    fun nextMonth() {
        if (!_uiState.value.canGoNext) return
        switchMonth(_uiState.value.month.plusMonths(1))
    }

    fun setIncomeView(income: Boolean) {
        _uiState.update { it.copy(isIncomeView = income) }
    }

    fun openDrilldown(target: DrilldownTarget) {
        drilldownJob?.cancel()
        _uiState.update { it.copy(drilldown = DrilldownState(target = target)) }
        loadDrilldownPage(page = 1, replace = true)
    }

    fun closeDrilldown() {
        drilldownJob?.cancel()
        _uiState.update { it.copy(drilldown = null) }
    }

    fun retryDrilldown() {
        val target = _uiState.value.drilldown?.target ?: return
        drilldownJob?.cancel()
        _uiState.update { it.copy(drilldown = DrilldownState(target = target)) }
        loadDrilldownPage(page = 1, replace = true)
    }

    fun loadMoreDrilldown() {
        val drilldown = _uiState.value.drilldown ?: return
        if (drilldown.isLoadingMore || drilldown.isLoading || !drilldown.hasMore) return
        loadDrilldownPage(page = drilldown.page + 1, replace = false)
    }

    private fun loadDrilldownPage(page: Int, replace: Boolean) {
        val state = _uiState.value
        val target = state.drilldown?.target ?: return
        val monthKey = state.monthKey
        _uiState.update {
            it.copy(
                drilldown = it.drilldown?.copy(
                    isLoading = replace,
                    isLoadingMore = !replace,
                    errorMessage = null,
                ),
            )
        }
        drilldownJob?.cancel()
        drilldownJob = viewModelScope.launch {
            val result = repository.transactions(
                month = monthKey,
                category = (target as? DrilldownTarget.Category)?.name,
                review = if (target is DrilldownTarget.Review) true else null,
                sort = "date",
                page = page,
                pageSize = PAGE_SIZE,
            )
            result.fold(
                onSuccess = { data ->
                    _uiState.update { current ->
                        val existing = current.drilldown ?: return@update current
                        if (current.monthKey != monthKey || existing.target != target) {
                            return@update current
                        }
                        val merged = if (replace) data.items else (existing.items + data.items).distinctBy { it.id }
                        current.copy(
                            drilldown = existing.copy(
                                items = merged,
                                total = data.total,
                                page = data.page,
                                isLoading = false,
                                isLoadingMore = false,
                                errorMessage = null,
                            ),
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { current ->
                        val existing = current.drilldown ?: return@update current
                        if (current.monthKey != monthKey || existing.target != target) {
                            return@update current
                        }
                        current.copy(
                            drilldown = existing.copy(
                                isLoading = false,
                                isLoadingMore = false,
                                errorMessage = err.userMessage(),
                            ),
                        )
                    }
                },
            )
        }
    }
}
