package com.finsure.mobile

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinSureTheme
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.feature.app.AppViewModel
import com.finsure.mobile.feature.app.AuthGate
import com.finsure.mobile.feature.auth.LoginScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val gate by appViewModel.gate.collectAsStateWithLifecycle()
            val darkPref by appViewModel.isDarkTheme.collectAsStateWithLifecycle(initialValue = null)
            val amoledPref by appViewModel.isAmoledTheme.collectAsStateWithLifecycle()
            val screenPrivacy by appViewModel.isScreenPrivacyEnabled.collectAsStateWithLifecycle()
            val hapticsEnabled by appViewModel.isHapticsEnabled.collectAsStateWithLifecycle()
            val hapticIntensity by appViewModel.hapticIntensity.collectAsStateWithLifecycle()
            val soundEnabled by appViewModel.isSoundEnabled.collectAsStateWithLifecycle()
            val serverUrl by appViewModel.serverUrl.collectAsStateWithLifecycle()
            val isDark = darkPref ?: isSystemInDarkTheme()

            LaunchedEffect(screenPrivacy) {
                if (screenPrivacy) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            FinSureTheme(
                darkTheme = isDark,
                amoled = amoledPref,
                hapticsEnabled = hapticsEnabled,
                hapticIntensity = hapticIntensity,
                soundEnabled = soundEnabled,
            ) {
                when (val state = gate) {
                    AuthGate.Checking -> LoadingGate()
                    AuthGate.Unreachable -> UnreachableGate(
                        serverUrl = serverUrl,
                        onRetry = appViewModel::checkSession,
                        onChangeServer = appViewModel::goToLogin,
                    )
                    is AuthGate.Login -> LoginScreen(
                        reason = state.reason,
                        onLoginSuccess = appViewModel::onLoginSuccess,
                    )
                    is AuthGate.Authenticated -> FinSureShell(
                        userName = state.person.name,
                        userEmail = state.person.email,
                        userRole = state.person.role,
                        serverUrl = serverUrl,
                        isDarkTheme = isDark,
                        onToggleDarkTheme = appViewModel::setDarkTheme,
                        isAmoled = amoledPref,
                        onToggleAmoled = appViewModel::setAmoledTheme,
                        onChangeServer = appViewModel::changeServer,
                        onLoggedOut = appViewModel::signOut,
                    )
                }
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
) {
    val colors = FinTheme.colors
    val host = serverUrl.removePrefix("https://").removePrefix("http://").trimEnd('/')

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas)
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
    }
}
