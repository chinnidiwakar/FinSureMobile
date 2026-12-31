package com.finsure.mobile

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.widthIn
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.adaptive.LocalFinAdaptive
import com.finsure.mobile.core.adaptive.LocalFinHinge
import com.finsure.mobile.core.adaptive.rememberFinAdaptiveLayout
import com.finsure.mobile.core.adaptive.rememberFinHingeState
import com.finsure.mobile.core.demo.DemoSessionState
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinSureTheme
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.notifications.NotificationPermission
import com.finsure.mobile.core.notifications.NotificationPermissionPolicy
import com.finsure.mobile.core.security.BiometricHelper
import com.finsure.mobile.feature.app.AppViewModel
import com.finsure.mobile.feature.app.AuthGate
import com.finsure.mobile.feature.auth.LoginScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val appViewModel: AppViewModel by viewModels()
    private var appUnlocked by mutableStateOf(false)
    private var backgrounded = false

    override fun onStop() {
        super.onStop()
        backgrounded = true
    }

    override fun onStart() {
        super.onStart()
        if (backgrounded && appViewModel.isBiometricLockEnabled.value && !DemoSessionState.isDemoActive) {
            appUnlocked = false
        }
        backgrounded = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val gate by appViewModel.gate.collectAsStateWithLifecycle()
            val isDark by appViewModel.isDarkTheme.collectAsStateWithLifecycle()
            val themeSwitchingEnabled by appViewModel.themeSwitchingEnabled.collectAsStateWithLifecycle()
            val amoledPref by appViewModel.isAmoledTheme.collectAsStateWithLifecycle()
            val screenPrivacy by appViewModel.isScreenPrivacyEnabled.collectAsStateWithLifecycle()
            val biometricEnabled by appViewModel.isBiometricLockEnabled.collectAsStateWithLifecycle()
            val hapticsEnabled by appViewModel.isHapticsEnabled.collectAsStateWithLifecycle()
            val hapticIntensity by appViewModel.hapticIntensity.collectAsStateWithLifecycle()
            val soundEnabled by appViewModel.isSoundEnabled.collectAsStateWithLifecycle()
            val serverUrl by appViewModel.serverUrl.collectAsStateWithLifecycle()
            val notificationsAsked by appViewModel.notificationsAsked.collectAsStateWithLifecycle()
            var notificationPromptDismissed by remember { mutableStateOf(false) }
            var notificationPermissionTick by remember { mutableStateOf(0) }
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                notificationPermissionTick++
                appViewModel.setAlertsEnabled(granted)
            }

            LaunchedEffect(screenPrivacy) {
                if (screenPrivacy) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val adaptive = rememberFinAdaptiveLayout()
            val hingeState = rememberFinHingeState()

            FinSureTheme(
                darkTheme = isDark,
                amoled = amoledPref,
                hapticsEnabled = hapticsEnabled,
                hapticIntensity = hapticIntensity,
                soundEnabled = soundEnabled,
            ) {
                CompositionLocalProvider(
                    LocalFinAdaptive provides adaptive,
                    LocalFinHinge provides hingeState,
                ) {
                when (val state = gate) {
                    AuthGate.Checking -> LoadingGate()
                    AuthGate.Unreachable -> UnreachableGate(
                        serverUrl = serverUrl,
                        onRetry = appViewModel::checkSession,
                        onChangeServer = appViewModel::goToLogin,
                        onEnterDemoMode = {
                            appUnlocked = true
                            appViewModel.enterDemoMode()
                        },
                    )
                    is AuthGate.Login -> LoginScreen(
                        reason = state.reason,
                        onLoginSuccess = { person ->
                            appUnlocked = true
                            appViewModel.onLoginSuccess(person)
                        },
                        onEnterDemoMode = {
                            appUnlocked = true
                            appViewModel.enterDemoMode()
                        },
                    )
                    is AuthGate.Authenticated -> {
                        val needsBiometric = biometricEnabled &&
                            !DemoSessionState.isDemoActive &&
                            !appUnlocked
                        if (needsBiometric) {
                            BiometricLockGate(
                                activity = this@MainActivity,
                                onUnlocked = { appUnlocked = true },
                                onSignOut = {
                                    appUnlocked = false
                                    appViewModel.signOut()
                                },
                            )
                        } else {
                            FinSureShell(
                                userName = state.person.name,
                                userEmail = state.person.email,
                                userRole = state.person.role,
                                serverUrl = serverUrl,
                                isDarkTheme = isDark,
                                themeSwitchingEnabled = themeSwitchingEnabled,
                                onToggleDarkTheme = appViewModel::setDarkTheme,
                                isAmoled = amoledPref,
                                onToggleAmoled = appViewModel::setAmoledTheme,
                                onChangeServer = appViewModel::changeServer,
                                onLoggedOut = {
                                    appUnlocked = false
                                    appViewModel.signOut()
                                },
                            )
                        }
                    }
                }
                }
                NotificationFirstLaunchPrompt(
                    gate = gate,
                    notificationsAsked = notificationsAsked,
                    refreshKey = notificationPermissionTick,
                    dismissed = notificationPromptDismissed,
                    onEnable = {
                        notificationPromptDismissed = true
                        // Persist before launching so the one-time prompt never reappears.
                        appViewModel.markNotificationsAsked()
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    onNotNow = {
                        notificationPromptDismissed = true
                        appViewModel.markNotificationsAsked()
                        appViewModel.setAlertsEnabled(false)
                    },
                )
            }
        }
    }
}

/**
 * One-time first authenticated launch prompt for Android 13+ notification permission.
 * Never shown in demo mode, after an earlier ask, or when permission is already granted.
 */
@Composable
private fun NotificationFirstLaunchPrompt(
    gate: AuthGate,
    notificationsAsked: Boolean,
    refreshKey: Int,
    dismissed: Boolean,
    onEnable: () -> Unit,
    onNotNow: () -> Unit,
) {
    if (gate !is AuthGate.Authenticated) return
    if (DemoSessionState.isDemoActive) return
    val context = LocalContext.current
    val runtimeGranted = remember(refreshKey) { NotificationPermission.runtimeGranted(context) }
    val needsRequest = NotificationPermissionPolicy.needsRuntimeRequest(Build.VERSION.SDK_INT)
    if (dismissed || notificationsAsked || !needsRequest || runtimeGranted) return

    AlertDialog(
        onDismissRequest = onNotNow,
        containerColor = FinTheme.colors.surfacePrimary,
        title = { Text("Turn on alerts?", style = FinTitleLarge, color = FinTheme.colors.textPrimary) },
        text = {
            Text(
                "Get notified when a new statement, transaction or bill due arrives from your FinOS server. You can change this anytime in Settings.",
                style = FinBodyMedium,
                color = FinTheme.colors.textSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onEnable) {
                Text("Enable", color = FinTheme.colors.brandPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onNotNow) {
                Text("Not now", color = FinTheme.colors.textSecondary)
            }
        },
    )
}

@Composable
private fun BiometricLockGate(
    activity: FragmentActivity,
    onUnlocked: () -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = FinTheme.colors
    var errorText by remember { mutableStateOf<String?>(null) }

    val triggerPrompt: () -> Unit = {
        errorText = null
        BiometricHelper.authenticate(
            activity = activity,
            onSuccess = onUnlocked,
            onError = { errorText = it },
        )
    }

    LaunchedEffect(Unit) {
        if (BiometricHelper.canAuthenticate(activity)) {
            triggerPrompt()
        } else {
            errorText = "Device lock is unavailable. Enable a screen lock in system settings or sign out."
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .padding(horizontal = FinSpacing.xl),
    ) {
        Icon(
            imageVector = Icons.Rounded.Fingerprint,
            contentDescription = null,
            tint = colors.brandPrimary,
            modifier = Modifier.size(56.dp),
        )
        Spacer(modifier = Modifier.height(FinSpacing.lg))
        Text("FinSure is locked", style = FinTitleLarge, color = colors.textPrimary)
        Spacer(modifier = Modifier.height(FinSpacing.xs))
        Text(
            text = errorText ?: "Unlock with fingerprint, face, or device PIN",
            style = FinBodyMedium,
            color = if (errorText != null) colors.loss else colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(FinSpacing.xl))
        Button(
            onClick = triggerPrompt,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.brandPrimary,
                contentColor = colors.brandOnPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Unlock", style = FinBodyLarge)
        }
        Spacer(modifier = Modifier.height(FinSpacing.sm))
        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Sign out", style = FinBodyLarge, color = colors.textSecondary)
        }
    }
    }
}

@Composable
private fun LoadingGate() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(FinTheme.colors.bgCanvas),
    ) {
        CircularProgressIndicator(color = FinTheme.colors.brandPrimary)
    }
}

@Composable
private fun UnreachableGate(
    serverUrl: String,
    onRetry: () -> Unit,
    onChangeServer: () -> Unit,
    onEnterDemoMode: () -> Unit = {},
) {
    val colors = FinTheme.colors
    val host = serverUrl.removePrefix("https://").removePrefix("http://").trimEnd('/')

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .padding(horizontal = FinSpacing.xl),
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(40.dp),
        )
        Spacer(modifier = Modifier.height(FinSpacing.lg))
        Text(
            text = "Can't reach FinOS",
            style = FinTitleLarge,
            color = colors.textPrimary,
        )
        Spacer(modifier = Modifier.height(FinSpacing.sm))
        Text(
            text = host.ifBlank { "No server configured" },
            style = FinBodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(FinSpacing.xl))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.brandPrimary,
                contentColor = colors.brandOnPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Retry", style = FinBodyLarge)
        }
        Spacer(modifier = Modifier.height(FinSpacing.sm))
        OutlinedButton(
            onClick = onChangeServer,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Change server", style = FinBodyLarge, color = colors.textPrimary)
        }
        Spacer(modifier = Modifier.height(FinSpacing.sm))
        OutlinedButton(
            onClick = onEnterDemoMode,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Explore Demo Mode", style = FinBodyLarge, color = colors.textSecondary)
        }
    }
    }
}
