package com.finsure.mobile.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun FinErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    Surface(
        color = colors.lossSubtle,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = FinSpacing.lg, vertical = FinSpacing.md)) {
            Text(text = message, style = FinBodyMedium, color = colors.loss)
            TextButton(
                onClick = onRetry,
                modifier = Modifier.padding(top = FinSpacing.xs),
            ) {
                Text("Retry", style = FinLabelSmall, color = colors.loss)
            }
        }
    }
}

@Composable
fun FinEmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = FinSpacing.xxl),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(34.dp),
        )
        Spacer(modifier = Modifier.height(FinSpacing.md))
        Text(text = title, style = FinTitleMedium, color = colors.textPrimary, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(FinSpacing.xs))
        Text(
            text = body,
            style = FinBodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun FinSectionSkeleton(
    modifier: Modifier = Modifier,
    height: Dp = 96.dp,
) {
    FinShimmerBox(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        cornerRadius = 22.dp,
    )
}

@Composable
fun FinPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    Surface(
        color = if (selected) colors.textPrimary else colors.surfaceSecondary,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = FinLabelSmall,
            color = if (selected) {
                if (colors.isDark) colors.surfacePrimary else colors.brandOnPrimary
            } else {
                colors.textSecondary
            },
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}
