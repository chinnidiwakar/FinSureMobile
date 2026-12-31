package com.finsure.mobile.feature.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.HoldingUpdateRequest
import com.finsure.mobile.data.model.LoanDto
import com.finsure.mobile.data.model.LoansSummaryDto
import com.finsure.mobile.data.model.SparklinePointDto
import com.finsure.mobile.data.repository.HoldingsRepository
import com.finsure.mobile.data.repository.PreferencesRepository
import com.finsure.mobile.data.repository.TransactionsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs
import javax.inject.Inject

private val GROUP_ORDER = listOf(
    "Bank", "Cards", "Wallets", "Fixed Deposits", "Retirement & Gold", "Investments",
    "Property", "Vehicles", "Crypto", "Other Assets", "Other Debts", "Other",
)

data class AccountsUiState(
    val holdings: List<HoldingDto> = emptyList(),
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val actionError: String? = null,
    val notice: String? = null,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val loans: List<LoanDto> = emptyList(),
    val sparklines: Map<String, List<SparklinePointDto>> = emptyMap(),
) {
    val groups: List<Pair<String, List<HoldingDto>>>
        get() = GROUP_ORDER.mapNotNull { group ->
            holdings.filter { it.accountGroup == group }
                .takeIf { it.isNotEmpty() }
                ?.let { group to it }
        }

    fun find(id: String?): HoldingDto? = holdings.firstOrNull { it.id == id }
}

@HiltViewModel
class AccountsViewModel @Inject constructor(
    private val repository: HoldingsRepository,
    private val preferences: PreferencesRepository,
    private val transactionsRepository: TransactionsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccountsUiState())
    val uiState: StateFlow<AccountsUiState> = _uiState.asStateFlow()

    val isPrivacyMasked = preferences.isPrivacyMaskedState

    init {
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        _uiState.update {
            it.copy(
                isInitialLoading = initial && it.holdings.isEmpty(),
                isRefreshing = !initial || it.holdings.isNotEmpty(),
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            coroutineScope {
                val holdingsD = async { repository.list() }
                val loansD = async { repository.loans() }
                val sparksD = async { repository.sparklines() }
                val holdingsResult = holdingsD.await()
                val loansResult = loansD.await()
                val sparksResult = sparksD.await()
                holdingsResult.fold(
                    onSuccess = { holdings ->
                        _uiState.update {
                            it.copy(
                                holdings = holdings.sortedWith(
                                    compareBy({ GROUP_ORDER.indexOf(it.accountGroup) }, { it.nickname.lowercase() }),
                                ),
                                loans = loansResult.getOrDefault(LoansSummaryDto()).loans,
                                sparklines = sparksResult.getOrDefault(emptyMap()),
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

    fun create(form: HoldingFormState, onSuccess: () -> Unit) {
        form.validate()?.let { message ->
            _uiState.update { it.copy(actionError = message) }
            return
        }
        _uiState.update { it.copy(isSaving = true, actionError = null) }
        viewModelScope.launch {
            val request = form.toCreateRequest()
            repository.create(
                holdingType = request.holdingType,
                nickname = request.nickname,
                institution = request.institution,
                isAsset = request.isAsset,
                metadata = request.metadata,
                currency = request.currency,
            ).fold(
                onSuccess = { created ->
                    val balance = form.balanceValue()
                    val valuation = balance?.let {
                        repository.addValuation(created.id, it, LocalDate.now().toString())
                    }
                    if (valuation?.isFailure == true) {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                actionError = "Account created, but its starting balance couldn't be saved: " +
                                    (valuation.exceptionOrNull()?.userMessage() ?: "Unknown error"),
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                notice = created.reconciled?.takeIf { count -> count > 0 }?.let { count ->
                                    "Recovered $count transaction${if (count == 1) "" else "s"} that were waiting on this account."
                                },
                            )
                        }
                    }
                    refresh()
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, actionError = err.userMessage()) }
                },
            )
        }
    }

    fun update(original: HoldingDto, form: HoldingFormState, onSuccess: () -> Unit) {
        form.validate()?.let { message ->
            _uiState.update { it.copy(actionError = message) }
            return
        }
        _uiState.update { it.copy(isSaving = true, actionError = null) }
        viewModelScope.launch {
            val request: HoldingUpdateRequest = form.toUpdateRequest(original)
            repository.update(
                id = original.id,
                nickname = request.nickname ?: original.nickname,
                institution = request.institution,
                isActive = request.isActive ?: original.isActive,
                metadata = request.metadata ?: original.metadata
                    ?: kotlinx.serialization.json.JsonObject(emptyMap()),
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false) }
                    refresh()
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, actionError = err.userMessage()) }
                },
            )
        }
    }

    fun updateBalance(
        id: String,
        valueText: String,
        asOfDate: String,
        logDifference: Boolean = false,
        onSuccess: () -> Unit,
    ) {
        val value = valueText.trim().toDoubleOrNull()
        if (value == null || value < 0.0) {
            _uiState.update { it.copy(actionError = "Enter a valid balance") }
            return
        }
        val asOf = asOfDate.trim().takeIf { it.isNotEmpty() }
        if (asOf != null && runCatching { LocalDate.parse(asOf) }.isFailure) {
            _uiState.update { it.copy(actionError = "Date must be YYYY-MM-DD") }
            return
        }
        val holding = _uiState.value.find(id) ?: return
        _uiState.update { it.copy(isSaving = true, actionError = null) }
        viewModelScope.launch {
            val outcome = reconcileWalletBalance(
                transactions = transactionsRepository,
                holdings = repository,
                accountId = id,
                currentBalance = holding.balance,
                enteredBalance = value,
                asOfDate = asOf ?: LocalDate.now().toString(),
                logDifference = logDifference,
                latestBalanceDate = holding.balanceAsOf,
            )
            val logged = outcome.loggedDelta
            _uiState.update {
                it.copy(
                    isSaving = false,
                    notice = logged?.let { delta ->
                        "Recorded ${CurrencyFormatter.formatInr(abs(delta))} as " +
                            if (delta < 0) "unlogged spend." else "unlogged income."
                    },
                    // A failed log must not look like a lost balance: say both things.
                    actionError = outcome.logError ?: outcome.saveError,
                )
            }
            refresh()
            if (outcome.saveError == null) onSuccess()
        }
    }

    fun autoValue(id: String, onSuccess: () -> Unit) {
        _uiState.update { it.copy(isSaving = true, actionError = null) }
        viewModelScope.launch {
            repository.autoValue(id).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false) }
                    refresh()
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, actionError = err.userMessage()) }
                },
            )
        }
    }

    fun setActive(id: String, active: Boolean) {
        _uiState.update { it.copy(actionError = null) }
        viewModelScope.launch {
            val holding = _uiState.value.find(id) ?: return@launch
            repository.update(
                id = id,
                nickname = holding.nickname,
                institution = holding.institution,
                isActive = active,
                metadata = holding.metadata ?: kotlinx.serialization.json.JsonObject(emptyMap()),
            ).fold(
                onSuccess = { refresh() },
                onFailure = { err -> _uiState.update { it.copy(actionError = err.userMessage()) } },
            )
        }
    }

    fun delete(id: String, onSuccess: () -> Unit) {
        _uiState.update { it.copy(isDeleting = true, actionError = null) }
        viewModelScope.launch {
            repository.delete(id).fold(
                onSuccess = {
                    _uiState.update { it.copy(isDeleting = false) }
                    refresh()
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isDeleting = false, actionError = err.userMessage()) }
                },
            )
        }
    }

    fun clearActionError() {
        _uiState.update { it.copy(actionError = null, notice = null) }
    }
}
