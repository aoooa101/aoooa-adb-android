package com.aoooa.adb.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

// With usePlatformDefaultWidth=false Compose can measure a dialog against the
// entire display even when the window is positioned below the system bars.
@Composable
private fun availableDialogHeight(): Dp {
    val height = LocalConfiguration.current.screenHeightDp.dp
    // For target API 35, Android 15 includes system bars in screenHeightDp.
    if (android.os.Build.VERSION.SDK_INT < 35) return height
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    return (height - insets.calculateTopPadding() - insets.calculateBottomPadding()).coerceAtLeast(0.dp)
}

@Composable
internal fun AppListDialog(onDismissRequest: () -> Unit, content: @Composable (Modifier) -> Unit) {
    val config = LocalConfiguration.current
    val landscape = config.screenWidthDp > config.screenHeightDp
    val maxHeight = availableDialogHeight()
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = !landscape)
    ) {
        content(Modifier.sizeIn(maxWidth = 720.dp, maxHeight = maxHeight)
            .fillMaxWidth().fillMaxHeight(if (landscape) 1f else 0.82f).padding(8.dp))
    }
}

// Material 3 can overlap the two action rows when only the confirm label wraps.
@Composable
internal fun AdaptiveActionDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit = {},
    icon: (@Composable () -> Unit)? = null
) {
    val configuration = LocalConfiguration.current
    // On short displays keep the actions on one row and leave the middle
    // of the dialog available for scrolling, even with large system fonts.
    if (configuration.screenWidthDp > configuration.screenHeightDp) {
        val maxHeight = availableDialogHeight()
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.padding(horizontal = 16.dp).sizeIn(maxWidth = 720.dp, maxHeight = maxHeight),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        icon?.invoke()
                        ProvideTextStyle(MaterialTheme.typography.titleMedium, title)
                    }
                    Box(Modifier.weight(1f, fill = false).fillMaxWidth().padding(vertical = 8.dp)) {
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium, text)
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dismissButton()
                        Box(Modifier.weight(1f, fill = false)) { confirmButton() }
                    }
                }
            }
        }
        return
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        icon = icon,
        title = title,
        text = text,
        confirmButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                confirmButton()
                dismissButton()
            }
        }
    )
}
