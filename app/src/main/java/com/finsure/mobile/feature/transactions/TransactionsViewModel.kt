package com.finsure.mobile.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.model.DuplicatePairDto
import com.finsure.mobile.data.model.TransactionDto
import com.finsure.mobile.data.repository.CategoriesRepository
import com.finsure.mobile.data.repository.PreferencesRepository
import com.finsure.mobile.data.repository.SmsIngestRepository
import com.finsure.mobile.data.repository.TransactionsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class TransactionPeriod(val label: String) {
    ALL("All"),
    THIS_MONTH("This month"),
    LAST_MONTH("Last month"),
    THREE_MONTHS("3M"),
    SIX_MONTHS("6M"),
    THIS_YEAR("This year");

    fun range(today: LocalDate = LocalDate.now()): Pair<String?, String?> = when (this) {
        ALL -> null to null
        THIS_MONTH -> today.withDayOfMonth(1).toString() to today.toString()
        LAST_MONTH -> {
            val last = today.minusMonths(1)
            last.withDayOfMonth(1).toString() to last.withDayOfMonth(last.lengthOfMonth()).toString()
        }
        THREE_MONTHS -> today.minusMonths(3).toString() to today.toString()
        SIX_MONTHS -> today.minusMonths(6).toString() to today.toString()
        THIS_YEAR -> today.withDayOfYear(1).toString() to today.toString()
    }
}

data class TransactionsUiState(
    val search: String = "",
    val period: TransactionPeriod = TransactionPeriod.ALL,
    val needsReviewOnly: Boolean = false,
    val txnType: String = "",
    val merchant: String = "",
    val category: String = "",
    val amountMin: String = "",
    val amountMax: String = "",
    val customFrom: String = "",
    val customTo: String = "",
    val tagId: String = "",
    val tags: List<com.finsure.mobile.data.model.TagDto> = emptyList(),
    val detailTags: List<com.finsure.mobile.data.model.TagDto> = emptyList(),
    val detailAttachments: List<com.finsure.mobile.data.model.AttachmentDto> = emptyList(),
    val items: List<TransactionDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val actionError: String? = null,
    val savingTxnId: String? = null,
    val usedCategories: List<String> = emptyList(),
    val standardCategories: List<String> = emptyList(),
    val duplicates: List<DuplicatePairDto> = emptyList(),
) {
    val hasMore: Boolean get() = items.size < total
    val grouped: List<Pair<String, List<TransactionDto>>>
        get() = items.groupBy { it.txnDate }.toList().sortedByDescending { it.first }
    val allCategories: List<String>
        get() = (usedCategories + standardCategories).distinct()
}

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val repository: TransactionsRepository,
    private val categoriesRepository: CategoriesRepository,
    private val preferences: PreferencesRepository,
    private val smsIngest: SmsIngestRepository,
) : ViewModel() {

    private companion object {
        const val PAGE_SIZE = 50
    }

    private val _uiState = MutableStateFlow(TransactionsUiState())
    val uiState: StateFlow<TransactionsUiState> = _uiState.asStateFlow()

    val isPrivacyMasked = preferences.isPrivacyMaskedState

    private var refreshJob: Job? = null
    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        loadCategories()
        refresh(initial = true)
    }

    private fun loadCategories() {
        viewModelScope.launch {
            val used = categoriesRepository.used().getOrDefault(emptyList())
            val custom = categoriesRepository.custom().getOrDefault(emptyList())
            val standard = categoriesRepository.standard().getOrDefault(emptyList())
            val tags = repository.tags().getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    usedCategories = (used + custom).distinct(),
                    standardCategories = standard,
                    tags = tags,
                )
            }
        }
    }

    fun onSearchChange(value: String) {
        _uiState.update { it.copy(search = value) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            refresh()
        }
    }

    fun onClearSearch() {
        if (_uiState.value.search.isBlank()) return
        _uiState.update { it.copy(search = "") }
        searchJob?.cancel()
        refresh()
    }

    fun selectPeriod(period: TransactionPeriod) {
        if (_uiState.value.period == period) return
        _uiState.update { it.copy(period = period) }
        refresh()
    }

    fun toggleNeedsReview() {
        _uiState.update { it.copy(needsReviewOnly = !it.needsReviewOnly) }
        refresh()
    }

    fun setTxnType(value: String) {
        _uiState.update { it.copy(txnType = if (it.txnType == value) "" else value) }
        refresh()
    }

    fun setMerchant(value: String) {
        _uiState.update { it.copy(merchant = value) }
        refresh()
    }

    fun setCategory(value: String) {
        _uiState.update { it.copy(category = if (it.category == value) "" else value) }
        refresh()
    }

    fun setAmountMin(value: String) {
        _uiState.update { it.copy(amountMin = value) }
        refresh()
    }

    fun setAmountMax(value: String) {
        _uiState.update { it.copy(amountMax = value) }
        refresh()
    }

    fun setCustomFrom(value: String) {
        _uiState.update { it.copy(customFrom = value) }
        refresh()
    }

    fun setCustomTo(value: String) {
        _uiState.update { it.copy(customTo = value) }
        refresh()
    }

    fun setTagId(value: String) {
        _uiState.update { it.copy(tagId = if (it.tagId == value) "" else value) }
        refresh()
    }

    fun loadDetailExtras(txnId: String) {
        viewModelScope.launch {
            val tags = repository.transactionTags(txnId).getOrDefault(emptyList())
            val attachments = repository.attachments(txnId).getOrDefault(emptyList())
            _uiState.update { it.copy(detailTags = tags, detailAttachments = attachments) }
        }
    }

    private fun dateRange(state: TransactionsUiState): Pair<String?, String?> {
        if (state.customFrom.isNotBlank() || state.customTo.isNotBlank()) {
            return state.customFrom.takeIf { it.isNotBlank() } to state.customTo.takeIf { it.isNotBlank() }
        }
        return state.period.range()
    }

    fun refresh(initial: Boolean = false) {
        refreshJob?.cancel()
        loadMoreJob?.cancel()
        val snapshot = _uiState.value
        _uiState.update {
            it.copy(
                isInitialLoading = initial && it.items.isEmpty(),
                isRefreshing = !initial || it.items.isNotEmpty(),
                isLoadingMore = false,
                errorMessage = null,
            )
        }
        refreshJob = viewModelScope.launch {
            val range = dateRange(snapshot)
            val result = repository.list(
                page = 1,
                pageSize = PAGE_SIZE,
                search = snapshot.search,
                fromDate = range.first,
                toDate = range.second,
                needsReview = snapshot.needsReviewOnly,
                txnType = snapshot.txnType,
                merchant = snapshot.merchant,
                category = snapshot.category,
                amountMin = snapshot.amountMin,
                amountMax = snapshot.amountMax,
                tagId = snapshot.tagId,
            )
            result.fold(
                onSuccess = { page ->
                    _uiState.update {
                        it.copy(
                            items = page.items,
                            total = page.total,
                            page = page.page,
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

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoadingMore || state.isInitialLoading || !state.hasMore) return
        val nextPage = state.page + 1
        _uiState.update { it.copy(isLoadingMore = true) }
        loadMoreJob = viewModelScope.launch {
            val range = dateRange(state)
            repository.list(
                page = nextPage,
                pageSize = PAGE_SIZE,
                search = state.search,
                fromDate = range.first,
                toDate = range.second,
                needsReview = state.needsReviewOnly,
                txnType = state.txnType,
                merchant = state.merchant,
                category = state.category,
                amountMin = state.amountMin,
                amountMax = state.amountMax,
                tagId = state.tagId,
            ).fold(
                onSuccess = { page ->
                    _uiState.update {
                        it.copy(
                            items = (it.items + page.items).distinctBy { txn -> txn.id },
                            total = page.total,
                            page = page.page,
                            isLoadingMore = false,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoadingMore = false, actionError = err.userMessage())
                    }
                },
            )
        }
    }

    fun setCategory(id: String, category: String) {
        val previous = _uiState.value.items.firstOrNull { it.id == id }?.userCategory
        _uiState.update { state ->
            state.copy(
                items = state.items.map { if (it.id == id) it.copy(userCategory = category) else it },
                savingTxnId = id,
                actionError = null,
            )
        }
        viewModelScope.launch {
            repository.updateCategory(id, category).fold(
                onSuccess = { updated ->
                    _uiState.update { state ->
                        state.copy(
                            items = state.items.map { if (it.id == id) updated else it },
                            savingTxnId = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            items = state.items.map {
                                if (it.id == id) it.copy(userCategory = previous) else it
                            },
                            savingTxnId = null,
                            actionError = err.userMessage(),
                        )
                    }
                },
            )
        }
    }

    fun setNotes(id: String, notes: String?) {
        val previous = _uiState.value.items.firstOrNull { it.id == id }?.notes
        _uiState.update { state ->
            state.copy(
                items = state.items.map { if (it.id == id) it.copy(notes = notes) else it },
                savingTxnId = id,
                actionError = null,
            )
        }
        viewModelScope.launch {
            repository.updateNotes(id, notes).fold(
                onSuccess = { updated ->
                    _uiState.update { state ->
                        state.copy(
                            items = state.items.map { if (it.id == id) updated else it },
                            savingTxnId = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            items = state.items.map {
                                if (it.id == id) it.copy(notes = previous) else it
                            },
                            savingTxnId = null,
                            actionError = err.userMessage(),
                        )
                    }
                },
            )
        }
    }

    fun deleteManual(id: String) {
        _uiState.update { it.copy(savingTxnId = id, actionError = null) }
        viewModelScope.launch {
            repository.delete(id).fold(
                onSuccess = {
                    // Deleting a transfer leg deletes its pair too, so reload rather
                    // than guessing how many rows left the list.
                    _uiState.update { it.copy(savingTxnId = null) }
                    refresh()
                },
                onFailure = { err ->
                    _uiState.update { s -> s.copy(savingTxnId = null, actionError = err.userMessage()) }
                },
            )
        }
    }

    fun retryEvent(id: String, eventId: String) {
        val previous = _uiState.value.items.firstOrNull { it.id == id }?.retryEventId
        _uiState.update { s ->
            s.copy(
                items = s.items.map { if (it.id == id) it.copy(retryEventId = null) else it },
                savingTxnId = id,
                actionError = null,
            )
        }
        viewModelScope.launch {
            smsIngest.retryEvent(eventId).fold(
                onSuccess = { _uiState.update { it.copy(savingTxnId = null) }; refresh() },
                onFailure = { err ->
                    _uiState.update { s ->
                        s.copy(
                            items = s.items.map { if (it.id == id) it.copy(retryEventId = previous) else it },
                            savingTxnId = null,
                            actionError = err.userMessage(),
                        )
                    }
                },
            )
        }
    }

    fun clearActionError() {
        _uiState.update { it.copy(actionError = null) }
    }

    fun loadDuplicates() {
        viewModelScope.launch {
            repository.duplicates().onSuccess { pairs ->
                _uiState.update { it.copy(duplicates = pairs) }
            }
        }
    }

    fun mergeDuplicate(keepId: String, dropId: String) {
        viewModelScope.launch {
            repository.mergeDuplicate(keepId, dropId).fold(
                onSuccess = {
                    loadDuplicates()
                    refresh()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(actionError = err.userMessage()) }
                },
            )
        }
    }

    fun dismissDuplicate(aId: String, bId: String) {
        viewModelScope.launch {
            repository.dismissDuplicate(aId, bId).fold(
                onSuccess = { loadDuplicates() },
                onFailure = { err ->
                    _uiState.update { it.copy(actionError = err.userMessage()) }
                },
            )
        }
    }
}
