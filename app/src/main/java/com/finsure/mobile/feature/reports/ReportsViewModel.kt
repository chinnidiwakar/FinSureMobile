package com.finsure.mobile.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.model.MonteCarloRequestDto
import com.finsure.mobile.data.model.MonteCarloResponseDto
import com.finsure.mobile.data.model.RetirementPlanDto
import com.finsure.mobile.data.model.SpendSummaryDto
import com.finsure.mobile.data.repository.PreferencesRepository
import com.finsure.mobile.data.repository.ReportsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

enum class ReportsSection { CASH_FLOW, MONTE_CARLO }

data class ReportsUiState(
    val section: ReportsSection = ReportsSection.CASH_FLOW,
    val month: YearMonth = YearMonth.now(),
    val summary: SpendSummaryDto? = null,
    val isSummaryLoading: Boolean = true,
    val isSummaryRefreshing: Boolean = false,
    val summaryError: String? = null,
    val plan: RetirementPlanDto? = null,
    val planLoaded: Boolean = false,
    val isPlanLoading: Boolean = false,
    val planError: String? = null,
    val form: MonteCarloForm = MonteCarloForm(),
    val result: MonteCarloResponseDto? = null,
    val isSimulating: Boolean = false,
    val resultError: String? = null,
    val isSavingPlan: Boolean = false,
    val formMessage: String? = null,
    val formError: String? = null,
    val isFetchingNetWorth: Boolean = false,
    val netWorthRequestId: Int = 0,
    val netWorthValue: Double? = null,
) {
    val monthKey: String get() = month.toString()
    val canGoNext: Boolean get() = month < YearMonth.now()
}

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val repository: ReportsRepository,
    preferences: PreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState = _uiState.asStateFlow()
    val isPrivacyMasked = preferences.isPrivacyMaskedState

    private var summaryJob: Job? = null
    private var planJob: Job? = null
    private var simulationJob: Job? = null
    private var netWorthJob: Job? = null

    init {
        refreshSummary(initial = true)
    }

    fun selectSection(section: ReportsSection) {
        if (_uiState.value.section == section) return
        _uiState.update {
            it.copy(
                section = section,
                formMessage = null,
                formError = null,
                resultError = null,
            )
        }
        if (section == ReportsSection.MONTE_CARLO &&
            !_uiState.value.planLoaded &&
            !_uiState.value.isPlanLoading
        ) {
            loadPlanAndRun()
        }
    }

    fun refresh() {
        if (_uiState.value.section == ReportsSection.CASH_FLOW) {
            refreshSummary(initial = _uiState.value.summary == null)
        } else if (!_uiState.value.planLoaded) {
            loadPlanAndRun()
        } else {
            runSimulation(_uiState.value.form)
        }
    }

    fun refreshSummary(initial: Boolean = false) {
        val monthKey = _uiState.value.monthKey
        summaryJob?.cancel()
        _uiState.update {
            it.copy(
                isSummaryLoading = initial && it.summary == null,
                isSummaryRefreshing = !initial || it.summary != null,
                summaryError = null,
            )
        }
        summaryJob = viewModelScope.launch {
            val result = repository.spendSummary(monthKey)
            if (_uiState.value.monthKey != monthKey) return@launch
            result.fold(
                onSuccess = { summary ->
                    _uiState.update {
                        it.copy(
                            summary = summary,
                            isSummaryLoading = false,
                            isSummaryRefreshing = false,
                            summaryError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSummaryLoading = false,
                            isSummaryRefreshing = false,
                            summaryError = err.userMessage(),
                        )
                    }
                },
            )
        }
    }

    private fun switchMonth(next: YearMonth) {
        summaryJob?.cancel()
        _uiState.update {
            it.copy(
                month = next,
                summary = null,
                isSummaryLoading = true,
                isSummaryRefreshing = false,
                summaryError = null,
            )
        }
        refreshSummary(initial = true)
    }

    fun previousMonth() {
        switchMonth(_uiState.value.month.minusMonths(1))
    }

    fun nextMonth() {
        if (!_uiState.value.canGoNext) return
        switchMonth(_uiState.value.month.plusMonths(1))
    }

    fun loadPlanAndRun() {
        planJob?.cancel()
        _uiState.update { it.copy(isPlanLoading = true, planError = null) }
        planJob = viewModelScope.launch {
            val result = repository.retirementPlan()
            result.fold(
                onSuccess = { projection ->
                    val form = formFromPlan(projection.plan)
                    _uiState.update {
                        it.copy(
                            plan = projection.plan,
                            planLoaded = true,
                            isPlanLoading = false,
                            planError = null,
                            form = form,
                        )
                    }
                    runSimulation(form)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isPlanLoading = false,
                            planError = err.userMessage(),
                        )
                    }
                },
            )
        }
    }

    fun runSimulation(form: MonteCarloForm) {
        simulationJob?.cancel()
        _uiState.update {
            it.copy(
                form = form,
                isSimulating = true,
                resultError = null,
                formMessage = null,
                formError = null,
            )
        }
        simulationJob = viewModelScope.launch {
            val request = MonteCarloRequestDto(
                plan = form.toPlanDto(),
                simulations = form.simulations,
                seed = DEFAULT_MONTE_CARLO_SEED,
            )
            val result = repository.monteCarlo(request)
            result.fold(
                onSuccess = { response ->
                    _uiState.update { current ->
                        if (current.form == form) {
                            current.copy(result = response, isSimulating = false, resultError = null)
                        } else {
                            current.copy(isSimulating = false)
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isSimulating = false, resultError = err.userMessage())
                    }
                },
            )
        }
    }

    fun saveAssumptions(form: MonteCarloForm) {
        _uiState.update {
            it.copy(
                form = form,
                isSavingPlan = true,
                formMessage = null,
                formError = null,
            )
        }
        viewModelScope.launch {
            val result = repository.saveRetirementPlan(form.toPlanDto())
            result.fold(
                onSuccess = { projection ->
                    _uiState.update {
                        it.copy(
                            plan = projection.plan,
                            planLoaded = true,
                            isSavingPlan = false,
                            form = formFromPlan(projection.plan, form.simulations),
                            formMessage = "Assumptions saved",
                            formError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSavingPlan = false,
                            formError = err.userMessage(),
                        )
                    }
                },
            )
        }
    }

    fun useCurrentNetWorth() {
        if (_uiState.value.isFetchingNetWorth) return
        netWorthJob?.cancel()
        _uiState.update { it.copy(isFetchingNetWorth = true, formError = null) }
        netWorthJob = viewModelScope.launch {
            val result = repository.dashboardSummary()
            result.fold(
                onSuccess = { summary ->
                    _uiState.update {
                        it.copy(
                            isFetchingNetWorth = false,
                            netWorthRequestId = it.netWorthRequestId + 1,
                            netWorthValue = summary.netWorth.coerceAtLeast(0.0),
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isFetchingNetWorth = false,
                            formError = err.userMessage(),
                        )
                    }
                },
            )
        }
    }
}
