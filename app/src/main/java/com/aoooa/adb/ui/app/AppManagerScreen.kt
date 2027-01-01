package com.aoooa.adb.ui.app

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.aoooa.adb.AdbManager
import com.aoooa.adb.Prefs
import com.aoooa.adb.files.RemoteFiles
import com.aoooa.adb.adb.installStream
import com.aoooa.adb.adb.shell
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.i18n.Strings
import com.aoooa.adb.ui.i18n.localized
import com.aoooa.adb.ui.AdaptiveActionDialog
import com.aoooa.adb.ui.AppListDialog
import com.aoooa.adb.ui.ScrollableDialogText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 被控端应用实体
 */
data class ManagedAppItem(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isDisabled: Boolean,
    val isRunning: Boolean,
    val isUninstalled: Boolean = false
)

/**
 * 本机已安装应用实体（用于从本机直装至被控端）
 */
data class LocalAppItem(
    val packageName: String,
    val label: String,
    val apkFile: File,
    val isUserApp: Boolean
)

/**
 * 安装来源类型（本机已装应用 vs 本地存储 APK 文件）
 */
sealed class InstallSource {
    data class LocalApp(val label: String, val file: File) : InstallSource()
    data class StorageFile(val fileName: String, val uri: Uri) : InstallSource()
}

/**
 * 筛选器枚举
 */
enum class AppFilter {
    ALL, UNINSTALLED, RUNNING, DISABLED, USER, SYSTEM
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppManagerScreen(
    s: Strings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val connected by AdbManager.connected

    val session = AdbManager.connection?.takeIf { connected && it.isAuthenticated }
    val cache = session?.managerCache
    val snapshot = cache?.apps?.state?.value
    var visibleResult by remember(session) { mutableStateOf<com.aoooa.adb.ui.AppListing?>(null) }
    val listing = visibleResult ?: snapshot
    val appList = listing?.apps.orEmpty()
    val ramUsage = listing?.ram
    val isLoading = cache?.apps?.loading?.value == true
    val searchQueryState: MutableState<String> = cache?.appQuery ?: remember { mutableStateOf("") }
    val filterState: MutableState<AppFilter> = cache?.appFilter ?: remember { mutableStateOf(AppFilter.ALL) }
    val searchQuery = searchQueryState.value
    val currentFilter = filterState.value
    var filterMenuExpanded by remember { mutableStateOf(false) }
    val listState = key(session) {
        val position = remember { cache?.appScroll?.value ?: (0 to 0) }
        rememberLazyListState(position.first, position.second)
    }

    suspend fun refreshApps(force: Boolean) {
        val current = session ?: return
        val box = current.managerCache.apps
        if (AdbManager.connection !== current || !box.start(force)) return
        var result: com.aoooa.adb.ui.AppListing? = null
        try {
            result = kotlinx.coroutines.runInterruptible(Dispatchers.IO) { loadApps(context, current) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (AdbManager.connection === current) Toast.makeText(context, s.fileOpFailed, Toast.LENGTH_SHORT).show()
        } finally {
            if (box.finish(result) && result != null && AdbManager.connection === current) visibleResult = result
        }
    }

    // 卡片交互弹窗状态
    var selectedApp by remember { mutableStateOf<ManagedAppItem?>(null) }
    var showActionDialog by remember { mutableStateOf(false) }
    var showAppInfoDialog by remember { mutableStateOf(false) }
    var appInfoText by remember { mutableStateOf("") }
    var showClearDataConfirm by remember { mutableStateOf(false) }
    var pendingDanger by remember { mutableStateOf<Triple<ManagedAppItem, String, String>?>(null) }

    // 全局模态传输进度指示窗状态
    var isProgressModalVisible by remember { mutableStateOf(false) }
    var progressModalTitle by remember { mutableStateOf("") }
    var progressModalPercent by remember { mutableFloatStateOf(0f) }

    // 首次导出引导配置状态
    var showExportGuideDialog by remember { mutableStateOf(false) }
    var pendingExtractApp by remember { mutableStateOf<ManagedAppItem?>(null) }
    var chosenDirUri by remember { mutableStateOf<Uri?>(null) }
    var chosenDirDisplay by remember { mutableStateOf(Prefs.appDownloadDirDisplay) }

    // 安装流程状态
    var showLocalAppPickerDialog by remember { mutableStateOf(false) }
    var localAppSearchQuery by remember { mutableStateOf("") }
    var localAppList by remember { mutableStateOf<List<LocalAppItem>>(emptyList()) }
    var isLoadingLocalApps by remember { mutableStateOf(false) }
    var showSwitchToFileConfirm by remember { mutableStateOf(false) }

    // 待安装目标源与模式弹窗
    var pendingInstallSource by remember { mutableStateOf<InstallSource?>(null) }
    var showInstallModeDialog by remember { mutableStateOf(false) }
    var autoDeleteTempApk by remember { mutableStateOf(true) }

    // SAF 目录树授权 Launcher
    val dirPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, takeFlags)
                chosenDirUri = uri
                val doc = DocumentFile.fromTreeUri(context, uri)
                chosenDirDisplay = doc?.name ?: "Download"
            } catch (e: Exception) {
                Toast.makeText(context, String.format(s.appPermissionDirFailed, e.message ?: ""), Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 安装包文件选择 Launcher
    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val fileName = queryFileName(context, uri) ?: "app.apk"
            pendingInstallSource = InstallSource.StorageFile(fileName, uri)
            showInstallModeDialog = true
        }
    }

    // 执行安装核心逻辑（统一分发流式与推包）
    fun startInstall(source: InstallSource, isStream: Boolean) {
        if (!connected) {
            Toast.makeText(context, s.terminalNotConnected, Toast.LENGTH_SHORT).show()
            return
        }

        isProgressModalVisible = true
        progressModalTitle = s.appProgressInstalling
        progressModalPercent = 0f

        when (source) {
            is InstallSource.LocalApp -> {
                if (isStream) {
                    Thread {
                        val conn = AdbManager.connection
                        val res = conn?.installStream(source.file, false) { pct ->
                            progressModalPercent = pct
                        } ?: s.terminalNotConnected

                        coroutineScope.launch(Dispatchers.Main) {
                            isProgressModalVisible = false
                            Toast.makeText(context, res, Toast.LENGTH_LONG).show()
                            refreshApps(true)
                        }
                    }.start()
                } else {
                    AdbManager.installApkDefault(
                        file = source.file,
                        fileName = "${source.file.name}.apk",
                        autoDelete = autoDeleteTempApk,
                        onProgress = { pct, _ -> progressModalPercent = pct },
                        onResult = { ok, msg ->
                            coroutineScope.launch(Dispatchers.Main) {
                                isProgressModalVisible = false
                                val hint = if (ok) {
                                    if (autoDeleteTempApk) s.appInstallSuccessCleaned else s.appInstallSuccessRetained
                                } else String.format(s.appInstallFailed, msg)
                                Toast.makeText(context, hint, Toast.LENGTH_LONG).show()
                                refreshApps(true)
                            }
                        }
                    )
                }
            }
            is InstallSource.StorageFile -> {
                if (isStream) {
                    Thread {
                        val conn = AdbManager.connection
                        val res = conn?.installStream(context, source.uri, false) { pct ->
                            progressModalPercent = pct
                        } ?: s.terminalNotConnected

                        coroutineScope.launch(Dispatchers.Main) {
                            isProgressModalVisible = false
                            Toast.makeText(context, res, Toast.LENGTH_LONG).show()
                            refreshApps(true)
                        }
                    }.start()
                } else {
                    AdbManager.installApkDefault(
                        context = context,
                        uri = source.uri,
                        fileName = source.fileName,
                        autoDelete = autoDeleteTempApk,
                        onProgress = { pct, _ -> progressModalPercent = pct },
                        onResult = { ok, msg ->
                            coroutineScope.launch(Dispatchers.Main) {
                                isProgressModalVisible = false
                                val hint = if (ok) {
                                    if (autoDeleteTempApk) s.appInstallSuccessCleaned else s.appInstallSuccessRetained
                                } else String.format(s.appInstallFailed, msg)
                                Toast.makeText(context, hint, Toast.LENGTH_LONG).show()
                                refreshApps(true)
                            }
                        }
                    )
                }
            }
        }
    }

    // 执行应用导出备份逻辑
    fun triggerExtractApp(app: ManagedAppItem) {
        val savedTree = Prefs.appDownloadDirUri
        if (savedTree.isBlank()) {
            pendingExtractApp = app
            chosenDirDisplay = Prefs.appDownloadDirDisplay.ifBlank { "Download" }
            showExportGuideDialog = true
        } else {
            isProgressModalVisible = true
            progressModalTitle = s.appProgressDownloading
            progressModalPercent = 0f

            AdbManager.extractAppApk(
                context = context,
                packageName = app.packageName,
                appLabel = app.label,
                onProgress = { pct ->
                    progressModalPercent = pct
                },
                onResult = { ok, fileName, msg ->
                    coroutineScope.launch(Dispatchers.Main) {
                        isProgressModalVisible = false
                        if (ok) {
                            val disp = Prefs.appDownloadDirDisplay.ifBlank { "Download" }
                            Toast.makeText(context, String.format(s.appDownloadComplete, "$disp/$fileName"), Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, String.format(s.appExtractFailed, msg), Toast.LENGTH_LONG).show()
                        }
                    }
                }
            )
        }
    }

    LaunchedEffect(session) { refreshApps(false) }
    LaunchedEffect(session, listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { cache?.appScroll?.value = it }
    }

    // 本地已安装应用检索（懒加载）
    LaunchedEffect(showLocalAppPickerDialog) {
        if (showLocalAppPickerDialog && localAppList.isEmpty()) {
            isLoadingLocalApps = true
            withContext(Dispatchers.IO) {
                val list = loadLocalInstalledApps(context)
                withContext(Dispatchers.Main) {
                    localAppList = list
                    isLoadingLocalApps = false
                }
            }
        }
    }

    // 过滤与搜索
    val filteredList = remember(appList, searchQuery, currentFilter) {
        appList.filter { item ->
            val matchFilter = when (currentFilter) {
                AppFilter.ALL -> !item.isUninstalled
                AppFilter.UNINSTALLED -> item.isUninstalled
                AppFilter.RUNNING -> !item.isUninstalled && item.isRunning
                AppFilter.DISABLED -> !item.isUninstalled && item.isDisabled
                AppFilter.USER -> !item.isUninstalled && !item.isSystem
                AppFilter.SYSTEM -> !item.isUninstalled && item.isSystem
            }
            val matchSearch = if (searchQuery.isBlank()) true else {
                item.label.contains(searchQuery, ignoreCase = true) ||
                        item.packageName.contains(searchQuery, ignoreCase = true)
            }
            matchFilter && matchSearch
        }
    }

    // 本机应用过滤列表
    val filteredLocalApps = remember(localAppList, localAppSearchQuery) {
        if (localAppSearchQuery.isBlank()) localAppList
        else localAppList.filter {
            it.label.contains(localAppSearchQuery, ignoreCase = true) ||
                    it.packageName.contains(localAppSearchQuery, ignoreCase = true)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        val controls: @Composable ColumnScope.() -> Unit = {
            // 1. 顶部搜索框 + 右上角三条杠筛选菜单
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQueryState.value = it },
                    placeholder = { Text(s.appSearchHint, fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQueryState.value = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )

                // 筛选菜单入口
                Box {
                    IconButton(
                        onClick = { filterMenuExpanded = true },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FilterList,
                            contentDescription = s.filterApps,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    DropdownMenu(
                        expanded = filterMenuExpanded,
                        onDismissRequest = { filterMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(s.appFilterAll, fontWeight = if (currentFilter == AppFilter.ALL) FontWeight.Bold else FontWeight.Normal) },
                            onClick = { filterState.value = AppFilter.ALL; filterMenuExpanded = false },
                            leadingIcon = { Icon(Icons.Filled.Apps, null) }
                        )
                        DropdownMenuItem(
                            text = { Text(s.appFilterUninstalled, fontWeight = if (currentFilter == AppFilter.UNINSTALLED) FontWeight.Bold else FontWeight.Normal) },
                            onClick = { filterState.value = AppFilter.UNINSTALLED; filterMenuExpanded = false },
                            leadingIcon = { Icon(Icons.Filled.Restore, null) }
                        )
                        DropdownMenuItem(
                            text = { Text(s.appFilterRunning, fontWeight = if (currentFilter == AppFilter.RUNNING) FontWeight.Bold else FontWeight.Normal) },
                            onClick = { filterState.value = AppFilter.RUNNING; filterMenuExpanded = false },
                            leadingIcon = { Icon(Icons.Filled.PlayArrow, null) }
                        )
                        DropdownMenuItem(
                            text = { Text(s.appFilterDisabled, fontWeight = if (currentFilter == AppFilter.DISABLED) FontWeight.Bold else FontWeight.Normal) },
                            onClick = { filterState.value = AppFilter.DISABLED; filterMenuExpanded = false },
                            leadingIcon = { Icon(Icons.Filled.Block, null) }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(s.appFilterUser, fontWeight = if (currentFilter == AppFilter.USER) FontWeight.Bold else FontWeight.Normal) },
                            onClick = { filterState.value = AppFilter.USER; filterMenuExpanded = false },
                            leadingIcon = { Icon(Icons.Filled.Person, null) }
                        )
                        DropdownMenuItem(
                            text = { Text(s.appFilterSystem, fontWeight = if (currentFilter == AppFilter.SYSTEM) FontWeight.Bold else FontWeight.Normal) },
                            onClick = { filterState.value = AppFilter.SYSTEM; filterMenuExpanded = false },
                            leadingIcon = { Icon(Icons.Filled.Settings, null) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 2. 运行内存监控条（纯已用大小，无百分比）
            ramUsage?.let { (usedBytes, totalBytes) ->
                val progress = if (totalBytes > 0) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                val usedStr = AdbManager.formatRamSize(usedBytes)
                val totalStr = AdbManager.formatRamSize(totalBytes)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(s.appRamUsed, usedStr),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = String.format(s.appRamTotal, totalStr),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (progress > 0.85f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 状态标签与刷新
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (currentFilter) {
                        AppFilter.ALL -> s.appFilterAll
                        AppFilter.UNINSTALLED -> s.appFilterUninstalled
                        AppFilter.RUNNING -> s.appFilterRunning
                        AppFilter.DISABLED -> s.appFilterDisabled
                        AppFilter.USER -> s.appFilterUser
                        AppFilter.SYSTEM -> s.appFilterSystem
                    } + " (${filteredList.size})",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = {
                        coroutineScope.launch { refreshApps(true) }
                    }
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = s.refresh)
                }
                FilledIconButton(onClick = { showLocalAppPickerDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = s.fileActionInstall)
                }
            }
        }

        LazyColumn(
            // A loading placeholder would clamp the restored position to its two rows.
            state = if (listing == null) rememberLazyListState() else listState,
            modifier = Modifier.fillMaxSize()
                .then(if (isProgressModalVisible) Modifier.blur(16.dp) else Modifier)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item { Column(content = controls) }
            when {
                isLoading && appList.isEmpty() -> item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(36.dp))
                    }
                }
                !connected || filteredList.isEmpty() -> item {
                    Text(
                        if (!connected) s.terminalNotConnected else s.appNoMatchingApp,
                        Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> items(filteredList, key = { it.packageName }) { app ->
                    AppListItem(
                        context = context,
                        app = app,
                        s = s,
                        onClick = {
                            selectedApp = app
                            showActionDialog = true
                        }
                    )
                }
            }
        }

        // 5. 居中全屏毛玻璃百分比进度弹窗 (模糊遮罩)
        if (isProgressModalVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .padding(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = progressModalTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { progressModalPercent.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "${(progressModalPercent * 100).toInt()}%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    // 弹窗 1：【选择要安装的本机应用】（右上角带切换图标）
    if (showLocalAppPickerDialog) {
        AppListDialog(onDismissRequest = { showLocalAppPickerDialog = false }) { dialogModifier ->
            Card(
                modifier = dialogModifier,
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // 标题栏：左侧标题，右侧极简切换图标按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.appInstallPickLocalAppTitle,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showSwitchToFileConfirm = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = s.appSwitchMode,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { showLocalAppPickerDialog = false },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // 检索输入框
                    OutlinedTextField(
                        value = localAppSearchQuery,
                        onValueChange = { localAppSearchQuery = it },
                        placeholder = { Text(s.appSearchHint, fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Filled.Search, null, modifier = Modifier.size(16.dp)) },
                        trailingIcon = {
                            if (localAppSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { localAppSearchQuery = "" }) {
                                    Icon(Icons.Filled.Close, null, modifier = Modifier.size(14.dp))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(Modifier.height(10.dp))

                    if (isLoadingLocalApps) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(32.dp))
                        }
                    } else if (filteredLocalApps.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(I18n.current.appNoLocalApps, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredLocalApps, key = { it.packageName }) { localApp ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            pendingInstallSource = InstallSource.LocalApp(localApp.label, localApp.apkFile)
                                            showLocalAppPickerDialog = false
                                            showInstallModeDialog = true
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AppIconView(context, localApp.packageName, Modifier.size(38.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = localApp.label,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = localApp.packageName,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 弹窗 2：切换到选择安装包模式提示确认框
    if (showSwitchToFileConfirm) {
        AlertDialog(
            onDismissRequest = { showSwitchToFileConfirm = false },
            title = { Text(I18n.current.appSwitchMode) },
            text = { Text(s.appInstallSwitchToFileHint) },
            confirmButton = {
                Button(
                    onClick = {
                        showSwitchToFileConfirm = false
                        showLocalAppPickerDialog = false
                        apkPickerLauncher.launch("application/vnd.android.package-archive")
                    }
                ) {
                    Text(I18n.current.labelYes)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSwitchToFileConfirm = false }) { Text(s.cancel) }
            }
        )
    }

    // 弹窗 3：安装模式选择对话框 (流式安装 vs 默认安装 + 自动删除勾选)
    if (showInstallModeDialog && pendingInstallSource != null) {
        val source = pendingInstallSource!!
        val targetName = when (source) {
            is InstallSource.LocalApp -> source.label
            is InstallSource.StorageFile -> source.fileName
        }

        AlertDialog(
            onDismissRequest = { showInstallModeDialog = false },
            title = { Text(s.appInstallChooseMethod) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(String.format(I18n.current.installTargetLabel, targetName), fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showInstallModeDialog = false
                                startInstall(source, isStream = true)
                            },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(s.appInstallModeStream, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(s.appInstallModeStreamDesc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showInstallModeDialog = false
                                startInstall(source, isStream = false)
                            },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(s.appInstallModeDefault, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(s.appInstallModeDefaultDesc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // 自动删除勾选框
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { autoDeleteTempApk = !autoDeleteTempApk }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = autoDeleteTempApk,
                            onCheckedChange = { autoDeleteTempApk = it }
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(s.appInstallAutoDelete, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showInstallModeDialog = false }) { Text(s.cancel) }
            }
        )
    }

    // 弹窗 4：应用操作菜单对话框
    if (showActionDialog && selectedApp != null) {
        val app = selectedApp!!

        AdaptiveActionDialog(
            onDismissRequest = { showActionDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconView(context, app.packageName, Modifier.size(36.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(app.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            text = {
                if (app.isUninstalled) {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(s.appUninstalledRestoreHint, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                showActionDialog = false
                                AdbManager.restoreUninstalledApp(app.packageName) { success, msg ->
                                    coroutineScope.launch(Dispatchers.Main) {
                                        val hint = if (success) s.appActionRestoreSuccess else String.format(s.appActionRestoreFail, msg)
                                        Toast.makeText(context, hint, Toast.LENGTH_SHORT).show()
                                        refreshApps(true)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(s.appActionRestore, textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    val actionPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                    BoxWithConstraints(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        // Leave room for icons and padding even when the font scale changes.
                        val minActionWidth = 32.dp + 108.dp * LocalDensity.current.fontScale
                        val columns = if (maxWidth < minActionWidth * 2 + 8.dp) 1 else 2
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            maxItemsInEachRow = columns,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 启动
                            OutlinedButton(
                                contentPadding = actionPadding,
                                onClick = {
                                    showActionDialog = false
                                    Thread {
                                        AdbManager.connection?.shell("monkey -p ${app.packageName} -c android.intent.category.LAUNCHER 1")
                                    }.start()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.appActionLaunch, textAlign = TextAlign.Center)
                            }
                            // 停止
                            OutlinedButton(
                                contentPadding = actionPadding,
                                onClick = {
                                    showActionDialog = false
                                    pendingDanger = Triple(app, s.appActionForceStopTitle, "am force-stop ${app.packageName}")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Stop, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.appActionStop, textAlign = TextAlign.Center)
                            }
                            // 停用 / 启用
                            OutlinedButton(
                                contentPadding = actionPadding,
                                onClick = {
                                    showActionDialog = false
                                    pendingDanger = Triple(app, if (app.isDisabled) s.appActionEnable else s.appActionDisable, if (app.isDisabled) "pm enable ${app.packageName}" else "pm disable-user --user 0 ${app.packageName}")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(if (app.isDisabled) Icons.Filled.CheckCircle else Icons.Filled.Block, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (app.isDisabled) s.appActionEnable else s.appActionDisable, textAlign = TextAlign.Center)
                            }
                            // 卸载
                            OutlinedButton(
                                contentPadding = actionPadding,
                                onClick = {
                                    showActionDialog = false
                                    pendingDanger = Triple(app, s.appActionUninstallTitle, if (app.isSystem) "pm uninstall -k --user 0 ${app.packageName}" else "pm uninstall ${app.packageName}")
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Filled.Delete, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.appActionUninstall, textAlign = TextAlign.Center)
                            }
                            // 清除缓存
                            OutlinedButton(
                                contentPadding = actionPadding,
                                onClick = {
                                    showActionDialog = false
                                    pendingDanger = Triple(app, s.appActionTrimCacheTitle, "pm trim-caches 999G")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CleaningServices, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.appActionClearCache, textAlign = TextAlign.Center)
                            }
                            // 清除数据
                            OutlinedButton(
                                contentPadding = actionPadding,
                                onClick = {
                                    showActionDialog = false
                                    showClearDataConfirm = true
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Filled.DeleteSweep, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.appActionClearData, textAlign = TextAlign.Center)
                            }
                            // 提取 APK 安装包 (ADB Sync RECV)
                            Button(
                                onClick = {
                                    showActionDialog = false
                                    triggerExtractApp(app)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Filled.Download, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.appActionDownload, textAlign = TextAlign.Center)
                            }

                            // 应用详情
                            OutlinedButton(
                                onClick = {
                                    showActionDialog = false
                                    Thread {
                                        val conn = AdbManager.connection
                                        if (conn != null) {
                                            val path = conn.shell("pm path ${app.packageName}").trim()
                                            val dump = conn.shell("dumpsys package ${app.packageName} | grep -E 'userId=|firstInstallTime|lastUpdateTime'").trim()
                                            appInfoText = "=== APK Path ===\n$path\n\n=== Package Dumpsys ===\n$dump"
                                            coroutineScope.launch(Dispatchers.Main) {
                                                showAppInfoDialog = true
                                            }
                                        }
                                    }.start()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Info, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.appActionInfo, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showActionDialog = false }) { Text(s.close) }
            }
        )
    }

    pendingDanger?.let { (app, action, command) ->
        AlertDialog(
            onDismissRequest = { pendingDanger = null },
            title = { Text(action + s.localized("？", "?", "?")) },
            text = { ScrollableDialogText("${app.label}\n${app.packageName}\n\n" + when {
                command.startsWith("pm trim-caches") -> s.appActionTrimCacheMsg
                command.startsWith("pm uninstall -k") -> s.appActionUninstallSystemMsg
                command.startsWith("pm uninstall") -> s.appActionUninstallMsg
                command.startsWith("pm disable") -> s.appActionDisableMsg
                command.startsWith("pm enable") -> s.appActionEnableMsg
                else -> s.appActionForceStopMsg
            }) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDanger = null
                    coroutineScope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                val conn = AdbManager.connection ?: error(s.terminalNotConnected)
                                RemoteFiles(conn).checked(command)
                            }
                        }
                        Toast.makeText(context, result.fold(
                            onSuccess = { s.fileOpCompleted },
                            onFailure = { it.message ?: s.fileOpFailed }
                        ), Toast.LENGTH_LONG).show()
                        refreshApps(true)
                    }
                }) { Text(s.confirm, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDanger = null }) { Text(s.cancel) } }
        )
    }

    // 弹窗 5：清除数据二次防误触确认警告
    if (showClearDataConfirm && selectedApp != null) {
        val app = selectedApp!!
        AlertDialog(
            onDismissRequest = { showClearDataConfirm = false },
            title = { Text(s.appActionClearDataConfirmTitle) },
            text = { ScrollableDialogText("${app.label}\n${app.packageName}\n\n${s.appActionClearDataConfirmMsg}") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDataConfirm = false
                        showActionDialog = false
                        Thread {
                            AdbManager.connection?.shell("pm clear ${app.packageName}")
                            coroutineScope.launch(Dispatchers.Main) {
                                Toast.makeText(context, s.appActionDataCleared, Toast.LENGTH_SHORT).show()
                                refreshApps(true)
                            }
                        }.start()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(s.appConfirmClear)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearDataConfirm = false }) { Text(s.cancel) }
            }
        )
    }

    // 弹窗 6：应用详细信息展示
    if (showAppInfoDialog) {
        AlertDialog(
            onDismissRequest = { showAppInfoDialog = false },
            title = { Text(s.appActionInfo) },
            text = {
                Text(
                    text = appInfoText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                )
            },
            confirmButton = {
                Button(onClick = { showAppInfoDialog = false }) { Text(s.confirm) }
            }
        )
    }

    // 弹窗 7：首次导出目录配置引导
    if (showExportGuideDialog) {
        AdaptiveActionDialog(
            onDismissRequest = { showExportGuideDialog = false },
            title = { Text(s.appDownloadDirGuideTitle) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.appDownloadDirGuideMsg, style = MaterialTheme.typography.bodyMedium)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { dirPickerLauncher.launch(null) },
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Folder, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(chosenDirDisplay.ifBlank { s.appDownloadDirSelectBtn }, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text(s.appDownloadDirReselectHint, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uri = chosenDirUri
                        if (uri != null) {
                            Prefs.appDownloadDirUri = uri.toString()
                            Prefs.appDownloadDirDisplay = chosenDirDisplay
                        } else if (Prefs.appDownloadDirUri.isNotBlank()) {
                            // 保持已有配置
                        } else {
                            Prefs.appDownloadDirDisplay = chosenDirDisplay
                        }
                        showExportGuideDialog = false
                        pendingExtractApp?.let { app ->
                            triggerExtractApp(app)
                        }
                    },
                    enabled = chosenDirUri != null || Prefs.appDownloadDirUri.isNotBlank()
                ) {
                    Text(s.confirm)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showExportGuideDialog = false }) { Text(s.cancel) }
            }
        )
    }
}






