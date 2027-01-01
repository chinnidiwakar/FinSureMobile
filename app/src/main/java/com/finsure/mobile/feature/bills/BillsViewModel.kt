package com.finsure.mobile.feature.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.model.BillDto
import com.finsure.mobile.data.model.BillsSummaryDto
import com.finsure.mobile.data.model.RecurringListDto
import com.finsure.mobile.data.repository.BillsRepository
import com.finsure.mobile.data.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BillsUiState(
    val summary: BillsSummaryDto? = null,
    val bills: List<BillDto> = emptyList(),
    val recurring: RecurringListDto = RecurringListDto(),
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val actionError: String? = null,
    val pendingIds: Set<String> = emptySet(),
    val isAdding: Boolean = false,
) {
    private fun rank(bill: BillDto): Int = when (bill.displayStatus) {
        "overdue" -> 0
        "due_soon" -> 1
        else -> 2
    }

    val openBills: List<BillDto>
        get() = bills.filter { it.isOpen }
            .sortedWith(compareBy({ rank(it) }, { it.dueDate }))

    val overdueBills: List<BillDto> get() = openBills.filter { it.displayStatus == "overdue" }
    val dueSoonBills: List<BillDto> get() = openBills.filter { it.displayStatus == "due_soon" }
    val upcomingBills: List<BillDto> get() = openBills.filter { it.displayStatus !in setOf("overdue", "due_soon") }
    val settledBills: List<BillDto>
        get() = bills.filter { it.isSettled }.sortedByDescending { it.updatedAt ?: it.dueDate }
}

@HiltViewModel
class BillsViewModel @Inject constructor(
    private val repository: BillsRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BillsUiState())
    val uiState: StateFlow<BillsUiState> = _uiState.asStateFlow()

    val isPrivacyMasked = preferences.isPrivacyMaskedState

    init {
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        _uiState.update {
            it.copy(
                isInitialLoading = initial && it.bills.isEmpty(),
                isRefreshing = !initial || it.bills.isNotEmpty(),
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            coroutineScope {
                val summaryD = async { repository.summary() }
                val billsD = async { repository.list() }
                val recurringD = async { repository.recurring() }

                val summary = summaryD.await()
                val bills = billsD.await()
                val recurring = recurringD.await()

                val error = summary.exceptionOrNull()
                    ?: bills.exceptionOrNull()
                    ?: recurring.exceptionOrNull()

                _uiState.update {
                    it.copy(
                        summary = summary.getOrNull() ?: it.summary,
                        bills = bills.getOrNull() ?: it.bills,
                        recurring = recurring.getOrNull() ?: it.recurring,
                        isInitialLoading = false,
                        isRefreshing = false,
                        errorMessage = error?.userMessage(),
                    )
                }
            }
        }
    }

    fun snooze(id: String, days: Int = 7) {
        val until = java.time.LocalDate.now().plusDays(days.toLong()).toString()
        _uiState.update { it.copy(pendingIds = it.pendingIds + id, actionError = null) }
        viewModelScope.launch {
            repository.snooze(id, until).fold(
                onSuccess = {
                    _uiState.update { it.copy(pendingIds = it.pendingIds - id) }
                    refresh()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(pendingIds = it.pendingIds - id, actionError = err.userMessage())
                    }
                },
            )
        }
    }

    fun setStatus(id: String, status: String) {
        optimisticStatus(id, status)
        viewModelScope.launch {
            repository.setStatus(id, status).fold(
                onSuccess = {
                    _uiState.update { it.copy(pendingIds = it.pendingIds - id) }
                    refresh()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            pendingIds = it.pendingIds - id,
                            actionError = err.userMessage(),
                        )
                    }
                    refresh()
                },
            )
        }
    }

    fun addBill(biller: String, amount: Double, dueDate: String, category: String?) {
        if (biller.isBlank() || amount <= 0.0 || dueDate.isBlank()) return
        _uiState.update { it.copy(isAdding = true, actionError = null) }
        viewModelScope.launch {
            repository.create(
                biller = biller,
                amountDue = amount,
                dueDate = dueDate,
                category = category,
                kind = when (category) {
                    "credit_card" -> "cc_statement"
                    "rent" -> "rent"
                    "subscription" -> "subscription"
                    else -> "utility"
                },
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isAdding = false) }
                    refresh()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isAdding = false, actionError = err.userMessage()) }
                },
            )
        }
    }

    fun setRecurringStatus(id: String, status: String) {
        _uiState.update { it.copy(pendingIds = it.pendingIds + id) }
        viewModelScope.launch {
            repository.setRecurringStatus(id, status).fold(
                onSuccess = {
                    _uiState.update { it.copy(pendingIds = it.pendingIds - id) }
                    refresh()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(pendingIds = it.pendingIds - id, actionError = err.userMessage())
                    }
                },
            )
        }
    }

    fun clearActionError() {
        _uiState.update { it.copy(actionError = null) }
    }

    private fun optimisticStatus(id: String, status: String) {
        _uiState.update { state ->
            state.copy(
                bills = state.bills.map { bill ->
                    if (bill.id != id) {
                        bill
                    } else {
                        bill.copy(
                            status = status,
                            displayStatus = when (status) {
                                "paid" -> "paid"
                                "dismissed" -> "dismissed"
                                "skipped" -> "skipped"
                                else -> when {
                                    bill.daysUntilDue < 0 -> "overdue"
                                    bill.daysUntilDue <= 7 -> "due_soon"
                                    else -> "upcoming"
                                }
                            },
                        )
                    }
                },
                pendingIds = state.pendingIds + id,
                actionError = null,
            )
        }
    }
}
