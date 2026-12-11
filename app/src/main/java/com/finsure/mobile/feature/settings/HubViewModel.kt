package com.finsure.mobile.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.model.ProviderCardDto
import com.finsure.mobile.data.repository.CategoriesRepository
import com.finsure.mobile.data.repository.ConnectionsRepository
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

data class HubUiState(
    val providers: List<ProviderCardDto> = emptyList(),
    val categories: List<String> = emptyList(),
    val isPrivacyMasked: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

@HiltViewModel
class HubViewModel @Inject constructor(
    private val connectionsRepository: ConnectionsRepository,
    private val categoriesRepository: CategoriesRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HubUiState())
    val uiState: StateFlow<HubUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.isPrivacyMaskedFlow.collect { masked ->
                _uiState.update { it.copy(isPrivacyMasked = masked) }
            }
        }
    }

    fun refresh() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            coroutineScope {
                val connectionsD = async { connectionsRepository.connections() }
                val categoriesD = async { categoriesRepository.used() }
                val connections = connectionsD.await()
                val categories = categoriesD.await()
                val error = connections.exceptionOrNull() ?: categories.exceptionOrNull()

                _uiState.update {
                    it.copy(
                        providers = connections.getOrNull()?.providers ?: it.providers,
                        categories = categories.getOrNull() ?: it.categories,
                        isLoading = false,
                        errorMessage = error?.userMessage(),
                    )
                }
            }
        }
    }

    fun togglePrivacy() {
        val next = !_uiState.value.isPrivacyMasked
        viewModelScope.launch { preferences.setPrivacyMasked(next) }
    }
}
