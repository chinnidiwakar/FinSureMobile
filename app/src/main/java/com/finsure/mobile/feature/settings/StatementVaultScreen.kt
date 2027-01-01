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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.adaptive.LocalFinAdaptive
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinEmptyState
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.core.util.RefreshOnResume
import com.finsure.mobile.data.model.StatementDocumentDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun vaultStatusLabel(status: String): String = when (status) {
    "parsed" -> "Parsed"
    "needs_account" -> "Needs account"
    "needs_review" -> "Needs review"
    "unsupported" -> "Unsupported"
    "failed" -> "Failed"
    else -> status.replace('_', ' ')
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatementVaultScreen(
    onBack: () -> Unit,
    viewModel: StatementVaultViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = FinTheme.colors
    val adaptive = LocalFinAdaptive.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingDownload by remember { mutableStateOf<StatementDocumentDto?>(null) }
    var assignDoc by remember { mutableStateOf<StatementDocumentDto?>(null) }
    var deleteDoc by remember { mutableStateOf<StatementDocumentDto?>(null) }

    val saver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val doc = pendingDownload
        pendingDownload = null
        if (uri != null && doc != null) {
            scope.launch {
                viewModel.download(doc.id).fold(
                    onSuccess = { bytes ->
                        val ok = withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                            }.getOrDefault(false) != false
                        }
                        if (ok) viewModel.noteMessage("Saved ${doc.filename}")
                        else viewModel.noteError("Could not save file")
                    },
                    onFailure = { err -> viewModel.noteError(err.userMessage()) },
                )
            }
        }
    }

    RefreshOnResume { viewModel.refresh() }

    Box(
        modifier = Modifier.fillMaxSize().background(colors.bgCanvas),
        contentAlignment = Alignment.TopCenter,
    ) {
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
                    Text("Statement Vault", style = FinTitleLarge, color = colors.textPrimary)
                }
            }
            state.error?.let { item { Text(it, color = colors.loss, style = FinBodyMedium) } }
            state.message?.let { item { Text(it, color = colors.gain, style = FinBodyMedium) } }

            item {
                val filters = listOf("all", "needs_account", "needs_review", "parsed", "unsupported", "failed")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    filters.forEach { filter ->
                        val count = if (filter == "all") state.docs.size else state.docs.count { it.status == filter }
                        FilterChip(
                            selected = state.filter == filter,
                            onClick = { viewModel.setFilter(filter) },
                            label = { Text("${vaultStatusLabel(if (filter == "all") "all" else filter)} $count") },
                        )
                    }
                }
            }

            when {
                state.isLoading && state.docs.isEmpty() -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.brandPrimary)
                        }
                    }
                }
                state.visible.isEmpty() -> {
                    item {
                        FinEmptyState(
                            icon = Icons.Rounded.Inbox,
                            title = "No statements",
                            body = "Upload a statement on the web app, or email statements to your linked Gmail — they are saved here automatically.",
                        )
                    }
                }
                else -> items(state.visible, key = { it.id }) { doc ->
                    BentoCard(Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                doc.filename,
                                style = FinTitleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.padding(4.dp))
                            Text(
                                vaultStatusLabel(doc.status),
                                style = FinLabelSmall,
                                color = when (doc.status) {
                                    "parsed" -> colors.gain
                                    "failed" -> colors.loss
                                    "needs_account", "needs_review" -> colors.warning
                                    else -> colors.textSecondary
                                },
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        val meta = buildList {
                            add(if (doc.source == "email") "Email attachment" else "Upload")
                            add(doc.createdAt.take(10))
                            add("${(doc.fileSize / 1024).coerceAtLeast(1)} KB")
                            add(doc.holdingNickname ?: "Unassigned")
                            doc.statementPeriod?.let { add(it) }
                            if (doc.inserted > 0) add("${doc.inserted} new")
                        }.joinToString(" · ")
                        Text(meta, style = FinLabelSmall, color = colors.textSecondary)
                        doc.error?.let {
                            Spacer(Modifier.height(4.dp))
                            Text(it, style = FinLabelSmall, color = colors.loss, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (doc.status != "parsed") {
                                OutlinedButton(onClick = { assignDoc = doc }, enabled = !state.busy) {
                                    Text("Assign")
                                }
                            }
                            TextButton(onClick = {
                                pendingDownload = doc
                                saver.launch(doc.filename)
                            }) { Text("Download") }
                            TextButton(onClick = { deleteDoc = doc }, enabled = !state.busy) {
                                Text("Delete", color = colors.loss)
                            }
                        }
                    }
                }
            }
        }
    }

    assignDoc?.let { doc ->
        var holdingId by remember(doc.id) { mutableStateOf(doc.holdingId.orEmpty()) }
        var password by remember(doc.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { assignDoc = null },
            title = { Text("Assign statement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(doc.filename, style = FinBodyMedium, color = colors.textPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.holdings.forEach { holding ->
                            FilterChip(
                                selected = holdingId == holding.id,
                                onClick = { holdingId = holding.id },
                                label = { Text(holding.nickname) },
                            )
                        }
                    }
                    OutlinedTextField(
                        password,
                        { password = it },
                        label = { Text("Password (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.assign(doc.id, holdingId, password)
                        assignDoc = null
                    },
                    enabled = holdingId.isNotBlank() && !state.busy,
                ) { Text("Assign & parse") }
            },
            dismissButton = {
                TextButton(onClick = { assignDoc = null }) { Text("Cancel") }
            },
        )
    }

    deleteDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { deleteDoc = null },
            title = { Text("Delete from vault?") },
            text = { Text("Delete \"${doc.filename}\" from the Statement Vault? Imported transactions are kept.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(doc.id)
                    deleteDoc = null
                }) { Text("Delete", color = colors.loss) }
            },
            dismissButton = {
                TextButton(onClick = { deleteDoc = null }) { Text("Cancel") }
            },
        )
    }
}
