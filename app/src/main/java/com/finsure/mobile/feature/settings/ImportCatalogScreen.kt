package com.finsure.mobile.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.data.model.CsvReviewRow

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun ImportCatalogScreen(
    onBack: () -> Unit,
    viewModel: ImportCatalogViewModel = hiltViewModel(),
) {
    val colors = FinTheme.colors
    val adaptive = com.finsure.mobile.core.adaptive.LocalFinAdaptive.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            viewModel.setCsv(text)
        }
    }
    var merchantName by remember { mutableStateOf("") }
    var merchantAliases by remember { mutableStateOf("") }
    var merchantCategory by remember { mutableStateOf("") }
    var editingMerchant by remember { mutableStateOf<String?>(null) }
    var categoryName by remember { mutableStateOf("") }
    var profileDialog by remember { mutableStateOf(false) }
    var profileName by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize().background(colors.bgCanvas), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            contentPadding = PaddingValues(adaptive.screenPadding, FinSpacing.md, adaptive.screenPadding, 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().widthIn(max = adaptive.formMaxWidth).navigationBarsPadding(),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                    }
                    Text("Import and merchants", style = FinTitleLarge, color = colors.textPrimary)
                }
            }
            state.error?.let { item { Text(it, color = colors.loss, style = FinBodyMedium) } }
            state.message?.let { item { Text(it, color = colors.gain, style = FinBodyMedium) } }

            item {
                BentoCard(Modifier.fillMaxWidth()) {
                    Text("CSV IMPORT", style = FinLabelSmall, color = colors.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Ask AI for column hints", style = FinBodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = state.useAi, onCheckedChange = viewModel::setUseAi)
                    }
                    Text("AI sees only headers and format hints, never transaction values.", style = FinBodyMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { picker.launch("*/*") }, modifier = Modifier.fillMaxWidth()) { Text("Choose CSV") }
                    if (state.csvText.isNotBlank()) {
                        Text("${state.csvText.lineSequence().count()} lines ready", style = FinBodyMedium, color = colors.textSecondary)
                    }
                    Button(onClick = viewModel::preview, enabled = state.csvText.isNotBlank() && !state.busy, modifier = Modifier.fillMaxWidth()) {
                        Text("Preview columns")
                    }
                }
            }

            state.preview?.let { preview ->
                item {
                    BentoCard(Modifier.fillMaxWidth()) {
                        Text("${preview.rowCount} rows · ${preview.headers.joinToString()}", style = FinBodyMedium, color = colors.textPrimary)
                        val mapping = state.mapping
                        if (mapping != null) {
                            listOf("date", "description", "amount", "debit", "credit", "merchant", "category", "notes").forEach { field ->
                                MappingPicker(
                                    field = field,
                                    value = mapping.columns[field].orEmpty(),
                                    headers = preview.headers,
                                    onChange = { value ->
                                        viewModel.setMapping(mapping.copy(columns = mapping.columns + (field to value)))
                                    },
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("YYYY-MM-DD", "DD/MM/YYYY", "DD-MM-YYYY", "MM/DD/YYYY", "DD/MM/YY").forEach { format ->
                                    FilterChip(
                                        selected = mapping.dateFormat == format,
                                        onClick = { viewModel.setDateFormat(format) },
                                        label = { Text(format) },
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = mapping.mode == "signed", onClick = { viewModel.setMapping(mapping.copy(mode = "signed")) }, label = { Text("Signed") })
                                FilterChip(selected = mapping.mode == "debit_credit", onClick = { viewModel.setMapping(mapping.copy(mode = "debit_credit")) }, label = { Text("Debit / credit") })
                            }
                            if (state.profiles.isNotEmpty()) {
                                Text("SAVED PROFILES", style = FinLabelSmall, color = colors.textSecondary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    state.profiles.forEach { profile ->
                                        FilterChip(
                                            selected = state.selectedProfileId == profile.id,
                                            onClick = { viewModel.applyProfile(profile.id) },
                                            label = { Text(profile.name) },
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { profileName = ""; profileDialog = true }) {
                                    Text("Save mapping as profile")
                                }
                                if (state.selectedProfileId.isNotBlank()) {
                                    TextButton(onClick = { viewModel.deleteProfile(state.selectedProfileId) }) {
                                        Text("Delete profile")
                                    }
                                }
                            }
                            mapping.error?.let { Text(it, color = colors.loss, style = FinBodyMedium) }
                            Button(onClick = viewModel::parse, enabled = mapping.error == null && !state.busy, modifier = Modifier.fillMaxWidth()) {
                                Text("Review rows")
                            }
                        }
                    }
                }
            }

            if (state.review.isNotEmpty()) {
                item {
                    Text("ACCOUNT", style = FinLabelSmall, color = colors.textSecondary)
                    state.accounts.forEach { account ->
                        FilterChip(
                            selected = state.accountId == account.id,
                            onClick = { viewModel.setAccount(account.id) },
                            label = { Text(account.nickname) },
                        )
                    }
                }
                itemsIndexed(state.review) { index, item ->
                    ReviewEditor(item, onChange = { viewModel.updateReview(index, it) })
                }
                item {
                    Button(
                        onClick = viewModel::commit,
                        enabled = commitRequest(state.accountId, state.review) != null && !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Import selected rows") }
                }
            }

            item {
                BentoCard(Modifier.fillMaxWidth()) {
                    Text("MERCHANTS", style = FinLabelSmall, color = colors.textSecondary)
                    OutlinedTextField(merchantName, { merchantName = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(merchantAliases, { merchantAliases = it }, label = { Text("Aliases, comma separated") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(merchantCategory, { merchantCategory = it }, label = { Text("Default category") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        onClick = {
                            viewModel.saveMerchant(editingMerchant, merchantName, merchantAliases, merchantCategory)
                            merchantName = ""; merchantAliases = ""; merchantCategory = ""; editingMerchant = null
                        },
                        enabled = merchantName.isNotBlank() && !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (editingMerchant == null) "Add merchant" else "Save merchant") }
                    state.merchants.forEach { merchant ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text(merchant.canonicalName, style = FinBodyMedium, color = colors.textPrimary)
                                Text(merchant.aliases.joinToString().ifBlank { "No aliases" }, style = FinBodyMedium, color = colors.textSecondary)
                            }
                            TextButton(onClick = {
                                editingMerchant = merchant.id
                                merchantName = merchant.canonicalName
                                merchantAliases = merchant.aliases.joinToString(", ")
                                merchantCategory = merchant.defaultCategory.orEmpty()
                            }) { Text("Edit") }
                            if (merchant.personId != null) {
                                TextButton(onClick = { viewModel.loadMatches(merchant.id) }) { Text("History") }
                                TextButton(onClick = { viewModel.deleteMerchant(merchant.id) }) { Text("Delete") }
                            }
                        }
                    }
                }
            }

            state.matches?.let { page ->
                item {
                    BentoCard(Modifier.fillMaxWidth()) {
                        Text("${page.total} historical match(es). Nothing changes until you confirm.", style = FinBodyMedium, color = colors.textPrimary)
                        page.items.forEach { txn ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = txn.id in state.selected, onCheckedChange = { viewModel.toggleMatch(txn.id) })
                                Text("${txn.txnDate} · ${txn.displayName}", style = FinBodyMedium, color = colors.textPrimary)
                            }
                        }
                        if (page.items.size < page.total) {
                            OutlinedButton(onClick = viewModel::loadMoreMatches, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                                Text("Load more matches")
                            }
                        }
                        Button(onClick = viewModel::applyMatches, enabled = page.selection(state.selected) != null && !state.busy, modifier = Modifier.fillMaxWidth()) {
                            Text("Apply to selected")
                        }
                    }
                }
            }

            item {
                BentoCard(Modifier.fillMaxWidth()) {
                    Text("CUSTOM CATEGORIES", style = FinLabelSmall, color = colors.textSecondary)
                    OutlinedTextField(categoryName, { categoryName = it }, label = { Text("New category") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(onClick = { viewModel.saveCategory(null, categoryName); categoryName = "" }, enabled = categoryName.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                        Text("Add category")
                    }
                    state.categories.forEach { category ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(category.name, style = FinBodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.deleteCategory(category.id) }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }

    if (profileDialog) {
        AlertDialog(
            onDismissRequest = { profileDialog = false },
            title = { Text("Save CSV profile") },
            text = {
                OutlinedTextField(
                    profileName,
                    { profileName = it },
                    label = { Text("Profile name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (profileName.isNotBlank()) {
                            viewModel.saveProfile(profileName)
                            profileDialog = false
                        }
                    },
                    enabled = profileName.isNotBlank() && !state.busy,
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { profileDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun MappingPicker(field: String, value: String, headers: List<String>, onChange: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text("$field: ${value.ifBlank { "Not mapped" }}")
        }
        androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            androidx.compose.material3.DropdownMenuItem(text = { Text("Not mapped") }, onClick = { onChange(""); open = false })
            headers.forEach { header ->
                androidx.compose.material3.DropdownMenuItem(text = { Text(header) }, onClick = { onChange(header); open = false })
            }
        }
    }
}

@Composable
private fun ReviewEditor(item: CsvReviewRow, onChange: (CsvReviewRow) -> Unit) {
    val colors = FinTheme.colors
    BentoCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = !item.skip, onCheckedChange = { onChange(item.copy(skip = !it)) })
            Text(item.row.line?.let { "Line $it" } ?: "Row", style = FinLabelSmall, color = colors.textSecondary)
        }
        item.parseError?.let { Text(it, color = colors.loss, style = FinBodyMedium) }
        item.error?.let { Text(it, color = colors.loss, style = FinBodyMedium) }
        listOf(
            "Date" to item.row.date,
            "Amount" to item.row.amount,
            "Description" to item.row.description,
            "Merchant" to item.row.merchant,
            "Category" to item.row.category,
            "Notes" to item.row.notes,
        ).forEach { (label, value) ->
            OutlinedTextField(
                value = value,
                onValueChange = { next ->
                    val row = item.row
                    onChange(
                        item.copy(
                            skip = false,
                            row = when (label) {
                                "Date" -> row.copy(date = next)
                                "Amount" -> row.copy(amount = next)
                                "Description" -> row.copy(description = next)
                                "Merchant" -> row.copy(merchant = next)
                                "Category" -> row.copy(category = next)
                                else -> row.copy(notes = next)
                            },
                        ),
                    )
                },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
