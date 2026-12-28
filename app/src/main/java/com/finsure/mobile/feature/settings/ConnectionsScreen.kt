package com.finsure.mobile.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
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
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.core.util.RefreshOnResume
import com.finsure.mobile.data.model.ConnectionReadDto

@Composable
fun ConnectionsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val colors = FinTheme.colors
    val adaptive = com.finsure.mobile.core.adaptive.LocalFinAdaptive.current
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDisconnect by remember { mutableStateOf<ConnectionReadDto?>(null) }

    RefreshOnResume { viewModel.refresh() }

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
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
                    Text("Connections", style = FinTitleLarge, color = colors.textPrimary)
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

            if (state.providers.isEmpty()) {
                item {
                    BentoCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (state.isLoading) "Loading providers…" else "No connectors configured on this server.",
                            style = FinBodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
            } else {
                items(state.providers, key = { it.key }) { provider ->
                    BentoCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.displayName, style = FinTitleMedium, color = colors.textPrimary)
                                if (provider.description.isNotBlank()) {
                                    Text(provider.description, style = FinBodyMedium, color = colors.textSecondary)
                                }
                            }
                            Text(
                                text = if (provider.connections.isNotEmpty()) "${provider.connections.size} active" else "Not linked",
                                style = FinLabelSmall,
                                color = if (provider.connections.isNotEmpty()) colors.gain else colors.textMuted,
                            )
                        }

                        if (provider.connections.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(FinSpacing.md))
                            provider.connections.forEachIndexed { idx, conn ->
                                val isBusy = state.busyId == conn.id
                                val (syncLabel, _) = CurrencyFormatter.formatRelativeSync(conn.lastSyncedAt)
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = conn.externalAccount ?: conn.provider,
                                                style = FinBodyLarge,
                                                color = colors.textPrimary,
                                            )
                                            Text(
                                                text = "${conn.status.uppercase()} · $syncLabel",
                                                style = FinLabelSmall,
                                                color = if (conn.status == "error") colors.loss else colors.textSecondary,
                                            )
                                            if (!conn.lastError.isNullOrBlank()) {
                                                Text(
                                                    text = conn.lastError,
                                                    style = FinBodyMedium,
                                                    color = colors.loss,
                                                )
                                            }
                                        }
                                        if (isBusy) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        } else {
                                            IconButton(onClick = { viewModel.syncConnection(conn.id) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Sync,
                                                    contentDescription = "Sync now",
                                                    tint = colors.brandPrimary,
                                                )
                                            }
                                            IconButton(onClick = { confirmDisconnect = conn }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Disconnect",
                                                    tint = colors.loss,
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Auto-Sync", style = FinBodyMedium, color = colors.textSecondary)
                                        Switch(
                                            checked = conn.autoSync,
                                            enabled = !isBusy,
                                            onCheckedChange = { viewModel.toggleAutoSync(conn.id, it) },
                                        )
                                    }
                                }
                                if (idx < provider.connections.lastIndex) {
                                    HorizontalDivider(
                                        color = colors.borderSubtle,
                                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "Investment Connectors",
                    style = FinTitleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = FinSpacing.sm),
                )
            }

            val connectorDefs = listOf(
                Triple("groww", "Groww", "Stocks & mutual funds (TOTP API)"),
                Triple("mfcentral", "MFCentral", "CAS mutual fund sync"),
                Triple("zerodha", "Zerodha (Kite)", "Stocks, ETFs & Coin mutual funds"),
            )
            items(connectorDefs, key = { it.first }) { (key, label, desc) ->
                val status = state.connectors[key]
                val isBusy = state.busyId == "conn_$key"
                val isZerodhaExpired = key == "zerodha" && state.zerodhaSessionExpired
                val statusText = when {
                    isZerodhaExpired -> "Session expired"
                    status?.tokenConnected == true -> "Connected"
                    status?.configured == true && key == "groww" -> "Configured"
                    status?.configured == true -> "Login required"
                    else -> "Not configured"
                }
                val statusColor = when {
                    isZerodhaExpired -> colors.loss
                    status?.tokenConnected == true || (status?.configured == true && key == "groww") -> colors.gain
                    status?.configured == true -> colors.textPrimary
                    else -> colors.textMuted
                }
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = FinTitleMedium, color = colors.textPrimary)
                            Text(
                                buildString {
                                    append(desc)
                                    if (status != null && status.holdingsCount > 0) {
                                        append(" · ${status.holdingsCount} holdings")
                                    }
                                    if (!status?.panMasked.isNullOrBlank()) {
                                        append(" · PAN ${status.panMasked}")
                                    }
                                },
                                style = FinBodyMedium,
                                color = colors.textSecondary,
                            )
                            if (status?.lastSyncedAt != null) {
                                val (syncLabel, _) = CurrencyFormatter.formatRelativeSync(status.lastSyncedAt)
                                Text("Last sync: $syncLabel", style = FinLabelSmall, color = colors.textMuted)
                            }
                        }
                        Text(statusText, style = FinLabelSmall, color = statusColor)
                    }
                    if (status?.configured == true) {
                        Spacer(modifier = Modifier.height(FinSpacing.sm))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                if (key == "zerodha") {
                                    TextButton(
                                        onClick = {
                                            viewModel.signInToZerodha { loginUrl ->
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(loginUrl))
                                                context.startActivity(intent)
                                            }
                                        },
                                    ) {
                                        Text(
                                            text = if (isZerodhaExpired || !status.tokenConnected) "Sign in to Kite" else "Reconnect",
                                            color = if (isZerodhaExpired || !status.tokenConnected) colors.brandPrimary else colors.textSecondary,
                                        )
                                    }
                                }
                                if (key == "groww" || (status.tokenConnected && !isZerodhaExpired)) {
                                    TextButton(onClick = { viewModel.syncConnector(key, label) }) {
                                        Text("Sync now", color = colors.brandPrimary)
                                    }
                                }
                                TextButton(onClick = { viewModel.disconnectConnector(key, label) }) {
                                    Text("Disconnect", color = colors.loss)
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Configure credentials in FinSureUI web → Settings → Connections.",
                            style = FinLabelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }
        }
    }

    confirmDisconnect?.let { conn ->
        AlertDialog(
            onDismissRequest = { confirmDisconnect = null },
            containerColor = colors.surfacePrimary,
            title = { Text("Disconnect ${conn.externalAccount ?: conn.provider}?", style = FinTitleMedium) },
            text = {
                Text(
                    "Existing transactions stay in FinOS, but automatic sync will stop.",
                    style = FinBodyMedium,
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDisconnect = null
                        viewModel.disconnectConnection(conn.id)
                    },
                ) {
                    Text("Disconnect", color = colors.loss)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDisconnect = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}
