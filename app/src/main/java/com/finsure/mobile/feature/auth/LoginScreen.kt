package com.finsure.mobile.feature.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinDisplayHero
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.designsystem.subtleShake
import com.finsure.mobile.core.designsystem.tactilePress
import com.finsure.mobile.data.model.PersonInfo

@Composable
fun LoginScreen(
    onLoginSuccess: (PersonInfo) -> Unit,
    onEnterDemoMode: () -> Unit = {},
    reason: String? = null,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinTheme.colors
    val adaptive = com.finsure.mobile.core.adaptive.LocalFinAdaptive.current
    val haptics = LocalHapticEngine.current

    androidx.compose.runtime.LaunchedEffect(state.errorMessage) {
        if (state.errorMessage != null) haptics.error()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surfaceSecondary,
        unfocusedContainerColor = colors.surfaceSecondary,
        focusedBorderColor = colors.brandPrimary,
        unfocusedBorderColor = colors.borderSubtle,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedLabelColor = colors.brandPrimary,
        unfocusedLabelColor = colors.textSecondary,
        cursorColor = colors.brandPrimary,
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = adaptive.formMaxWidth)
            .fillMaxWidth()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FinSpacing.xl, vertical = FinSpacing.xxl),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "FinSure",
            style = FinDisplayHero,
            color = colors.textPrimary,
        )
        Spacer(modifier = Modifier.height(FinSpacing.xs))
        Text(
            text = "Sign in to your FinOS workspace",
            style = FinBodyLarge,
            color = colors.textSecondary,
        )

        Spacer(modifier = Modifier.height(FinSpacing.xl))

        if (reason != null) {
            Surface(
                color = colors.gainSubtle,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = reason,
                    style = FinBodyMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = FinSpacing.lg, vertical = FinSpacing.md),
                )
            }
            Spacer(modifier = Modifier.height(FinSpacing.lg))
        }

        if (state.isMfaStep) {
            Text(
                text = "Two-factor authentication",
                style = FinTitleMedium,
                color = colors.textPrimary,
            )
            Spacer(modifier = Modifier.height(FinSpacing.xs))
            Text(
                text = "Enter the 6-digit code from your authenticator app, or a recovery code.",
                style = FinBodyMedium,
                color = colors.textSecondary,
            )
            Spacer(modifier = Modifier.height(FinSpacing.lg))
            OutlinedTextField(
                value = state.mfaCode,
                onValueChange = viewModel::onMfaCodeChange,
                label = { Text("Authentication code") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        viewModel.submitMfaCode { person ->
                            haptics.secureUnlock()
                            onLoginSuccess(person)
                        }
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!state.isMfaStep) {
        // Collapsible server URL selector
        val hostLabel = state.serverUrl
            .removePrefix("https://")
            .removePrefix("http://")
            .ifBlank { "Configure server" }

        Surface(
            color = colors.surfacePrimary,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    haptics.lightTap()
                    viewModel.toggleServerExpanded()
                },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FinSpacing.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FinSpacing.lg, vertical = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = colors.brandPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SERVER",
                        style = FinLabelSmall,
                        color = colors.textMuted,
                    )
                    Text(
                        text = hostLabel,
                        style = FinBodyMedium,
                        color = colors.textPrimary,
                    )
                }
                Icon(
                    imageVector = if (state.isServerExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (state.isServerExpanded) "Collapse server URL" else "Expand server URL",
                    tint = colors.textSecondary,
                )
            }
        }

        AnimatedVisibility(
            visible = state.isServerExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column {
                Spacer(modifier = Modifier.height(FinSpacing.md))
                OutlinedTextField(
                    value = state.serverUrl,
                    onValueChange = viewModel::onServerUrlChange,
                    label = { Text("FinOS Server URL") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(modifier = Modifier.height(FinSpacing.lg))

        OutlinedTextField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            label = { Text("Email") },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(FinSpacing.md))

        OutlinedTextField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            label = { Text("Password") },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            visualTransformation = if (state.isPasswordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(onClick = viewModel::togglePasswordVisibility) {
                    Icon(
                        imageVector = if (state.isPasswordVisible) {
                            Icons.Rounded.VisibilityOff
                        } else {
                            Icons.Rounded.Visibility
                        },
                        contentDescription = if (state.isPasswordVisible) "Hide password" else "Show password",
                        tint = colors.textSecondary,
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = { viewModel.signIn(onLoginSuccess) },
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        }

        val errorMessage = state.errorMessage
        AnimatedVisibility(
            visible = errorMessage != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            if (errorMessage != null) {
                Column {
                    Spacer(modifier = Modifier.height(FinSpacing.md))
                    Surface(
                        color = colors.lossSubtle,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .subtleShake(errorMessage),
                    ) {
                        Text(
                            text = errorMessage,
                            style = FinBodyMedium,
                            color = colors.loss,
                            modifier = Modifier.padding(horizontal = FinSpacing.lg, vertical = FinSpacing.md),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(FinSpacing.xl))

        if (state.isMfaStep) {
            val verifyInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    haptics.mediumTap()
                    viewModel.submitMfaCode { person ->
                        haptics.secureUnlock()
                        onLoginSuccess(person)
                    }
                },
                interactionSource = verifyInteraction,
                enabled = !state.isLoading && state.mfaCode.isNotBlank(),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.brandPrimary,
                    contentColor = colors.brandOnPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .tactilePress(interactionSource = verifyInteraction, enabled = !state.isLoading),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        color = colors.brandOnPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(
                        text = "Verify",
                        style = FinTitleMedium,
                    )
                }
            }

            Spacer(modifier = Modifier.height(FinSpacing.md))

            OutlinedButton(
                onClick = {
                    haptics.selection()
                    viewModel.backToPasswordStep()
                },
                enabled = !state.isLoading,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    text = "Use a different account",
                    style = FinBodyLarge,
                    color = colors.textPrimary,
                )
            }
        } else {
        val signInInteraction = remember { MutableInteractionSource() }
        Button(
            onClick = {
                haptics.mediumTap()
                viewModel.signIn { person ->
                    haptics.secureUnlock()
                    onLoginSuccess(person)
                }
            },
            interactionSource = signInInteraction,
            enabled = !state.isLoading,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.brandPrimary,
                contentColor = colors.brandOnPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .tactilePress(interactionSource = signInInteraction, enabled = !state.isLoading),
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    color = colors.brandOnPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Text(
                    text = "Sign In",
                    style = FinTitleMedium,
                )
            }
        }

        Spacer(modifier = Modifier.height(FinSpacing.md))

        OutlinedButton(
            onClick = {
                haptics.selection()
                onEnterDemoMode()
            },
            enabled = !state.isLoading,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(
                text = "Explore Demo Mode",
                style = FinBodyLarge,
                color = colors.textPrimary,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Try with sample data \u00B7 No server or account needed",
            style = FinLabelSmall,
            color = colors.textMuted,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        }
    }
    }
}
