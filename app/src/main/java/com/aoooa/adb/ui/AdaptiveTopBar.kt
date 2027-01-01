package com.aoooa.adb.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Let the title and status wrap without clipping them to a fixed app bar height.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdaptiveTopBar(
    navigationIcon: @Composable () -> Unit,
    title: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .heightIn(min = 64.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        navigationIcon()
        Box(Modifier.weight(1f).padding(start = 4.dp, top = 4.dp, bottom = 4.dp)) {
            ProvideTextStyle(MaterialTheme.typography.titleLarge, title)
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StatusTitle(title: String, status: String, active: Boolean, hasActions: Boolean = false) {
    FlowRow(
        Modifier.fillMaxWidth().padding(end = if (hasActions) 4.dp else 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, modifier = Modifier.padding(end = 8.dp))
        Text(
            status,
            modifier = Modifier.align(Alignment.CenterVertically),
            style = MaterialTheme.typography.bodySmall,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
