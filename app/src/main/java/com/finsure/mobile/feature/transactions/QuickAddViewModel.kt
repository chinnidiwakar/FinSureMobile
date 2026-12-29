package com.finsure.mobile.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.repository.HoldingsRepository
import com.finsure.mobile.data.repository.TransactionsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QuickAddUiState(
    val accounts: List<QuickAddAccount> = emptyList(),
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * Backs the quick-add sheet from both the Transactions and Home FABs. It owns the
 * account picker and the single submit path, so neither screen duplicates the logic.
 *
 * On success it bumps [savedVersion]; screens that show balances collect it and
 * refresh when it changes, instead of each wiring its own callback.
 */
@HiltViewModel
class QuickAddViewModel @Inject constructor(
    private val transactionsRepository: TransactionsRepository,
    private val holdingsRepository: HoldingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuickAddUiState())
    val uiState: StateFlow<QuickAddUiState> = _uiState.asStateFlow()

    private val _savedVersion = MutableStateFlow(0)
    val savedVersion: StateFlow<Int> = _savedVersion.asStateFlow()

    init {
        loadAccounts()
    }

    fun reset() {
        _uiState.value = QuickAddUiState()
    }

    fun loadAccounts() {
        viewModelScope.launch {
            holdingsRepository.accounts().fold(
                onSuccess = { holdings ->
                    _uiState.update {
                        it.copy(
                            accounts = holdings.map { holding ->
                                QuickAddAccount(
                                    id = holding.id,
                                    nickname = holding.nickname,
                                    isWallet = holding.holdingType == "wallet",
                                )
                            },
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(accounts = emptyList(), errorMessage = err.userMessage()) }
                },
            )
        }
    }

    fun submit(state: QuickAddState, onDone: () -> Unit) {
        state.validate()?.let { msg ->
            _uiState.update { it.copy(errorMessage = msg) }
            return
        }
        if (_uiState.value.isSubmitting) return // Review Focus #1: no double submit
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            transactionsRepository.create(state.toRequest()).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _savedVersion.update { it + 1 }
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.userMessage()) }
                },
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
