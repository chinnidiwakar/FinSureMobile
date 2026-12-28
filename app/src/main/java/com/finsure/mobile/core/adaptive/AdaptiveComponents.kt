package com.finsure.mobile.core.adaptive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.finsure.mobile.core.designsystem.FinTheme

/**
 * Bottom sheet on phones, centered dialog on tablets — same content, same
 * dismissal semantics. Keeps the existing sheet content columns untouched.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val adaptive = LocalFinAdaptive.current
    val colors = FinTheme.colors
    if (adaptive.useTabletShell) {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(24.dp),
            ) {
                Surface(
                    color = colors.surfacePrimary,
                    contentColor = colors.textPrimary,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = modifier
                        .widthIn(max = adaptive.dialogWidth)
                        .fillMaxWidth()
                        .heightIn(max = 720.dp),
                ) {
                    Column(content = content)
                }
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            containerColor = colors.surfacePrimary,
            contentColor = colors.textPrimary,
        ) {
            Column(content = content)
        }
    }
}

/**
 * Two-pane scaffold for master-detail screens on expanded windows.
 * A vertical (book) hinge becomes the gap between the panes; a tabletop
 * (horizontal) hinge stacks the panes and keeps content off the crease.
 */
@Composable
fun AdaptivePaneScaffold(
    hinge: FinHingeState,
    modifier: Modifier = Modifier,
    listWeight: Float = 0.42f,
    detailWeight: Float = 0.58f,
    paneSpacing: androidx.compose.ui.unit.Dp = 16.dp,
    listPane: @Composable () -> Unit,
    detailPane: @Composable () -> Unit,
) {
    when {
        hinge.isSeparating && hinge.posture == FinPosture.Tabletop -> {
            Column(modifier = modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { listPane() }
                val gap = if (hinge.heightDp > 0) hinge.heightDp.dp else 12.dp
                Spacer(modifier = Modifier.height(gap))
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { detailPane() }
            }
        }
        hinge.isSeparating && hinge.isVertical -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(paneSpacing),
                modifier = modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .weight(listWeight)
                        .fillMaxHeight()
                        .widthIn(max = 520.dp),
                ) { listPane() }
                Spacer(modifier = Modifier.width(if (hinge.widthDp > 0) hinge.widthDp.dp else 8.dp))
                Box(modifier = Modifier.weight(detailWeight).fillMaxHeight()) { detailPane() }
            }
        }
        else -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(paneSpacing),
                modifier = modifier.fillMaxSize(),
            ) {
                Box(modifier = Modifier.weight(listWeight).fillMaxHeight()) { listPane() }
                Box(modifier = Modifier.weight(detailWeight).fillMaxHeight()) { detailPane() }
            }
        }
    }
}
