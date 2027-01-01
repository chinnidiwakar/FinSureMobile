package com.finsure.mobile.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.model.CsvMapping
import com.finsure.mobile.data.model.CsvPreviewDto
import com.finsure.mobile.data.model.CsvProfileDto
import com.finsure.mobile.data.model.CsvReviewRow
import com.finsure.mobile.data.model.CustomCategoryDto
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.MerchantDto
import com.finsure.mobile.data.model.MerchantMatches
import com.finsure.mobile.data.model.MerchantWrite
import com.finsure.mobile.data.repository.CategoriesRepository
import com.finsure.mobile.data.repository.ImportCatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ImportCatalogState(
    val accounts: List<HoldingDto> = emptyList(),
    val merchants: List<MerchantDto> = emptyList(),
    val categories: List<CustomCategoryDto> = emptyList(),
    val csvText: String = "",
    val preview: CsvPreviewDto? = null,
    val mapping: CsvMapping? = null,
    val review: List<CsvReviewRow> = emptyList(),
    val accountId: String = "",
    val useAi: Boolean = false,
    val matches: MerchantMatches? = null,
    val matchMerchantId: String? = null,
    val selected: Set<String> = emptySet(),
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val profiles: List<CsvProfileDto> = emptyList(),
    val selectedProfileId: String = "",
)

@HiltViewModel
class ImportCatalogViewModel @Inject constructor(
    private val catalog: ImportCatalogRepository,
    private val categories: CategoriesRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ImportCatalogState())
    val state = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            catalog.accounts().onSuccess { rows -> _state.update { it.copy(accounts = rows, accountId = it.accountId.ifBlank { rows.firstOrNull()?.id.orEmpty() }) } }
            catalog.merchants().onSuccess { rows -> _state.update { it.copy(merchants = rows) } }
            categories.customRows().onSuccess { rows -> _state.update { it.copy(categories = rows) } }
            catalog.profiles().onSuccess { rows -> _state.update { it.copy(profiles = rows) } }
        }
    }

    fun applyProfile(id: String) {
        val current = _state.value
        val profile = current.profiles.find { it.id == id } ?: return
        val headers = current.preview?.headers.orEmpty()
        val columns = profile.mapping.mapNotNull { (key, value) ->
            value?.takeIf { headers.isEmpty() || it in headers }?.let { key to it }
        }.toMap()
        val mapping = current.mapping?.copy(
            columns = columns,
            dateFormat = profile.dateFormat,
            mode = profile.amountMode,
        ) ?: CsvMapping(columns, profile.dateFormat, profile.amountMode)
        _state.update { it.copy(mapping = mapping, selectedProfileId = id) }
    }

    fun saveProfile(name: String) = launch {
        val mapping = _state.value.mapping ?: throw IllegalArgumentException("Preview a CSV first")
        val saved = catalog.saveProfile(name, mapping.active, mapping.dateFormat, mapping.mode).getOrThrow()
        val rows = catalog.profiles().getOrThrow()
        _state.update {
            it.copy(profiles = rows, selectedProfileId = saved.id, message = "Saved profile ${saved.name}")
        }
    }

    fun deleteProfile(id: String) = launch {
        catalog.deleteProfile(id).getOrThrow()
        val rows = catalog.profiles().getOrThrow()
        _state.update { it.copy(profiles = rows, selectedProfileId = "") }
    }

    fun setUseAi(value: Boolean) = _state.update { it.copy(useAi = value) }
    fun setAccount(id: String) = _state.update { it.copy(accountId = id) }
    fun setCsv(text: String) = _state.update { it.copy(csvText = text, preview = null, review = emptyList()) }
    fun setMapping(mapping: CsvMapping) = _state.update { it.copy(mapping = mapping) }
    fun updateReview(index: Int, row: CsvReviewRow) = _state.update {
        it.copy(review = it.review.mapIndexed { i, current -> if (i == index) row else current })
    }

    fun preview() = launch {
        val result = catalog.preview(_state.value.csvText, _state.value.useAi).getOrThrow()
        _state.update { it.copy(preview = result, mapping = CsvMapping.from(result), review = emptyList(), message = result.aiMessage) }
    }

    fun parse() = launch {
        val mapping = _state.value.mapping ?: return@launch
        mapping.error?.let { throw IllegalArgumentException(it) }
        val review = catalog.parse(_state.value.csvText, mapping).getOrThrow().review(mapping)
        _state.update { it.copy(review = review) }
    }

    fun commit() = launch {
        val result = catalog.commit(_state.value.accountId, _state.value.review).getOrThrow()
        _state.update { it.copy(review = emptyList(), message = "Imported ${result.inserted}, skipped ${result.skipped}") }
    }

    fun saveMerchant(id: String?, name: String, aliases: String, category: String) = launch {
        catalog.saveMerchant(id, MerchantWrite(name, aliases.split(","), category.ifBlank { null })).getOrThrow()
        refresh()
    }

    fun deleteMerchant(id: String) = launch {
        catalog.deleteMerchant(id).getOrThrow()
        refresh()
    }

    fun loadMatches(id: String, offset: Int = 0) = launch {
        val page = catalog.matches(id, offset).getOrThrow()
        _state.update { current ->
            val merged = if (offset > 0 && current.matches != null && current.matchMerchantId == id) {
                page.copy(items = current.matches.items + page.items)
            } else {
                page
            }
            current.copy(matches = merged, matchMerchantId = id, selected = if (offset > 0) current.selected else emptySet())
        }
    }

    fun loadMoreMatches() {
        val id = _state.value.matchMerchantId ?: return
        val loaded = _state.value.matches?.items?.size ?: return
        loadMatches(id, loaded)
    }

    fun setDateFormat(value: String) = _state.update { current ->
        current.mapping?.let { current.copy(mapping = it.copy(dateFormat = value)) } ?: current
    }

    fun toggleMatch(id: String) = _state.update {
        it.copy(selected = if (id in it.selected) it.selected - id else it.selected + id)
    }

    fun applyMatches() = launch {
        val page = _state.value.matches ?: return@launch
        val id = _state.value.matchMerchantId ?: return@launch
        val selection = page.selection(_state.value.selected) ?: throw IllegalArgumentException("Select between 1 and 200 visible matches")
        val result = catalog.applyMatches(id, selection).getOrThrow()
        _state.update { it.copy(matches = null, selected = emptySet(), message = "Updated ${result.updated} transaction(s)") }
    }

    fun saveCategory(id: String?, name: String) = launch {
        categories.saveCustom(id, name).getOrThrow()
        refresh()
    }

    fun deleteCategory(id: String) = launch {
        categories.deleteCustom(id).getOrThrow()
        refresh()
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            runCatching { block() }.fold(
                onSuccess = { _state.update { it.copy(busy = false) } },
                onFailure = { err -> _state.update { it.copy(busy = false, error = err.userMessage()) } },
            )
        }
    }
}
