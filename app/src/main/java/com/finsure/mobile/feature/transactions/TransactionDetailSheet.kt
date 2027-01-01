package com.finsure.mobile.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.designsystem.CategoryColors
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinPillChip
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.TransactionDto
import com.finsure.mobile.core.adaptive.AdaptiveSheet

@Composable
fun TransactionDetailSheet(
    transaction: TransactionDto,
    isMasked: Boolean,
    categories: List<String>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveCategory: (String) -> Unit,
    onSaveNotes: (String?) -> Unit,
    onDelete: (() -> Unit)? = null,
    tags: List<com.finsure.mobile.data.model.TagDto> = emptyList(),
    attachments: List<com.finsure.mobile.data.model.AttachmentDto> = emptyList(),
) {
    AdaptiveSheet(onDismissRequest = onDismiss) {
        TransactionDetailContent(
            transaction = transaction,
            isMasked = isMasked,
            categories = categories,
            isSaving = isSaving,
            onDismiss = onDismiss,
            onSaveCategory = onSaveCategory,
            onSaveNotes = onSaveNotes,
            onDelete = onDelete,
            tags = tags,
            attachments = attachments,
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionDetailContent(
    transaction: TransactionDto,
    isMasked: Boolean,
    categories: List<String>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveCategory: (String) -> Unit,
    onSaveNotes: (String?) -> Unit,
    onDelete: (() -> Unit)? = null,
    tags: List<com.finsure.mobile.data.model.TagDto> = emptyList(),
    attachments: List<com.finsure.mobile.data.model.AttachmentDto> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    var confirmDelete by remember(transaction.id) { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FinSpacing.xl)
            .padding(bottom = FinSpacing.xl),
    ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = transaction.displayName,
                        style = FinTitleLarge,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            CurrencyFormatter.formatShortDate(transaction.txnDate),
                            transaction.txnTime?.take(5),
                            transaction.effectiveCategory,
                        ).joinToString(" · "),
                        style = FinBodyMedium,
                        color = colors.textSecondary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textSecondary,
                    )
                }
            }

            FinAmountText(
                amount = transaction.amount,
                isMasked = isMasked,
                style = FinTitleLarge,
                showPlusSign = transaction.isCredit,
                color = if (transaction.isCredit) colors.gain else colors.textPrimary,
                fxCurrency = transaction.fxCurrency,
                fxAmount = transaction.fxAmount,
                fxInrAmount = transaction.fxInrAmount,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusChip(transaction.txnType.replace("_", " "))
                StatusChip(transaction.source)
                if (transaction.isPending) StatusChip("partial")
                if (transaction.observationCount > 1) {
                    StatusChip("${transaction.observationCount} sources")
                }
            }

            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

            DetailRow("Description", transaction.descriptionRaw)
            DetailRow("Merchant", transaction.merchantClean ?: "—")
            DetailRow("Confidence", transaction.confidence)
            if (!transaction.nature.isNullOrBlank()) {
                DetailRow("Not my money", transaction.nature.replace("_", " "))
            }
            if (!transaction.notes.isNullOrBlank()) {
                DetailRow("Notes", transaction.notes)
            }
            if (tags.isNotEmpty()) {
                DetailRow("Tags", tags.joinToString(" ") { "#${it.name}" })
            }
            if (attachments.isNotEmpty()) {
                DetailRow("Receipts", attachments.joinToString(", ") { it.filename.ifBlank { "Receipt" } })
            }
            if (!transaction.transferPairId.isNullOrBlank()) {
                DetailRow("Transfer", "Linked")
            }

            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("CATEGORY", style = FinLabelSmall, color = colors.textSecondary)
                Spacer(modifier = Modifier.weight(1f))
                if (isSaving) {
                    CircularProgressIndicator(
                        color = colors.brandPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            val allCategories = remember(categories) { categories.distinct() }
            var showAll by remember { mutableStateOf(false) }
            val visible = if (showAll) allCategories else allCategories.take(10)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                visible.forEach { category ->
                    FinPillChip(
                        label = category,
                        selected = category == transaction.effectiveCategory,
                        onClick = {
                            if (category != transaction.effectiveCategory) onSaveCategory(category)
                        },
                    )
                }
                if (allCategories.size > visible.size) {
                    FinPillChip(label = "More…", selected = false, onClick = { showAll = true })
                }
            }

            var customCategory by remember(transaction.id) { mutableStateOf("") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = customCategory,
                    onValueChange = { customCategory = it },
                    label = { Text("Custom category") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(FinSpacing.sm))
                TextButton(
                    onClick = {
                        val value = customCategory.trim()
                        if (value.isNotEmpty()) {
                            onSaveCategory(value)
                            customCategory = ""
                        }
                    },
                    enabled = customCategory.isNotBlank() && !isSaving,
                ) {
                    Text("Set", style = FinBodyLarge, fontWeight = FontWeight.SemiBold)
                }
            }

            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

            Text("NOTES", style = FinLabelSmall, color = colors.textSecondary)
            var notes by remember(transaction.id) { mutableStateOf(transaction.notes.orEmpty()) }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                placeholder = { Text("Add a note for this transaction") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSaveNotes(notes.trim().takeIf { it.isNotEmpty() }) },
                enabled = notes.trim() != transaction.notes.orEmpty().trim() && !isSaving,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.brandPrimary,
                    contentColor = colors.brandOnPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
            ) {
                Text("Save note", style = FinBodyLarge)
            }

            if (onDelete != null) {
                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                if (confirmDelete) {
                    Text(
                        if (transaction.txnType == "transfer") {
                            "Delete? Both legs of this transfer will be removed. This can't be undone."
                        } else {
                            "Delete? This can't be undone."
                        },
                        style = FinBodyMedium,
                        color = colors.loss,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.sm)) {
                        OutlinedButton(
                            onClick = { confirmDelete = false },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Text("Cancel", style = FinBodyLarge)
                        }
                        Button(
                            onClick = onDelete,
                            enabled = !isSaving,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.loss,
                                contentColor = colors.brandOnPrimary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Text("Delete", style = FinBodyLarge)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.loss),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                    ) {
                        Text("Delete transaction", style = FinBodyLarge)
                    }
                }
            }
        }
}

@Composable
private fun StatusChip(label: String) {
    val colors = FinTheme.colors
    Surface(
        color = colors.surfaceSecondary,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = FinLabelSmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val colors = FinTheme.colors
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = FinBodyMedium, color = colors.textSecondary, modifier = Modifier.width(110.dp))
        Text(
            value,
            style = FinBodyMedium,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
    }
}
