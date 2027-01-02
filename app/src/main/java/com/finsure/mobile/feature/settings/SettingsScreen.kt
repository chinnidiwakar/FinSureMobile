package com.finsure.mobile.feature.settings

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import com.finsure.mobile.BuildConfig
import com.finsure.mobile.core.demo.DemoSessionState
import com.finsure.mobile.core.haptics.HapticIntensity
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.notifications.NotificationPermission
import com.finsure.mobile.core.notifications.NotificationPermissionPolicy
import com.finsure.mobile.core.notifications.NotificationPermissionStatus
import com.finsure.mobile.core.notifications.findActivity
import com.finsure.mobile.core.security.BiometricHelper
import com.finsure.mobile.core.sms.readRecentInbox
import com.finsure.mobile.core.util.RefreshOnResume
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.designsystem.TactilePullToRefreshBox
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.data.repository.ThemeMode
import kotlinx.coroutines.delay
import com.finsure.mobile.core.adaptive.AdaptiveSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    userName: String,
    userEmail: String?,
    userRole: String,
    serverUrl: String,
    isDarkTheme: Boolean,
    themeSwitchingEnabled: Boolean,
    isAmoled: Boolean,
    onToggleAmoled: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenConnections: () -> Unit,
    onOpenCategoryRules: () -> Unit,
    onOpenImportCatalog: () -> Unit = {},
    onOpenStatementVault: () -> Unit = {},
    onOpenSmsActivity: () -> Unit = {},
    onOpenInviteCodes: () -> Unit = {},
    onChangeServer: (String) -> Unit,
    onLoggedOut: () -> Unit,
    section: String = "services",
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val showAccount = section == "account"
    val showServices = !showAccount
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val adaptive = com.finsure.mobile.core.adaptive.LocalFinAdaptive.current
    val reducedMotion = com.finsure.mobile.core.designsystem.LocalReducedMotion.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val themeSwitchingAllowed by viewModel.themeSwitchingEnabled.collectAsStateWithLifecycle()
    val isPrivacyMasked by viewModel.isPrivacyMasked.collectAsStateWithLifecycle()
    val isScreenPrivacy by viewModel.isScreenPrivacy.collectAsStateWithLifecycle()
    val isBiometricLockEnabled by viewModel.isBiometricLockEnabled.collectAsStateWithLifecycle()
    val isDemo = DemoSessionState.isDemoActive
    val isHapticsEnabled by viewModel.isHapticsEnabled.collectAsStateWithLifecycle()
    val hapticIntensity by viewModel.hapticIntensity.collectAsStateWithLifecycle()
    val isSoundEnabled by viewModel.isSoundEnabled.collectAsStateWithLifecycle()
    val alertsEnabled by viewModel.alertsEnabled.collectAsStateWithLifecycle()
    val notificationsAsked by viewModel.notificationsAsked.collectAsStateWithLifecycle()

    val appContext = LocalContext.current
    val hostActivity = remember(appContext) { appContext.findActivity() }
    var notificationRefreshTick by rememberSaveable { mutableStateOf(0) }
    RefreshOnResume { notificationRefreshTick++ }

    // Hoisted so both the Notifications card and its status row can request permission.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationRefreshTick++
        if (granted) {
            viewModel.setAlertsEnabled(true)
            viewModel.showFeedback("Alerts enabled.")
        } else {
            viewModel.setAlertsEnabled(false)
            viewModel.showFeedback("Notifications are blocked. Enable them in Android settings.")
        }
    }
    val requestNotificationPermission: () -> Unit = {
        viewModel.markNotificationsAsked()
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    var showChangePassword by rememberSaveable { mutableStateOf(false) }
    var showDobSheet by rememberSaveable { mutableStateOf(false) }
    var showServerDialog by rememberSaveable { mutableStateOf(false) }
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }
    var showSmsActivity by rememberSaveable { mutableStateOf(false) }
    var showSmsToken by rememberSaveable { mutableStateOf(false) }
    var smsKeyCopied by remember { mutableStateOf(false) }
    var showFormatsDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(smsKeyCopied) {
        if (smsKeyCopied) {
            delay(2_000L)
            smsKeyCopied = false
        }
    }

    LaunchedEffect(state.feedbackMessage) {
        if (state.feedbackMessage != null) {
            delay(3_000L)
            viewModel.clearFeedback()
        }
    }


    val activeConns = state.providers.sumOf { it.connections.size }
    val host = serverUrl.removePrefix("https://").removePrefix("http://").trimEnd('/')

    TactilePullToRefreshBox(
        isRefreshing = state.isLoading,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.background(colors.bgCanvas),
    ) {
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
                    Text(if (showAccount) "You" else "Settings", style = FinTitleLarge, color = colors.textPrimary)
                }
            }

            // 1. Account & Security
            if (showAccount) item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text("ACCOUNT & SECURITY", style = FinLabelSmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(FinSpacing.md))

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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(userName.ifBlank { "FinOS User" }, style = FinBodyLarge, color = colors.textPrimary)
                            if (!userEmail.isNullOrBlank()) {
                                Text(userEmail, style = FinBodyMedium, color = colors.textSecondary)
                            }
                        }
                        Surface(
                            color = colors.surfaceSecondary,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = if (isDemo) "DEMO" else userRole.uppercase(),
                                style = FinLabelSmall,
                                color = if (isDemo) colors.warning else colors.brandPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.md),
                    )

                    SettingsNavRow(
                        icon = Icons.Rounded.Lock,
                        title = "Change Password",
                        subtitle = "Update your FinOS login password",
                        onClick = { showChangePassword = true },
                    )

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )

                    SettingsSwitchRow(
                        title = "Recents Screen Privacy",
                        subtitle = "Hide app preview in Android recents",
                        checked = isScreenPrivacy,
                        onCheckedChange = {
                            haptics.toggle(it)
                            viewModel.setScreenPrivacy(it)
                        },
                    )

                    if (!isDemo) {
                        val ctx = LocalContext.current
                        val canBio = remember { BiometricHelper.canAuthenticate(ctx) }
                        HorizontalDivider(
                            color = colors.borderSubtle,
                            modifier = Modifier.padding(vertical = FinSpacing.sm),
                        )
                        SettingsSwitchRow(
                            title = "Biometric App Lock",
                            subtitle = if (canBio) {
                                "Require fingerprint, face, or PIN when reopening"
                            } else {
                                "Set up a screen lock in Android Settings to enable"
                            },
                            checked = isBiometricLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable && !canBio) {
                                    viewModel.showFeedback("No biometric or device PIN configured on this phone.")
                                } else {
                                    haptics.toggle(enable)
                                    viewModel.setBiometricLockEnabled(enable)
                                }
                            },
                        )
                    }
                }
            }

            // 2. Appearance & Privacy
            if (showAccount) item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text("APPEARANCE & PRIVACY", style = FinLabelSmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(FinSpacing.md))

                    if (themeSwitchingAllowed) {
                        Text("Theme", style = FinBodyLarge, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(FinSpacing.sm))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.surfaceSecondary)
                                .padding(4.dp),
                        ) {
                            listOf(ThemeMode.LIGHT, ThemeMode.DARK).forEach { mode ->
                                val selected = mode == themeMode
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) colors.brandPrimary else Color.Transparent)
                                        .clickable {
                                            haptics.selection()
                                            viewModel.setThemeMode(mode)
                                        },
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = FinLabelSmall,
                                        color = if (selected) colors.brandOnPrimary else colors.textSecondary,
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = colors.borderSubtle,
                            modifier = Modifier.padding(vertical = FinSpacing.md),
                        )
                    }

                    SettingsSwitchRow(
                        title = "AMOLED Black",
                        subtitle = if (isDarkTheme) {
                            "True black for OLED screens and deeper contrast"
                        } else {
                            "Applies in dark mode"
                        },
                        checked = isAmoled,
                        enabled = isDarkTheme,
                        onCheckedChange = {
                            haptics.toggle(it)
                            onToggleAmoled(it)
                        },
                    )

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.md),
                    )

                    SettingsSwitchRow(
                        title = "Privacy Blur",
                        subtitle = "Blur balances across all screens",
                        checked = isPrivacyMasked,
                        onCheckedChange = {
                            haptics.toggle(it)
                            viewModel.setPrivacyMasked(it)
                        },
                    )

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.md),
                    )

                    SettingsSwitchRow(
                        title = "Tactile Haptics",
                        subtitle = "Physical feedback for gestures & confirmations",
                        checked = isHapticsEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.setHapticsEnabled(enabled)
                            if (enabled) haptics.success()
                        },
                    )

                    if (isHapticsEnabled) {
                        Spacer(modifier = Modifier.height(FinSpacing.md))
                        Text("Haptic Feel", style = FinBodyMedium, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(FinSpacing.sm))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.surfaceSecondary)
                                .padding(4.dp),
                        ) {
                            HapticIntensity.entries.forEach { level ->
                                val selected = level == hapticIntensity
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) colors.brandPrimary else Color.Transparent)
                                        .clickable {
                                            haptics.mediumTap()
                                            viewModel.setHapticIntensity(level)
                                        },
                                ) {
                                    Text(
                                        text = level.label,
                                        style = FinLabelSmall,
                                        color = if (selected) colors.brandOnPrimary else colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.md),
                    )

                    SettingsSwitchRow(
                        title = "Sound Effects",
                        subtitle = "Optional subtle audio chimes (respects silent mode)",
                        checked = isSoundEnabled,
                        onCheckedChange = { enabled ->
                            haptics.toggle(enabled)
                            viewModel.setSoundEnabled(enabled)
                        },
                    )

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )

                    val motionContext = LocalContext.current
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching {
                                    motionContext.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                }
                            }
                            .padding(vertical = 4.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Reduced Motion", style = FinBodyLarge, color = colors.textPrimary)
                            Text(
                                text = "Turns off extra animations & transitions when Android's animation scale is reduced. Tap to open Accessibility settings.",
                                style = FinBodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                        Surface(
                            color = if (reducedMotion) colors.gainSubtle else colors.bgCanvas,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = if (reducedMotion) "On" else "Off",
                                style = FinLabelSmall,
                                color = if (reducedMotion) colors.gain else colors.textMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // 3. Notifications (Android 13+ runtime permission + app toggle)
            if (showAccount) item {
                val notificationStatus = remember(notificationRefreshTick, notificationsAsked, alertsEnabled, hostActivity) {
                    NotificationPermission.status(appContext, hostActivity, notificationsAsked)
                }
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text("NOTIFICATIONS", style = FinLabelSmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(FinSpacing.md))

                    SettingsSwitchRow(
                        title = "Alerts & reminders",
                        subtitle = "Statement, transaction and bill-due notifications",
                        checked = alertsEnabled,
                        onCheckedChange = { enable ->
                            haptics.toggle(enable)
                            if (!enable) {
                                viewModel.setAlertsEnabled(false)
                                viewModel.showFeedback("Alerts turned off.")
                            } else if (
                                NotificationPermissionPolicy.needsRuntimeRequest(Build.VERSION.SDK_INT) &&
                                !NotificationPermission.runtimeGranted(appContext)
                            ) {
                                if (NotificationPermission.isPermanentlyDenied(appContext, hostActivity, notificationsAsked)) {
                                    viewModel.markNotificationsAsked()
                                    NotificationPermission.openAppNotificationSettings(appContext)
                                    viewModel.showFeedback("Enable notifications for FinSure in Android settings.")
                                } else {
                                    requestNotificationPermission()
                                }
                            } else {
                                viewModel.setAlertsEnabled(true)
                                if (!NotificationPermission.areNotificationsEnabled(appContext)) {
                                    // Pre-33 (or revoked app-level switch): guide to system settings.
                                    viewModel.showFeedback("Notifications are disabled for FinSure in Android settings.")
                                }
                            }
                        },
                    )

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )

                    val (statusTitle, statusSubtitle, statusOk) = when (notificationStatus) {
                        NotificationPermissionStatus.ALLOWED -> Triple(
                            "Notifications allowed",
                            "FinSure can post statement, transaction and bill alerts",
                            true,
                        )
                        NotificationPermissionStatus.NOT_ALLOWED -> Triple(
                            "Notifications not allowed",
                            "Tap to allow alerts from FinSure",
                            false,
                        )
                        NotificationPermissionStatus.BLOCKED -> Triple(
                            "Notifications blocked",
                            "Tap to open Android notification settings",
                            false,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                when (notificationStatus) {
                                    NotificationPermissionStatus.ALLOWED ->
                                        viewModel.showFeedback("Notifications are allowed.")
                                    NotificationPermissionStatus.NOT_ALLOWED ->
                                        requestNotificationPermission()
                                    NotificationPermissionStatus.BLOCKED -> {
                                        viewModel.markNotificationsAsked()
                                        NotificationPermission.openAppNotificationSettings(appContext)
                                    }
                                }
                            }
                            .padding(vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = if (statusOk) colors.gain else colors.warning,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(FinSpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(statusTitle, style = FinBodyLarge, color = colors.textPrimary)
                            Text(statusSubtitle, style = FinBodyMedium, color = colors.textSecondary)
                        }
                        Surface(
                            color = if (statusOk) colors.gainSubtle else colors.bgCanvas,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = if (statusOk) "Active" else "Action",
                                style = FinLabelSmall,
                                color = if (statusOk) colors.gain else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            if (showAccount) item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text("STATEMENT UNLOCK", style = FinLabelSmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(FinSpacing.sm))
                    SettingsNavRow(
                        icon = Icons.Rounded.Key,
                        title = "Statement Passwords (DOB)",
                        subtitle = if (state.hasDob) "DOB configured for PDF unlocking" else "Not set",
                        onClick = { showDobSheet = true },
                    )
                }
            }

            // 4. Connections & Data
            if (showServices) item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text("CONNECTIONS & DATA", style = FinLabelSmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(FinSpacing.sm))

                    SettingsNavRow(
                        icon = Icons.Rounded.Hub,
                        title = "Connections & Sync",
                        subtitle = if (activeConns > 0) "$activeConns active integration(s)" else "Manage Gmail & broker connectors",
                        onClick = onOpenConnections,
                    )

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )

                    SettingsNavRow(
                        icon = Icons.Rounded.Category,
                        title = "Category Rules",
                        subtitle = "${state.rules.size} rule(s) active",
                        onClick = onOpenCategoryRules,
                    )

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )

                    SettingsNavRow(
                        icon = Icons.Rounded.Category,
                        title = "Import and merchants",
                        subtitle = "CSV review, merchant history, and custom categories",
                        onClick = onOpenImportCatalog,
                    )

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )

                    SettingsNavRow(
                        icon = Icons.Rounded.Category,
                        title = "Statement Vault",
                        subtitle = "Private statement archive — assign, download or delete",
                        onClick = onOpenStatementVault,
                    )

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )

                    val context = LocalContext.current
                    val autoForwardSms by viewModel.isAutoForwardSms.collectAsStateWithLifecycle()
                    val receiveSmsPermission = rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestPermission(),
                    ) { granted ->
                        if (granted) viewModel.setAutoForwardSms(true) else viewModel.onSmsPermissionDenied()
                    }
                    SettingsSwitchRow(
                        title = "Auto-forward bank SMS",
                        subtitle = "Automatically send incoming bank alerts to FinOS (OTPs stay on device)",
                        checked = autoForwardSms,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                viewModel.setAutoForwardSms(false)
                            } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) ==
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                viewModel.setAutoForwardSms(true)
                            } else {
                                receiveSmsPermission.launch(Manifest.permission.RECEIVE_SMS)
                            }
                        },
                    )

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )

                    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    var batteryRefreshTick by rememberSaveable { mutableStateOf(0) }
                    RefreshOnResume { batteryRefreshTick++ }
                    val batteryUnrestricted = remember(batteryRefreshTick) {
                        powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
                    }
                    val receiveGranted = remember(batteryRefreshTick) {
                        ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) ==
                            PackageManager.PERMISSION_GRANTED
                    }
                    val allReady = receiveGranted && batteryUnrestricted
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!batteryUnrestricted) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            },
                                        )
                                    }
                                } else if (!receiveGranted) {
                                    receiveSmsPermission.launch(Manifest.permission.RECEIVE_SMS)
                                } else {
                                    viewModel.showFeedback("Background SMS is active and unrestricted.")
                                }
                            }
                            .padding(vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sms,
                            contentDescription = null,
                            tint = if (allReady) colors.gain else colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Background SMS & Battery", style = FinBodyLarge, color = colors.textPrimary)
                            Text(
                                text = buildString {
                                    append(if (receiveGranted) "SMS listener: allowed" else "SMS listener: not granted")
                                    append(" · ")
                                    append(if (batteryUnrestricted) "Battery: unrestricted" else "Tap to allow unrestricted")
                                },
                                style = FinBodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                        Surface(
                            color = if (allReady) colors.gainSubtle else colors.bgCanvas,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = if (allReady) "Active" else "Action",
                                style = FinLabelSmall,
                                color = if (allReady) colors.gain else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )

                    val smsPermission = rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestPermission(),
                    ) { granted ->
                        if (granted) viewModel.retryRecentSms(context) else viewModel.onSmsPermissionDenied()
                    }
                    SettingsNavRow(
                        icon = Icons.Rounded.Sms,
                        title = "Retry last 7 days SMS",
                        subtitle = if (state.isRetryingSms) {
                            "Sending…"
                        } else {
                            "Re-send your bank SMS to FinOS"
                        },
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                viewModel.retryRecentSms(context)
                            } else {
                                smsPermission.launch(Manifest.permission.READ_SMS)
                            }
                        },
                    )
                    // The ask, in plain words, right where the permission is requested.
                    Text(
                        "Reads your recent SMS on this tap only, and sends just the ones from bank senders to your own FinOS server.",
                        style = FinLabelSmall,
                        color = colors.textMuted,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                    )

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )

                    SettingsNavRow(
                        icon = Icons.Rounded.Sms,
                        title = "SMS Activity Log",
                        subtitle = "Open full screen to inspect parsed, skipped & failed SMS",
                        onClick = onOpenSmsActivity,
                    )

                    if (state.cachedSmsToken != null) {
                        HorizontalDivider(
                            color = colors.borderSubtle,
                            modifier = Modifier.padding(vertical = FinSpacing.sm),
                        )
                        val tok = state.cachedSmsToken!!
                        val maskedTok = if (tok.length > 8) "${tok.take(4)}••••${tok.takeLast(4)}" else "••••••••"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showSmsToken = !showSmsToken }
                                .padding(vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SMS Ingest Key", style = FinBodyLarge, color = colors.textPrimary)
                                Text(
                                    text = if (showSmsToken) tok else "$maskedTok (tap to reveal)",
                                    style = FinBodyMedium,
                                    color = colors.textSecondary,
                                )
                            }
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(
                                        ClipData.newPlainText("FinOS SMS Ingest Key", tok),
                                    )
                                    haptics.toggle(true)
                                    smsKeyCopied = true
                                    viewModel.showFeedback("SMS ingest key copied to clipboard.")
                                },
                            ) {
                                Icon(
                                    imageVector = if (smsKeyCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = if (smsKeyCopied) "Copied" else "Copy SMS ingest key",
                                    tint = if (smsKeyCopied) colors.gain else colors.textPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )

                    SettingsNavRow(
                        icon = Icons.Rounded.Info,
                        title = "Supported Statement Formats",
                        subtitle = "Bank PDF, CSV, XLSX & TXT formats (upload via FinSureUI web)",
                        onClick = { showFormatsDialog = true },
                    )

                    if (!isDemo) {
                        var pendingExportBytes by remember { mutableStateOf<ByteArray?>(null) }
                        val createZipLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.CreateDocument("application/zip"),
                        ) { uri ->
                            val bytes = pendingExportBytes
                            pendingExportBytes = null
                            if (uri != null && bytes != null) {
                                // SAF write happens on Dispatchers.IO in the ViewModel.
                                viewModel.saveBackupZipToUri(uri, bytes)
                            }
                        }
                        val openZipLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.OpenDocument(),
                        ) { uri ->
                            if (uri != null) {
                                // SAF read happens on Dispatchers.IO in the ViewModel.
                                viewModel.importBackupZipFromUri(uri)
                            }
                        }
                        HorizontalDivider(
                            color = colors.borderSubtle,
                            modifier = Modifier.padding(vertical = FinSpacing.sm),
                        )
                        SettingsNavRow(
                            icon = Icons.Rounded.Key,
                            title = "Export Backup (ZIP)",
                            subtitle = "Save accounts, investments, txns, bills & rules",
                            onClick = {
                                viewModel.exportBackupZip { bytes ->
                                    pendingExportBytes = bytes
                                    createZipLauncher.launch("finsure-backup-${java.time.LocalDate.now()}.zip")
                                }
                            },
                        )
                        HorizontalDivider(
                            color = colors.borderSubtle,
                            modifier = Modifier.padding(vertical = FinSpacing.sm),
                        )
                        SettingsNavRow(
                            icon = Icons.Rounded.Key,
                            title = "Restore from ZIP Backup",
                            subtitle = "Import a FinSure backup archive idempotently",
                            onClick = { openZipLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                        )
                    }
                }
            }

            if (showServices && !isDemo && userRole.equals("admin", ignoreCase = true)) item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text("HOUSEHOLD", style = FinLabelSmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(FinSpacing.md))
                    SettingsSwitchRow(
                        title = "Allow theme switching",
                        subtitle = if (themeSwitchingAllowed) {
                            "Users can switch between dark and light. Dark stays the default."
                        } else {
                            "Users have no theme toggle and stay on dark mode."
                        },
                        checked = themeSwitchingAllowed,
                        onCheckedChange = {
                            haptics.toggle(it)
                            viewModel.setThemeSwitchingEnabled(it)
                        },
                    )
                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )
                    SettingsNavRow(
                        icon = Icons.Rounded.Key,
                        title = "Invite Codes & Signups",
                        subtitle = "Generate/revoke codes & toggle signups on/off",
                        onClick = onOpenInviteCodes,
                    )
                }
            }

            // 5. Server & Diagnostics
            if (showServices) item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text("SERVER & DIAGNOSTICS", style = FinLabelSmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(FinSpacing.sm))

                    SettingsNavRow(
                        icon = Icons.Rounded.Language,
                        title = "FinOS Server",
                        subtitle = host.ifBlank { "Not configured" },
                        onClick = { showServerDialog = true },
                    )

                    HorizontalDivider(
                        color = colors.borderSubtle,
                        modifier = Modifier.padding(vertical = FinSpacing.sm),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(FinSpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("App Version", style = FinBodyLarge, color = colors.textPrimary)
                            Text(
                                "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = FinBodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }

            // Sign Out
            if (showAccount) item {
                Button(
                    onClick = { showSignOutDialog = true },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.lossSubtle,
                        contentColor = colors.loss,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isDemo) "Exit Demo Mode" else "Sign Out", style = FinBodyLarge)
                }
            }
        }

        AnimatedVisibility(
            visible = state.feedbackMessage != null || state.errorMessage != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = FinSpacing.lg, vertical = FinSpacing.md)
                .widthIn(max = 560.dp),
        ) {
            val isError = state.errorMessage != null
            Surface(
                color = colors.surfacePrimary,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (isError) colors.loss.copy(alpha = 0.45f) else colors.gain.copy(alpha = 0.45f)),
                shadowElevation = 6.dp,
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
    }

    if (showChangePassword) {
        ChangePasswordSheet(
            onDismiss = { showChangePassword = false },
            onSubmit = { current, newPwd, onErr ->
                viewModel.changePassword(
                    currentPassword = current,
                    newPassword = newPwd,
                    onSuccess = { showChangePassword = false },
                    onError = onErr,
                )
            },
        )
    }

    if (showDobSheet) {
        StatementDobSheet(
            hasDob = state.hasDob,
            onDismiss = { showDobSheet = false },
            onSave = { dob, onErr ->
                viewModel.saveDob(dob, onDone = { showDobSheet = false }, onError = onErr)
            },
            onClear = {
                viewModel.clearDob(onDone = { showDobSheet = false })
            },
        )
    }

    if (showSmsActivity) {
        AlertDialog(
            onDismissRequest = { showSmsActivity = false },
            containerColor = colors.surfacePrimary,
            title = { Text("SMS Activity Log", style = FinTitleMedium) },
            text = {
                when {
                    state.isLoadingSmsActivity -> Text("Loading recent SMS events…", style = FinBodyMedium, color = colors.textSecondary)
                    state.smsEvents.isEmpty() -> Text("No SMS ingest events found.", style = FinBodyMedium, color = colors.textSecondary)
                    else -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().height(340.dp),
                        ) {
                            items(state.smsEvents.size) { idx ->
                                val ev = state.smsEvents[idx]
                                Surface(
                                    color = colors.bgCanvas,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                ev.sender.ifBlank { "SMS" },
                                                style = FinLabelSmall,
                                                color = colors.textPrimary,
                                            )
                                            Text(
                                                ev.status,
                                                style = FinLabelSmall,
                                                color = when (ev.status) {
                                                    "parsed", "ok" -> colors.gain
                                                    "error" -> colors.loss
                                                    else -> colors.textSecondary
                                                },
                                            )
                                        }
                                        val snippet = ev.reason ?: ev.rawBody?.take(120) ?: ""
                                        if (snippet.isNotBlank()) {
                                            Text(
                                                snippet,
                                                style = FinLabelSmall,
                                                color = colors.textMuted,
                                                modifier = Modifier.padding(top = 4.dp),
                                            )
                                        }
                                        if (ev.status in listOf("skipped", "unresolved_account", "error")) {
                                            TextButton(
                                                onClick = { viewModel.retrySmsEvent(ev.id) },
                                                contentPadding = PaddingValues(0.dp),
                                            ) {
                                                Text("Retry", style = FinLabelSmall, color = colors.textPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSmsActivity = false }) {
                    Text("Close", color = colors.textPrimary)
                }
            },
        )
    }

    if (showFormatsDialog) {
        AlertDialog(
            onDismissRequest = { showFormatsDialog = false },
            containerColor = colors.surfacePrimary,
            title = { Text("Supported Statement Formats", style = FinTitleMedium) },
            text = {
                Text(
                    "• Axis Bank: Savings (PDF/CSV), Credit Card (XLSX)\n" +
                        "• HDFC Bank: Savings (TXT/PDF), CC (CSV), PPF (PDF)\n" +
                        "• SBI, Kotak, UCO: Savings (PDF)\n" +
                        "• IDBI Bank: Savings (PDF) — password is your Customer ID\n" +
                        "• YES Bank & Federal OneCard: CC Statement (PDF)\n" +
                        "• Protean NPS (PDF) & MMTC-PAMP Gold/Silver (PDF)\n" +
                        "• HDFC ERGO & LIC policy PDFs\n\n" +
                        "Upload statements in FinSureUI web → Settings → Ingest.",
                    style = FinBodyMedium,
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = { showFormatsDialog = false }) {
                    Text("Done", color = colors.textPrimary)
                }
            },
        )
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
                    "You'll need to sign in again to access your FinOS data.",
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
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = FinTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.brandPrimary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(FinSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = FinBodyLarge, color = colors.textPrimary)
            Text(
                subtitle,
                style = FinBodyMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted,
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = FinTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = FinSpacing.md)) {
            Text(
                title,
                style = FinBodyLarge,
                color = if (enabled) colors.textPrimary else colors.textMuted,
            )
            Text(subtitle, style = FinBodyMedium, color = colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangePasswordSheet(
    onDismiss: () -> Unit,
    onSubmit: (current: String, newPwd: String, onError: (String) -> Unit) -> Unit,
) {
    val colors = FinTheme.colors
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    AdaptiveSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = FinSpacing.xl, vertical = FinSpacing.md),
        ) {
            Text("Change Password", style = FinTitleMedium, color = colors.textPrimary)
            OutlinedTextField(
                value = current,
                onValueChange = { current = it; error = null },
                label = { Text("Current password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = next,
                onValueChange = { next = it; error = null },
                label = { Text("New password (min 12 characters)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = confirm,
                onValueChange = { confirm = it; error = null },
                label = { Text("Confirm new password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            if (error != null) {
                Text(error!!, style = FinBodyMedium, color = colors.loss)
            }
            Button(
                onClick = {
                    when {
                        current.isBlank() -> error = "Enter your current password"
                        next.length < 12 -> error = "New password must be at least 12 characters"
                        next != confirm -> error = "Passwords do not match"
                        else -> {
                            submitting = true
                            onSubmit(current, next) { msg ->
                                submitting = false
                                error = msg
                            }
                        }
                    }
                },
                enabled = !submitting,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (submitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Update Password")
                }
            }
            Spacer(modifier = Modifier.height(FinSpacing.md))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatementDobSheet(
    hasDob: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, onError: (String) -> Unit) -> Unit,
    onClear: () -> Unit,
) {
    val colors = FinTheme.colors
    var dob by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    AdaptiveSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = FinSpacing.xl, vertical = FinSpacing.md),
        ) {
            Text("Statement Password DOB", style = FinTitleMedium, color = colors.textPrimary)
            Text(
                text = "Stored encrypted on FinOS to auto-unlock bank and credit card statement PDFs. Raw values are never sent back to clients. Per-account password overrides (e.g. IDBI Bank Customer ID) are set in FinSureUI web → Settings.",
                style = FinBodyMedium,
                color = colors.textSecondary,
            )
            OutlinedTextField(
                value = dob,
                onValueChange = { dob = it; error = null },
                label = { Text("Date of birth (YYYY-MM-DD)") },
                placeholder = { Text("1995-08-15") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            if (error != null) {
                Text(error!!, style = FinBodyMedium, color = colors.loss)
            }
            Button(
                onClick = {
                    val trimmed = dob.trim()
                    if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(trimmed)) {
                        error = "Use YYYY-MM-DD format"
                    } else {
                        saving = true
                        onSave(trimmed) { msg ->
                            saving = false
                            error = msg
                        }
                    }
                },
                enabled = !saving,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(if (hasDob) "Update DOB" else "Save DOB")
            }
            if (hasDob) {
                OutlinedButton(
                    onClick = onClear,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, colors.loss.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                ) {
                    Text("Clear Stored DOB", color = colors.loss)
                }
            }
            Spacer(modifier = Modifier.height(FinSpacing.md))
        }
    }
}
