package com.aoooa.adb.ui.files

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aoooa.adb.files.FileIdentity
import com.aoooa.adb.files.FilePermissionKind
import com.aoooa.adb.files.FilePermissionOutcome
import com.aoooa.adb.files.FilePermissions
import com.aoooa.adb.files.RemoteEntry
import com.aoooa.adb.files.RemoteFiles
import com.aoooa.adb.ui.i18n.FilePermissionStrings
import com.aoooa.adb.ui.i18n.Strings
import com.aoooa.adb.ui.i18n.filePermissions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PermissionNotice(
    val text: String,
    val closeEditor: Boolean = false,
    val resetElevation: Boolean = false
)

@Composable
internal fun FilePermissionsDialog(s: Strings, entry: RemoteEntry, files: RemoteFiles, onClose: () -> Unit) {
    key(entry, files) {
        FilePermissionsDialog(
            s = s,
            load = { su -> withContext(Dispatchers.IO) { files.permissions(entry, su) } },
            loadCandidates = { field, identity, su -> withContext(Dispatchers.IO) { files.permissionCandidates(field, identity, su) } },
            save = { snapshot, field, value, su -> withContext(Dispatchers.IO) { files.changePermission(entry, snapshot, field, value, su) } },
            onClose = onClose
        )
    }
}

@Composable
internal fun FilePermissionsDialog(
    s: Strings,
    load: suspend (Boolean) -> FilePermissions,
    loadCandidates: suspend (FilePermissionKind, FileIdentity, Boolean) -> List<FileIdentity>,
    save: suspend (FilePermissions, FilePermissionKind, Long, Boolean) -> com.aoooa.adb.files.FilePermissionChange,
    onClose: () -> Unit
) {
    val labels = s.filePermissions
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf<FilePermissions?>(null) }
    var kind by remember { mutableStateOf<FilePermissionKind?>(null) }
    var candidates by remember { mutableStateOf<List<FileIdentity>?>(null) }
    var selection by remember { mutableStateOf<Long?>(null) }
    var mode by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var su by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<PermissionNotice?>(null) }

    LaunchedEffect(su) {
        current = null
        notice = null
        try {
            val snapshot = load(su)
            if (snapshot.flags.startsWith('-')) current = snapshot
            else notice = PermissionNotice(labels.unavailable, closeEditor = true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            notice = PermissionNotice(
                e.message?.takeIf { it.isNotBlank() } ?: labels.unavailable,
                closeEditor = !su,
                resetElevation = su
            )
        }
    }

    LaunchedEffect(kind, su) {
        val field = kind ?: return@LaunchedEffect
        val snapshot = current ?: return@LaunchedEffect
        if (field == FilePermissionKind.MODE) return@LaunchedEffect
        val identity = if (field == FilePermissionKind.OWNER) snapshot.owner else snapshot.group
        try {
            candidates = loadCandidates(field, identity, su)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            kind = null
            notice = PermissionNotice(
                e.message?.takeIf { it.isNotBlank() } ?: labels.unavailable,
                resetElevation = su
            )
        }
    }

    fun open(field: FilePermissionKind, snapshot: FilePermissions) {
        candidates = null
        selection = when (field) {
            FilePermissionKind.OWNER -> snapshot.owner.id
            FilePermissionKind.GROUP -> snapshot.group.id
            FilePermissionKind.MODE -> null
        }
        mode = snapshot.mode and 0x1FF
        kind = field
    }

    val message = notice
    if (message != null) {
        val dismiss = {
            if (message.closeEditor) onClose() else {
                notice = null
                if (message.resetElevation) su = false
            }
        }
        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(labels.permissions) },
            text = { Text(message.text, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = dismiss) { Text(s.close) } }
        )
        return
    }

    val field = kind
    val snapshot = current
    if (field == null || snapshot == null) {
        AlertDialog(
            onDismissRequest = onClose,
            title = { Text(labels.permissions) },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    if (snapshot == null) {
                        Text(labels.loading)
                    } else {
                        TextButton(onClick = { open(FilePermissionKind.OWNER, snapshot) }, modifier = Modifier.fillMaxWidth()) {
                            Text(labels.field(labels.changeOwner, snapshot.owner.label), textAlign = TextAlign.Center)
                        }
                        TextButton(onClick = { open(FilePermissionKind.GROUP, snapshot) }, modifier = Modifier.fillMaxWidth()) {
                            Text(labels.field(labels.changeGroup, snapshot.group.label), textAlign = TextAlign.Center)
                        }
                        TextButton(onClick = { open(FilePermissionKind.MODE, snapshot) }, modifier = Modifier.fillMaxWidth()) {
                            Text(labels.field(labels.permissions, snapshot.label), textAlign = TextAlign.Center)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { su = !su }
                    ) {
                        Checkbox(checked = su, onCheckedChange = { su = it })
                        Text(labels.elevate)
                    }
                }
            },
            confirmButton = { TextButton(onClick = onClose) { Text(s.close) } }
        )
        return
    }

    val title = when (field) {
        FilePermissionKind.OWNER -> labels.changeOwner
        FilePermissionKind.GROUP -> labels.changeGroup
        FilePermissionKind.MODE -> labels.permissions
    }
    val value = if (field == FilePermissionKind.MODE) mode.toLong() else selection?.takeIf { id ->
        candidates?.any { it.id == id } == true
    }
    key(field) {
        AlertDialog(
            onDismissRequest = { if (!saving) kind = null },
            title = { Text(title) },
            text = {
                when (field) {
                    FilePermissionKind.MODE -> PermissionGrid(labels, mode, enabled = !saving) { mode = it }
                    else -> {
                        val options = candidates
                        if (options == null) Text(labels.loading)
                        else IdentityList(options, selection, enabled = !saving) { id ->
                            selection = if (selection == id) null else id
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = !saving && value != null, onClick = {
                    val requested = value ?: return@Button
                    if (saving) return@Button
                    saving = true
                    scope.launch {
                        try {
                            val result = save(snapshot, field, requested, su)
                            result.observed?.let { current = it }
                            notice = PermissionNotice(
                                when (result.outcome) {
                                    FilePermissionOutcome.UNCHANGED -> labels.unchanged
                                    FilePermissionOutcome.VERIFIED -> labels.verified
                                    FilePermissionOutcome.FAILED -> result.rawError ?: labels.failed
                                    FilePermissionOutcome.UNVERIFIED -> labels.unverified
                                },
                                closeEditor = result.observed == null
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            notice = PermissionNotice(e.message?.takeIf { it.isNotBlank() } ?: labels.unverified, closeEditor = true)
                        } finally {
                            saving = false
                            kind = null
                        }
                    }
                }) { Text(s.confirm) }
            },
            dismissButton = { OutlinedButton(enabled = !saving, onClick = { kind = null }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun IdentityList(options: List<FileIdentity>, selected: Long?, enabled: Boolean, onSelect: (Long) -> Unit) {
    LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(options, key = { it.id }) { item ->
            val checked = item.id == selected
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    Modifier.fillMaxWidth()
                        .selectable(selected = checked, enabled = enabled, role = Role.RadioButton) { onSelect(item.id) }
                        .heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
                    Spacer(Modifier.width(8.dp))
                    Text(item.label, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PermissionGrid(labels: FilePermissionStrings, mode: Int, enabled: Boolean, onChange: (Int) -> Unit) {
    val columns = listOf(labels.read, labels.write, labels.execute)
    val rows = listOf(labels.owner, labels.group, labels.others)
    val bits = "rwx"
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            bits.forEach { bit ->
                Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) { Text(bit.toString()) }
            }
        }
        rows.forEachIndexed { row, label ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f))
                columns.forEachIndexed { column, action ->
                    val bit = 1 shl (8 - row * 3 - column)
                    Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                        Checkbox(
                            checked = mode and bit != 0,
                            onCheckedChange = { onChange(mode xor bit) },
                            enabled = enabled,
                            modifier = Modifier.semantics { contentDescription = labels.field(label, action) }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        columns.forEachIndexed { index, label ->
            Text("${bits[index]} — $label", style = MaterialTheme.typography.bodySmall)
        }
    }
}
