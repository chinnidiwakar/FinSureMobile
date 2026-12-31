package com.finsure.mobile.feature.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinPillChip
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.adaptive.AdaptiveSheet

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HoldingFormSheet(
    mode: HoldingFormMode,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (HoldingFormState) -> Unit,
) {
    val colors = FinTheme.colors
    val isEdit = mode is HoldingFormMode.Edit
    val original = (mode as? HoldingFormMode.Edit)?.original

    var form by remember(original?.id) {
        mutableStateOf(original?.let(::holdingFormOf) ?: HoldingFormState())
    }
    var localError by remember { mutableStateOf<String?>(null) }

    fun update(transform: (HoldingFormState) -> HoldingFormState) {
        form = transform(form)
        localError = null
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
                    Text(
                        text = if (isEdit) "Edit holding" else "Add a holding",
                        style = FinTitleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = if (isEdit) {
                            "Type: ${original?.displayType?.replaceFirstChar { it.uppercase() }}"
                        } else {
                            "Accounts, deposits and manually valued assets"
                        },
                        style = FinBodyMedium,
                        color = colors.textSecondary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textSecondary)
                }
            }

            if (!isEdit) {
                FormLabel("TYPE")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MANUAL_HOLDING_TYPES.forEach { option ->
                        FinPillChip(
                            label = option.label,
                            selected = form.holdingType == option.value,
                            onClick = { update { it.copy(holdingType = option.value) } },
                        )
                    }
                }
            }

            FormInput(
                value = form.nickname,
                onChange = { value -> update { it.copy(nickname = value) } },
                label = "Nickname",
                placeholder = if (form.isCreditCard) "e.g. Axis Select CC" else "e.g. Axis Salary Account",
            )

            if (!isEdit) {
                FormLabel("CURRENCY")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CURRENCY_OPTIONS.forEach { option ->
                        FinPillChip(
                            label = option,
                            selected = form.currency == option,
                            onClick = { update { it.copy(currency = option) } },
                        )
                    }
                }
            }

            if (form.showInstitution) {
                FormInput(
                    value = form.institution,
                    onChange = { value -> update { it.copy(institution = value) } },
                    label = if (form.isRetirement) "Bank / POP (optional)" else "Bank / Institution (optional)",
                )
            }

            if (form.isBank) {
                FormSection("ACCOUNT DETAILS") {
                    FormInput(
                        value = form.accountNumber,
                        onChange = { value ->
                            update { it.copy(accountNumber = value.filter { ch -> ch.isDigit() }) }
                        },
                        label = "Account number (optional)",
                        keyboardType = KeyboardType.Number,
                    )
                    FormInput(
                        value = form.ifscCode,
                        onChange = { value ->
                            update { it.copy(ifscCode = value.uppercase().take(11)) }
                        },
                        label = "IFSC code (optional)",
                    )
                }
            }

            if (form.isCreditCard) {
                FormSection("CREDIT CARD DETAILS") {
                    FormInput(
                        value = form.last4,
                        onChange = { value ->
                            update { it.copy(last4 = value.filter { ch -> ch.isDigit() }.take(4)) }
                        },
                        label = "Last 4 digits",
                        keyboardType = KeyboardType.Number,
                    )
                    FormInput(
                        value = form.creditLimit,
                        onChange = { value -> update { it.copy(creditLimit = value) } },
                        label = "Credit limit (₹)",
                        keyboardType = KeyboardType.Decimal,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.sm)) {
                        FormInput(
                            value = form.statementDay,
                            onChange = { value -> update { it.copy(statementDay = value.filter { ch -> ch.isDigit() }) } },
                            label = "Statement day",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        FormInput(
                            value = form.dueDays,
                            onChange = { value -> update { it.copy(dueDays = value.filter { ch -> ch.isDigit() }) } },
                            label = "Due days after",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (form.isWallet) {
                FormSection("WALLET DETAILS") {
                    FormInput(
                        value = form.last4,
                        onChange = { value ->
                            update { it.copy(last4 = value.filter { ch -> ch.isDigit() }.take(4)) }
                        },
                        label = "Card last 4 (optional)",
                        keyboardType = KeyboardType.Number,
                    )
                }
            }

            if (form.isFd) {
                FormSection("FIXED DEPOSIT DETAILS") {
                    FormInput(
                        value = form.accountNumber,
                        onChange = { value -> update { it.copy(accountNumber = value) } },
                        label = "FD / receipt number (optional)",
                    )
                    FormInput(
                        value = form.principalAmount,
                        onChange = { value -> update { it.copy(principalAmount = value) } },
                        label = "Principal amount (₹)",
                        keyboardType = KeyboardType.Decimal,
                    )
                    FormInput(
                        value = form.interestRate,
                        onChange = { value -> update { it.copy(interestRate = value) } },
                        label = "Interest rate (% p.a.)",
                        keyboardType = KeyboardType.Decimal,
                    )
                    FormInput(
                        value = form.startDate,
                        onChange = { value -> update { it.copy(startDate = value) } },
                        label = "Start date (YYYY-MM-DD)",
                    )
                    FormInput(
                        value = form.maturityDate,
                        onChange = { value -> update { it.copy(maturityDate = value) } },
                        label = "Maturity date (YYYY-MM-DD)",
                    )
                }
            }

            if (form.isPpf) {
                FormSection("PPF DETAILS") {
                    FormInput(
                        value = form.accountNumber,
                        onChange = { value -> update { it.copy(accountNumber = value) } },
                        label = "PPF account number (optional)",
                    )
                    FormInput(
                        value = form.openingDate,
                        onChange = { value -> update { it.copy(openingDate = value) } },
                        label = "Opening date (YYYY-MM-DD)",
                    )
                }
            }

            if (form.isNps) {
                FormSection("NPS DETAILS") {
                    FormInput(
                        value = form.accountNumber,
                        onChange = { value -> update { it.copy(accountNumber = value) } },
                        label = "PRAN (optional)",
                        keyboardType = KeyboardType.Number,
                    )
                    FormInput(
                        value = form.schemeCode,
                        onChange = { value -> update { it.copy(schemeCode = value.uppercase()) } },
                        label = "Scheme code (npsnav.in)",
                    )
                    FormLabel("TIER")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FinPillChip(
                            label = "Tier I",
                            selected = form.tier == "Tier I",
                            onClick = { update { it.copy(tier = "Tier I") } },
                        )
                        FinPillChip(
                            label = "Tier II",
                            selected = form.tier == "Tier II",
                            onClick = { update { it.copy(tier = "Tier II") } },
                        )
                    }
                    FormInput(
                        value = form.units,
                        onChange = { value -> update { it.copy(units = value) } },
                        label = "Units",
                        keyboardType = KeyboardType.Decimal,
                    )
                    FormInput(
                        value = form.investedValue,
                        onChange = { value -> update { it.copy(investedValue = value) } },
                        label = "Total invested (₹, optional)",
                        keyboardType = KeyboardType.Decimal,
                    )
                }
            }

            if (form.isLiveManual) {
                FormSection("LIVE PRICE DETAILS") {
                    if (form.holdingType == "mutual_fund") {
                        FormInput(
                            value = form.schemeCode,
                            onChange = { value -> update { it.copy(schemeCode = value) } },
                            label = "Scheme code (optional)",
                        )
                    }
                    FormInput(
                        value = form.tradingSymbol,
                        onChange = { value -> update { it.copy(tradingSymbol = value.uppercase()) } },
                        label = if (form.holdingType == "crypto") "Symbol (e.g. BTC)" else "Trading symbol",
                    )
                    FormInput(
                        value = form.quantity,
                        onChange = { value -> update { it.copy(quantity = value) } },
                        label = "Quantity",
                        keyboardType = KeyboardType.Decimal,
                    )
                    FormInput(
                        value = form.investedValue,
                        onChange = { value -> update { it.copy(investedValue = value) } },
                        label = "Invested amount (optional)",
                        keyboardType = KeyboardType.Decimal,
                    )
                    Text(
                        text = "Quantity plus a symbol is live-priced unless a connector already owns this holding.",
                        style = FinBodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }

            if (form.isGold) {
                FormSection("GOLD / SILVER DETAILS") {
                    FormLabel("METAL")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FinPillChip(
                            label = "Gold",
                            selected = form.metal == "gold",
                            onClick = { update { it.copy(metal = "gold") } },
                        )
                        FinPillChip(
                            label = "Silver",
                            selected = form.metal == "silver",
                            onClick = { update { it.copy(metal = "silver") } },
                        )
                    }
                    FormInput(
                        value = form.quantityGrams,
                        onChange = { value -> update { it.copy(quantityGrams = value) } },
                        label = "Quantity (grams)",
                        keyboardType = KeyboardType.Decimal,
                    )
                    FormInput(
                        value = form.investedValue,
                        onChange = { value -> update { it.copy(investedValue = value) } },
                        label = "Invested amount (₹, optional)",
                        keyboardType = KeyboardType.Decimal,
                    )
                    FormInput(
                        value = form.platform,
                        onChange = { value -> update { it.copy(platform = value) } },
                        label = "Platform / brand (optional)",
                    )
                    FormLabel("PURITY")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("24K", "22K", "18K", "999", "Other").forEach { option ->
                            FinPillChip(
                                label = option,
                                selected = form.purity == option,
                                onClick = { update { it.copy(purity = option) } },
                            )
                        }
                    }
                    FormLabel("FORM")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Digital", "Jewellery", "Coins", "Bar", "SGB", "Other").forEach { option ->
                            FinPillChip(
                                label = option,
                                selected = form.formType == option,
                                onClick = { update { it.copy(formType = option) } },
                            )
                        }
                    }
                    FormInput(
                        value = form.purchaseDate,
                        onChange = { value -> update { it.copy(purchaseDate = value) } },
                        label = "Purchase date (YYYY-MM-DD)",
                    )
                }
            }

            if (!isEdit) {
                FormInput(
                    value = form.balanceInput,
                    onChange = { value -> update { it.copy(balanceInput = value) } },
                    label = "Current balance / value (optional)",
                    keyboardType = KeyboardType.Decimal,
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Active", style = FinBodyMedium, color = colors.textPrimary)
                        Text(
                            "Inactive holdings stay in history but are hidden from summaries.",
                            style = FinBodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                    Switch(
                        checked = form.isActive,
                        onCheckedChange = { value -> update { it.copy(isActive = value) } },
                    )
                }
            }

            val shownError = localError ?: errorMessage
            if (shownError != null) {
                Text(shownError, style = FinBodyMedium, color = colors.loss)
            }

            Button(
                onClick = {
                    val error = form.validate()
                    if (error != null) {
                        localError = error
                    } else {
                        localError = null
                        onSave(form)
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
                    Text(if (isEdit) "Save changes" else "Add holding")
                }
            }
        }
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(
        text = text,
        style = FinLabelSmall,
        color = FinTheme.colors.textSecondary,
    )
}

@Composable
private fun FormSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = FinTheme.colors
    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
    FormLabel(title)
    Column(verticalArrangement = Arrangement.spacedBy(FinSpacing.sm), content = content)
}

@Composable
private fun FormInput(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    placeholder: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = placeholder?.let { hint -> { Text(hint) } },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth(),
    )
}
