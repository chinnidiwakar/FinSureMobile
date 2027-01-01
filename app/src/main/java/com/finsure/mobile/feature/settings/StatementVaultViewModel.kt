package com.finsure.mobile.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.StatementDocumentDto
import com.finsure.mobile.data.repository.StatementVaultRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StatementVaultState(
    val docs: List<StatementDocumentDto> = emptyList(),
    val holdings: List<HoldingDto> = emptyList(),
    val filter: String = "all",
    val isLoading: Boolean = true,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
) {
    val visible: List<StatementDocumentDto>
        get() = if (filter == "all") docs else docs.filter { it.status == filter }

    val needsAccount: List<StatementDocumentDto>
        get() = docs.filter { it.status == "needs_account" }
}

@HiltViewModel
class StatementVaultViewModel @Inject constructor(
    private val repository: StatementVaultRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(StatementVaultState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            repository.list().fold(
                onSuccess = { docs ->
                    _state.update { it.copy(docs = docs, isLoading = false) }
                },
                onFailure = { err ->
                    _state.update { it.copy(isLoading = false, error = err.userMessage()) }
                },
            )
            repository.holdings().onSuccess { rows ->
                _state.update { it.copy(holdings = rows) }
            }
        }
    }

    fun setFilter(filter: String) = _state.update { it.copy(filter = filter) }

    fun assign(id: String, holdingId: String, password: String?) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            repository.assign(id, holdingId, password).fold(
                onSuccess = { doc ->
                    _state.update {
                        it.copy(
                            busy = false,
                            message = if (doc.status == "parsed") {
                                "Assigned to ${doc.holdingNickname ?: "account"} — ${doc.inserted} new"
                            } else {
                                "Reparse finished (${doc.status.replace('_', ' ')})"
                            },
                        )
                    }
                    refresh()
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, error = err.userMessage()) }
                    refresh()
                },
            )
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            repository.delete(id).fold(
                onSuccess = {
                    _state.update { it.copy(busy = false, message = "Deleted from vault") }
                    refresh()
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, error = err.userMessage()) }
                },
            )
        }
    }

    suspend fun download(id: String): Result<ByteArray> = repository.download(id)

    fun noteMessage(message: String) = _state.update { it.copy(message = message, error = null) }
    fun noteError(message: String) = _state.update { it.copy(error = message, message = null) }
}
