package com.finsure.mobile.feature.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.data.model.HoldingDto
import java.math.BigDecimal
import java.time.LocalDate
import com.finsure.mobile.core.adaptive.AdaptiveSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateBalanceSheet(
    holding: HoldingDto,
    isSaving: Boolean,
    isPrivacyMasked: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (value: String, asOfDate: String, logDifference: Boolean) -> Unit,
    onAutoValue: () -> Unit,
) {
    val colors = FinTheme.colors
    var value by remember(holding.id, isPrivacyMasked) {
        mutableStateOf(
            if (isPrivacyMasked) {
                ""
            } else {
                holding.currentBalance?.let { BigDecimal.valueOf(it).stripTrailingZeros().toPlainString() }
                    ?: holding.principalAmount?.let { BigDecimal.valueOf(it).stripTrailingZeros().toPlainString() }
                    ?: ""
            },
        )
    }
    var asOfDate by remember(holding.id) { mutableStateOf(LocalDate.now().toString()) }
    var localError by remember { mutableStateOf<String?>(null) }
    var logDifference by remember(holding.id) { mutableStateOf(false) }

    // Only a wallet can be reconciled: its balance moves with manual transactions.
    val typedValue = value.trim().toDoubleOrNull()
    val difference = if (holding.holdingType == "wallet" && typedValue != null) {
        reconcile(holding.currentBalance ?: 0.0, typedValue)
    } else {
        null
    }

    AdaptiveSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = FinSpacing.xl)
                .padding(bottom = FinSpacing.xl),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Update balance", style = FinTitleMedium, color = colors.textPrimary)
                    Text(holding.nickname, style = FinBodyMedium, color = colors.textSecondary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textSecondary)
                }
            }

            if (holding.holdingType == "gold" && holding.quantityGrams != null) {
                OutlinedButton(
                    onClick = onAutoValue,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Use today's metal price")
                }
            }

            OutlinedTextField(
                value = value,
                onValueChange = { value = it; localError = null },
                label = { Text("Current value (₹)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = asOfDate,
                onValueChange = { asOfDate = it; localError = null },
                label = { Text("As of date (YYYY-MM-DD)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            val shownError = localError ?: errorMessage
            if (shownError != null) {
                Text(shownError, style = FinBodyMedium, color = colors.loss)
            }

            if (difference != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Log difference as unlogged spend",
                            style = FinBodyMedium,
                            color = colors.textPrimary,
                        )
                        FinAmountText(
                            amount = difference.amount,
                            isMasked = isPrivacyMasked,
                            style = FinLabelSmall,
                            color = colors.textSecondary,
                        )
                        Text(
                            "will be recorded as " + if (difference.delta < 0) "an expense" else "income",
                            style = FinLabelSmall,
                            color = colors.textSecondary,
                        )
                    }
                    Switch(
                        checked = logDifference,
                        onCheckedChange = { logDifference = it },
                        enabled = !isSaving,
                    )
                }
            }

            Button(
                onClick = {
                    val parsed = value.trim().toDoubleOrNull()
                    when {
                        parsed == null || parsed < 0.0 -> localError = "Enter a valid balance"
                        runCatching { LocalDate.parse(asOfDate.trim()) }.isFailure ->
                            localError = "Date must be YYYY-MM-DD"
                        else -> onSave(value.trim(), asOfDate.trim(), logDifference && difference != null)
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.brandPrimary,
                    contentColor = colors.brandOnPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = colors.brandOnPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text("Save balance")
                }
            }
            Text(
                text = "Manual valuations feed net worth and the balance-as-of date. Accounts with bank SMS/email ingest update automatically.",
                style = FinLabelSmall,
                color = colors.textMuted,
            )
        }
    }
}
