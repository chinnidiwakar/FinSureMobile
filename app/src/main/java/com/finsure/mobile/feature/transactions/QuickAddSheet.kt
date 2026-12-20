package com.finsure.mobile.feature.transactions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinDisplayHero
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinMotion
import com.finsure.mobile.core.designsystem.FinPillChip
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.designsystem.subtleShake
import com.finsure.mobile.core.designsystem.tactilePress
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.sound.LocalSoundEngine

/**
 * Bottom sheet for logging a cash / off-bank transaction. It only renders state:
 * validation, submit and double-submit protection live in [QuickAddState] and
 * [QuickAddViewModel], which are unit tested.
 *
 * @param accounts the user's bank accounts and wallets for the picker.
 * @param categories the user's categories for the optional picker.
 * @param onSubmit called with the form state on submit; the caller dismisses on success.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddSheet(
    accounts: List<QuickAddAccount>,
    categories: List<String>,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (QuickAddState) -> Unit,
) {
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val sound = LocalSoundEngine.current
    var state by rememberSaveable(stateSaver = QuickAddStateSaver) {
        mutableStateOf(QuickAddState())
    }
    // Keep the picker in sync once accounts arrive after the sheet opened.
    val current = state.copy(availableAccounts = accounts)
    val modeAccent by animateColorAsState(
        targetValue = when (current.mode) {
            QuickAddMode.EXPENSE -> colors.loss
            QuickAddMode.INCOME -> colors.gain
            QuickAddMode.TRANSFER -> colors.flowTransfer
        },
        animationSpec = tween(FinMotion.STANDARD_MS),
        label = "quickAddModeAccent",
    )
    val submitInteraction = remember { MutableInteractionSource() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfacePrimary,
        contentColor = colors.textPrimary,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = FinSpacing.xl)
                .padding(bottom = FinSpacing.xl),
        ) {
            Text("Add transaction", style = FinTitleMedium, color = colors.textPrimary)

            Text(
                text = when (current.mode) {
                    QuickAddMode.EXPENSE -> "−₹${current.amountInput.ifBlank { "0" }}"
                    QuickAddMode.INCOME -> "+₹${current.amountInput.ifBlank { "0" }}"
                    QuickAddMode.TRANSFER -> "₹${current.amountInput.ifBlank { "0" }}"
                },
                style = FinDisplayHero,
                color = modeAccent,
            )

            // ── Mode ────────────────────────────────────────────────────────
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QuickAddMode.entries.forEach { mode ->
                    FinPillChip(
                        label = mode.label,
                        selected = current.mode == mode,
                        onClick = {
                            haptics.selection()
                            sound.selectClick()
                            state = current.copy(mode = mode)
                        },
                    )
                }
            }

            // ── Accounts ────────────────────────────────────────────────────
            AccountChipRow(
                label = if (current.mode == QuickAddMode.TRANSFER) "FROM" else "ACCOUNT",
                accounts = accounts,
                selectedId = current.fromAccountId,
                onSelect = { state = current.copy(fromAccountId = it) },
            )
            AnimatedVisibility(
                visible = current.mode == QuickAddMode.TRANSFER,
                enter = fadeIn(tween(FinMotion.STANDARD_MS)) + expandVertically(),
                exit = fadeOut(tween(FinMotion.MICRO_MS)) + shrinkVertically(),
            ) {
                AccountChipRow(
                    label = "TO",
                    accounts = accounts.filter { it.id != current.fromAccountId },
                    selectedId = current.toAccountId,
                    onSelect = { state = current.copy(toAccountId = it) },
                )
            }

            // ── Amount + description ────────────────────────────────────────
            OutlinedTextField(
                value = current.amountInput,
                onValueChange = { state = current.copy(amountInput = it) },
                label = { Text("Amount (₹)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = current.description,
                onValueChange = { state = current.copy(description = it) },
                label = { Text("Description") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // ── Category (not for transfers) ────────────────────────────────
            if (current.mode != QuickAddMode.TRANSFER && categories.isNotEmpty()) {
                Text("CATEGORY", style = FinLabelSmall, color = colors.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.take(12).forEach { category ->
                        FinPillChip(
                            label = category,
                            selected = current.category == category,
                            onClick = {
                                state = current.copy(
                                    category = if (current.category == category) null else category,
                                )
                            },
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = FinBodyLarge,
                    color = colors.loss,
                    modifier = Modifier.subtleShake(errorMessage),
                )
            }

            Button(
                onClick = {
                    haptics.mediumTap()
                    onSubmit(current)
                },
                enabled = !isSubmitting,
                interactionSource = submitInteraction,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = modeAccent,
                    contentColor = colors.brandOnPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tactilePress(submitInteraction, enabled = !isSubmitting),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = colors.brandOnPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text(
                        text = when (current.mode) {
                            QuickAddMode.EXPENSE -> "Add expense"
                            QuickAddMode.INCOME -> "Add income"
                            QuickAddMode.TRANSFER -> "Move money"
                        },
                        style = FinBodyLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountChipRow(    label: String,
    accounts: List<QuickAddAccount>,
    selectedId: String?,
    onSelect: (String) -> Unit,
) {
    val colors = FinTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = FinLabelSmall, color = colors.textSecondary)
        if (accounts.isEmpty()) {
            Text("No accounts yet", style = FinBodyLarge, color = colors.textSecondary)
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                accounts.forEach { account ->
                    FinPillChip(
                        label = account.nickname,
                        selected = account.id == selectedId,
                        onClick = { onSelect(account.id) },
                    )
                }
            }
        }
    }
}

/** Saves the text fields and picks; the account list is re-supplied on restore. */
private val QuickAddStateSaver: Saver<QuickAddState, List<String?>> = Saver(
    save = { state ->
        listOf(
            state.mode.name, state.amountInput, state.description, state.category,
            state.fromAccountId, state.toAccountId,
        )
    },
    restore = { saved ->
        QuickAddState(
            mode = QuickAddMode.valueOf(saved[0]!!),
            amountInput = saved[1].orEmpty(),
            description = saved[2].orEmpty(),
            category = saved[3],
            fromAccountId = saved[4],
            toAccountId = saved[5],
        )
    },
)
