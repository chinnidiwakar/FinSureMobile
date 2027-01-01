package com.finsure.mobile.feature.settings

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.data.model.RulePreviewResultDto
import com.finsure.mobile.core.adaptive.AdaptiveSheet

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryRulesScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val colors = FinTheme.colors
    val adaptive = com.finsure.mobile.core.adaptive.LocalFinAdaptive.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var fromDate by rememberSaveable { mutableStateOf("") }
    var toDate by rememberSaveable { mutableStateOf("") }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = adaptive.screenPadding,
                end = adaptive.screenPadding,
                top = FinSpacing.md,
                bottom = adaptive.bottomContentPadding.coerceAtLeast(32.dp),
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = adaptive.formMaxWidth)
                .navigationBarsPadding(),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Category Rules",
                        style = FinTitleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { showAddSheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add rule",
                            tint = colors.brandPrimary,
                        )
                    }
                }
            }

            if (state.feedbackMessage != null || state.errorMessage != null) {
                item {
                    val isError = state.errorMessage != null
                    Surface(
                        color = if (isError) colors.lossSubtle else colors.gainSubtle,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = FinSpacing.lg, vertical = FinSpacing.sm),
                        ) {
                            Text(
                                text = state.errorMessage ?: state.feedbackMessage.orEmpty(),
                                style = FinBodyMedium,
                                color = if (isError) colors.loss else colors.gain,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = viewModel::clearFeedback) {
                                Text("Dismiss", style = FinLabelSmall)
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = fromDate,
                        onValueChange = { fromDate = it },
                        label = { Text("From") },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = toDate,
                        onValueChange = { toDate = it },
                        label = { Text("To") },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                Button(
                    onClick = { viewModel.applyCategorization(fromDate, toDate) },
                    enabled = !state.isApplyingRules && validWindow(fromDate, toDate),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                ) {
                    if (state.isApplyingRules) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Re-apply Rules to Transactions")
                    }
                }
            }

            items(state.rules, key = { it.id }) { rule ->
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.pattern, style = FinBodyLarge, color = colors.textPrimary)
                            Text(
                                text = "${rule.category} · ${rule.patternType} · ${rule.source} (${rule.hitCount} hits)",
                                style = FinBodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                        if (rule.personId != null) {
                            IconButton(
                                onClick = { viewModel.deleteCategoryRule(rule.id) },
                                enabled = state.busyId != rule.id,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete rule",
                                    tint = colors.loss,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        val categories = state.standardCategories.ifEmpty {
            listOf("Food & Dining", "Groceries", "Transport", "Shopping", "Utilities", "Subscription", "Other")
        }
        var pattern by remember { mutableStateOf("") }
        var merchant by remember { mutableStateOf("") }
        var patternType by remember { mutableStateOf("contains") }
        var amountMin by remember { mutableStateOf("") }
        var amountMax by remember { mutableStateOf("") }
        var selectedCategory by remember { mutableStateOf(categories.first()) }
        var error by remember { mutableStateOf<String?>(null) }
        var preview by remember { mutableStateOf<RulePreviewResultDto?>(null) }
        var previewing by remember { mutableStateOf(false) }

        AdaptiveSheet(
            onDismissRequest = { showAddSheet = false },
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = FinSpacing.xl, vertical = FinSpacing.md),
            ) {
                Text("New Category Rule", style = FinTitleMedium, color = colors.textPrimary)
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it; error = null },
                    label = { Text("Merchant / description pattern") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Merchant (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = amountMin,
                        onValueChange = { amountMin = it },
                        label = { Text("Min amount") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = amountMax,
                        onValueChange = { amountMax = it },
                        label = { Text("Max amount") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("contains", "exact", "regex").forEach { type ->
                        FilterChip(
                            selected = patternType == type,
                            onClick = { patternType = type },
                            label = { Text(type) },
                        )
                    }
                }
                Text("Category", style = FinLabelSmall, color = colors.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.take(12).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                        )
                    }
                }
                if (error != null) {
                    Text(error!!, style = FinBodyMedium, color = colors.loss)
                }
                preview?.let { res ->
                    Surface(
                        color = colors.surfaceSecondary,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Matches ${res.matchCount} transaction(s)",
                                style = FinLabelSmall,
                                color = colors.textPrimary,
                            )
                            res.samples.take(3).forEach { s ->
                                Text(
                                    text = "${s.txnDate} · ${s.merchantClean ?: s.descriptionRaw}",
                                    style = FinBodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        enabled = (pattern.isNotBlank() || amountMin.isNotBlank() || amountMax.isNotBlank()) && !previewing,
                        onClick = {
                            previewing = true
                            error = null
                            viewModel.previewCategoryRule(
                                pattern = pattern,
                                patternType = patternType,
                                merchantClean = merchant,
                                amountMin = amountMin,
                                amountMax = amountMax,
                                onResult = {
                                    previewing = false
                                    preview = it
                                },
                                onError = { msg ->
                                    previewing = false
                                    error = msg
                                },
                            )
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(if (previewing) "Checking…" else "Preview")
                    }
                    Button(
                        onClick = {
                            if (pattern.isBlank() && amountMin.isBlank() && amountMax.isBlank()) {
                                error = "Pattern or amount bound is required"
                            } else {
                                viewModel.createCategoryRule(
                                    pattern = pattern,
                                    category = selectedCategory,
                                    patternType = patternType,
                                    amountMin = amountMin,
                                    amountMax = amountMax,
                                    merchantClean = merchant,
                                    onDone = { showAddSheet = false },
                                    onError = { msg -> error = msg },
                                )
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Save Rule")
                    }
                }
                Spacer(modifier = Modifier.height(FinSpacing.md))
            }
        }
    }
}
