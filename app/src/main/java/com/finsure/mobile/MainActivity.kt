package com.finsure.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.designsystem.FinSureTheme
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.network.SessionPreferences
import com.finsure.mobile.data.repository.AuthRepository
import com.finsure.mobile.feature.auth.LoginScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private enum class AuthGateState {
    Checking,
    Unauthenticated,
    Authenticated,
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var sessionPreferences: SessionPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val darkPref by sessionPreferences.isDarkThemeFlow
                .collectAsStateWithLifecycle(initialValue = null)
            val isDark = darkPref ?: isSystemInDarkTheme()
            FinSureTheme(darkTheme = isDark) {
                var gateState by remember { mutableStateOf(AuthGateState.Checking) }

                LaunchedEffect(Unit) {
                    val person = authRepository.checkExistingSession()
                    gateState = if (person != null) {
                        AuthGateState.Authenticated
                    } else {
                        AuthGateState.Unauthenticated
                    }
                }

                when (gateState) {
                    AuthGateState.Checking -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(FinTheme.colors.bgCanvas),
                        ) {
                            CircularProgressIndicator(color = FinTheme.colors.brandPrimary)
                        }
                    }
                    AuthGateState.Unauthenticated -> {
                        LoginScreen(
                            onLoginSuccess = { gateState = AuthGateState.Authenticated },
                        )
                    }
                    AuthGateState.Authenticated -> {
                        FinSureShell(
                            onLoggedOut = { gateState = AuthGateState.Unauthenticated },
                        )
                    }
                }
            }
        }
    }
}
