package com.finsure.mobile.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.data.model.ProviderCardDto

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HubSheet(
    userName: String,
    serverUrl: String,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onChangeServer: (String) -> Unit,
    onLoggedOut: () -> Unit,
    onDismiss: () -> Unit,
    viewModel: HubViewModel = hiltViewModel(),
) {
    val colors = FinTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showServerDialog by rememberSaveable { mutableStateOf(false) }
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }

    val host = serverUrl.removePrefix("https://").removePrefix("http://").trimEnd('/')

    LaunchedEffect(Unit) { viewModel.refresh() }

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
                .padding(horizontal = FinSpacing.xl, vertical = FinSpacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val initial = userName.firstOrNull()?.uppercaseChar()?.toString() ?: "F"
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceSecondary),
                ) {
                    Text(initial, style = FinTitleMedium, color = colors.textPrimary)
                }
                Spacer(modifier = Modifier.width(FinSpacing.md))
                Column {
                    Text(
                        text = userName.ifBlank { "FinOS Account" },
                        style = FinTitleMedium,
                        color = colors.textPrimary,
                    )
                    Text("FinOS Hub & Settings", style = FinBodyMedium, color = colors.textSecondary)
                }
            }

            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

            PreferenceRow(
                title = "Dark Mode",
                subtitle = "Obsidian Bento palette",
                checked = isDarkTheme,
                onCheckedChange = onToggleDarkTheme,
            )
            PreferenceRow(
                title = "Privacy Blur",
                subtitle = "Blur sensitive balances",
                checked = state.isPrivacyMasked,
                onCheckedChange = { viewModel.togglePrivacy() },
            )

            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = colors.brandPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("SERVER", style = FinLabelSmall, color = colors.textMuted)
                    Text(
                        text = host.ifBlank { "Not configured" },
                        style = FinBodyMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { showServerDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Change server",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Hub,
                    contentDescription = null,
                    tint = colors.brandPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("FINOS CONNECTIONS", style = FinLabelSmall, color = colors.textSecondary)
            }

            if (state.providers.isEmpty()) {
                Text(
                    text = if (state.isLoading) "Loading connectors…" else "No external connectors configured.",
                    style = FinBodyMedium,
                    color = colors.textSecondary,
                )
            } else {
                state.providers.forEach { provider: ProviderCardDto ->
                    val activeCount = provider.connections.size
                    val statusLabel = when {
                        activeCount > 0 -> "$activeCount active"
                        provider.configured -> "Not linked"
                        else -> "Not configured"
                    }
                    Surface(
                        color = colors.surfaceSecondary,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.displayName, style = FinBodyLarge, color = colors.textPrimary)
                                Text(
                                    text = provider.connections.firstOrNull()?.externalAccount
                                        ?: provider.description.ifBlank { "OAuth connector" },
                                    style = FinBodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = statusLabel,
                                style = FinLabelSmall,
                                color = if (activeCount > 0) colors.gain else colors.textMuted,
                            )
                        }
                    }
                }
            }

            if (state.categories.isNotEmpty()) {
                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                Text("ACTIVE CATEGORIES", style = FinLabelSmall, color = colors.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.categories.take(16).forEach { category ->
                        Surface(
                            color = colors.surfaceSecondary,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = category,
                                style = FinLabelSmall,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(FinSpacing.sm))

            Button(
                onClick = { showSignOutDialog = true },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.lossSubtle,
                    contentColor = colors.loss,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", style = FinBodyLarge)
            }

            Spacer(modifier = Modifier.height(FinSpacing.xl))
        }
    }

    if (showServerDialog) {
        ServerUrlDialog(
            currentUrl = serverUrl,
            onDismiss = { showServerDialog = false },
            onConfirm = { url ->
                showServerDialog = false
                onChangeServer(url)
            },
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = colors.surfacePrimary,
            title = { Text("Sign out?", style = FinTitleMedium) },
            text = {
                Text(
                    "You'll need to sign in again to see your data.",
                    style = FinBodyMedium,
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onLoggedOut()
                    },
                ) {
                    Text("Sign out", color = colors.loss)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun PreferenceRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = FinTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Text(title, style = FinBodyLarge, color = colors.textPrimary)
            Text(subtitle, style = FinBodyMedium, color = colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
