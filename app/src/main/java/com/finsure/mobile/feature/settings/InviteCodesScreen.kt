package com.finsure.mobile.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.model.InviteCodeDto
import com.finsure.mobile.data.repository.AdminBackupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InviteCodesViewModel @Inject constructor(
    private val repo: AdminBackupRepository,
) : ViewModel() {
    var signupsEnabled by mutableStateOf(true)
        private set
    var codes by mutableStateOf<List<InviteCodeDto>>(emptyList())
        private set
    var createdCode by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            repo.signupSettings().onSuccess { signupsEnabled = it.signupsEnabled }
            repo.inviteCodes()
                .onSuccess { codes = it }
                .onFailure { error = it.userMessage() }
        }
    }

    fun toggleSignups(enabled: Boolean) {
        viewModelScope.launch {
            error = null
            repo.setSignupsEnabled(enabled)
                .onSuccess {
                    signupsEnabled = it.signupsEnabled
                    message = if (enabled) "Signups turned ON" else "Signups turned OFF"
                }
                .onFailure { error = it.userMessage() }
        }
    }

    fun generate(label: String, maxUses: Int, expiresDays: Int) {
        viewModelScope.launch {
            error = null
            repo.createInvite(label, maxUses, expiresDays)
                .onSuccess {
                    createdCode = it.code
                    message = "Invite code created — copy it now"
                    refresh()
                }
                .onFailure { error = it.userMessage() }
        }
    }

    fun revoke(id: String) {
        viewModelScope.launch {
            error = null
            repo.revokeInvite(id)
                .onSuccess {
                    message = "Invite code revoked"
                    refresh()
                }
                .onFailure { error = it.userMessage() }
        }
    }

    fun clearBanner() {
        message = null
        error = null
    }
}

@Composable
fun InviteCodesScreen(
    onBack: () -> Unit,
    viewModel: InviteCodesViewModel = hiltViewModel(),
) {
    val colors = FinTheme.colors
    val adaptive = com.finsure.mobile.core.adaptive.LocalFinAdaptive.current
    val context = LocalContext.current
    var label by remember { mutableStateOf("") }
    var maxUsesText by remember { mutableStateOf("5") }
    var daysText by remember { mutableStateOf("7") }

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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Invite Codes", style = FinTitleLarge, color = colors.textPrimary)
                }
            }

            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow New Signups", style = FinBodyLarge, color = colors.textPrimary)
                            Text(
                                "Master switch — turns signups on/off without editing .env",
                                style = FinBodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                        Switch(
                            checked = viewModel.signupsEnabled,
                            onCheckedChange = viewModel::toggleSignups,
                        )
                    }
                }
            }

            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text("GENERATE INVITE CODE", style = FinLabelSmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(FinSpacing.sm))
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Label (e.g. Friends)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(FinSpacing.sm))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = maxUsesText,
                            onValueChange = { maxUsesText = it.filter(Char::isDigit) },
                            label = { Text("Max uses") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = daysText,
                            onValueChange = { daysText = it.filter(Char::isDigit) },
                            label = { Text("Days valid") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(FinSpacing.md))
                    Button(
                        onClick = {
                            val uses = maxUsesText.toIntOrNull()?.coerceIn(1, 500) ?: 5
                            val days = daysText.toIntOrNull()?.coerceIn(1, 365) ?: 7
                            viewModel.generate(label, uses, days)
                            label = ""
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Generate Code")
                    }

                    viewModel.createdCode?.let { raw ->
                        Spacer(modifier = Modifier.height(FinSpacing.md))
                        Surface(
                            color = colors.surfaceSecondary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(raw, style = FinBodyLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(
                                            ClipData.newPlainText("FinSure Invite Code", raw),
                                        )
                                    },
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.brandPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (viewModel.error != null || viewModel.message != null) {
                item {
                    val isErr = viewModel.error != null
                    Surface(
                        color = if (isErr) colors.lossSubtle else colors.gainSubtle,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text(
                                text = viewModel.error ?: viewModel.message.orEmpty(),
                                style = FinBodyMedium,
                                color = if (isErr) colors.loss else colors.gain,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = viewModel::clearBanner) { Text("OK", style = FinLabelSmall) }
                        }
                    }
                }
            }

            items(viewModel.codes, key = { it.id }) { inv ->
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${inv.codePrefix}••••" + (inv.label?.let { " · $it" } ?: ""),
                                style = FinTitleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "${inv.status.uppercase()} · ${inv.useCount}/${inv.maxUses} used",
                                style = FinLabelSmall,
                                color = if (inv.status == "active") colors.gain else colors.textMuted,
                            )
                        }
                        if (inv.status == "active") {
                            IconButton(onClick = { viewModel.revoke(inv.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Revoke", tint = colors.loss)
                            }
                        }
                    }
                }
            }
        }
    }
}
