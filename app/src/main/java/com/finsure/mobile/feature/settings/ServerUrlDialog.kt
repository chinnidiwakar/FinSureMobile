package com.finsure.mobile.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.network.SessionPreferences

@Composable
fun ServerUrlDialog(
    currentUrl: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val colors = FinTheme.colors
    var value by remember(currentUrl) { mutableStateOf(currentUrl) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfacePrimary,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = { Text("FinOS server", style = com.finsure.mobile.core.designsystem.FinTitleMedium) },
        text = {
            Column {
                Text(
                    text = "Point this app at any FinOS instance. Changing the server signs you out.",
                    style = FinBodyMedium,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(FinSpacing.md))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it; error = null },
                    label = { Text("Server URL") },
                    singleLine = true,
                    isError = error != null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(
                        text = error!!,
                        style = FinLabelSmall,
                        color = colors.loss,
                        modifier = Modifier.padding(top = FinSpacing.xs),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val normalized = SessionPreferences.sanitizeServerUrl(value)
                    if (normalized == null) {
                        error = "Enter a valid http(s) URL"
                    } else if (normalized == SessionPreferences.sanitizeServerUrl(currentUrl)) {
                        onDismiss()
                    } else {
                        onConfirm(normalized)
                    }
                },
            ) {
                Text("Switch server", color = colors.brandPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        },
    )
}
