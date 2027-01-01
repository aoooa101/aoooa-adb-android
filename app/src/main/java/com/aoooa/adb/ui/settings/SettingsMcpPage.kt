package com.aoooa.adb.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aoooa.adb.AdbManager
import com.aoooa.adb.Prefs
import com.aoooa.adb.mcp.AdbMcpServer
import com.aoooa.adb.mcp.McpRuleEngine
import com.aoooa.adb.ui.SettingsSubPage
import com.aoooa.adb.ui.ScrollableDialogText
import com.aoooa.adb.ui.AdaptiveActionDialog
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.i18n.Strings

/**
 * MCP 设置主页面：
 * 1. 负责 MCP 服务的启停胶囊开关与局域网访问开关；
 * 2. 运行状态展示与多地址滚动防超限展示栏（支持点击一键复制）；
 * 3. 安全拦截规则独立二级菜单卡片（点击直达三级规则管理页面）；
 * 4. 服务配置独立二级菜单卡片（点击直达三级端口与密钥配置页面）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsMcpPage(
    s: Strings,
    onNavigate: (SettingsSubPage) -> Unit
) {
    val context = LocalContext.current
    var isRunning by AdbMcpServer.isRunning
    var allowLan by remember { mutableStateOf(Prefs.mcpAllowLan) }
    var showRestartDialog by remember { mutableStateOf(false) }
    var pendingLanState by remember { mutableStateOf(false) }
    var showLanWarnDialog by remember { mutableStateOf(false) }

    val ruleCount = remember { McpRuleEngine.loadRules().size }
    val port = Prefs.mcpPort
    val authStatusText = if (Prefs.mcpAuthEnabled) s.mcpAuthOn else s.mcpAuthOff

    val addresses by remember(isRunning, allowLan) {
        derivedStateOf {
            if (isRunning) AdbMcpServer.getListeningAddresses() else emptyList()
        }
    }

    // 服务运行中切换局域网/切回本机时，地址缓存需异步刷新（枚举网卡属阻塞操作）
    LaunchedEffect(isRunning, allowLan) {
        if (isRunning) AdbMcpServer.refreshListeningAddresses()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部导航栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onNavigate(SettingsSubPage.ROOT) }) {
                Icon(Icons.Filled.ArrowBack, contentDescription = s.back)
            }
            Text(
                text = s.settingsMcpTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. 服务控制与运行状态卡片
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.settingsMcpTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )

                            // 运行状态徽章
                            Surface(
                                shape = CircleShape,
                                color = if (isRunning) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (isRunning) s.mcpStatusRunning else s.mcpStatusStopped,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = s.settingsMcpDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(14.dp))

                        // 胶囊开关 1：开启 MCP 服务
                        FilterChip(
                            selected = isRunning,
                            onClick = {
                                if (isRunning) {
                                    AdbMcpServer.stop()
                                    Prefs.mcpEnabled = false
                                } else {
                                    val success = AdbMcpServer.start(context)
                                    Prefs.mcpEnabled = success
                                }
                            },
                            label = {
                                Text(
                                    text = s.mcpSwitchEnable,
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (isRunning) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (isRunning) Icons.Filled.CheckCircle else Icons.Filled.PlayCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(8.dp))

                        // 胶囊开关 2：允许局域网访问
                        FilterChip(
                            selected = allowLan,
                            onClick = {
                                val nextState = !allowLan
                                if (nextState) {
                                    // 开启局域网属于扩大暴露面的操作，先展示风险提示由用户决定是否同时开启鉴权
                                    showLanWarnDialog = true
                                } else if (isRunning) {
                                    pendingLanState = false
                                    showRestartDialog = true
                                } else {
                                    allowLan = false
                                    Prefs.mcpAllowLan = false
                                }
                            },
                            label = {
                                Text(
                                    text = s.mcpSwitchLan,
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (allowLan) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (allowLan) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        var enableHttp by remember { mutableStateOf(Prefs.mcpEnableHttp) }
                        var enableSse by remember { mutableStateOf(Prefs.mcpEnableSse) }
                        var maxClients by remember { mutableIntStateOf(Prefs.mcpMaxSseClients) }

                        // 模式 1：标准 HTTP 模式 (SHTTP) 胶囊滑动开关
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.mcpHttpModeTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = s.mcpHttpModeDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = enableHttp,
                                onCheckedChange = { checked ->
                                    if (!checked && !enableSse) {
                                        Toast.makeText(context, s.mcpModeKeepAtLeastOne, Toast.LENGTH_SHORT).show()
                                    } else {
                                        enableHttp = checked
                                        Prefs.mcpEnableHttp = checked
                                    }
                                }
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        // 模式 2：SSE 长连接模式 胶囊滑动开关
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.mcpSseModeTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = s.mcpSseModeDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = enableSse,
                                onCheckedChange = { checked ->
                                    if (!checked && !enableHttp) {
                                        Toast.makeText(context, s.mcpModeKeepAtLeastOne, Toast.LENGTH_SHORT).show()
                                    } else {
                                        enableSse = checked
                                        Prefs.mcpEnableSse = checked
                                    }
                                }
                            )
                        }

                        // 若开启 SSE，显示最大长连接数调节行
                        if (enableSse) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.mcpMaxClientsTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = s.mcpMaxClientsDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FilledTonalIconButton(
                                        onClick = {
                                            if (maxClients > 1) {
                                                maxClients--
                                                Prefs.mcpMaxSseClients = maxClients
                                            }
                                        },
                                        enabled = maxClients > 1
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "−")
                                    }
                                    Text(
                                        text = "$maxClients",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    )
                                    FilledTonalIconButton(
                                        onClick = {
                                            if (maxClients < 10) {
                                                maxClients++
                                                Prefs.mcpMaxSseClients = maxClients
                                            }
                                        },
                                        enabled = maxClients < 10
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "+")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. 监听地址展示栏卡片
            if (isRunning) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.mcpAddressTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                addresses.forEach { addr ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("MCP Address", addr))
                                                Toast.makeText(context, s.mcpCopySuccess, Toast.LENGTH_SHORT).show()
                                            }
                                    ) {
                                        Text(
                                            text = addr,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                            var selectedConfigMode by remember { mutableStateOf("SSE") }

                            // 动态构建官方标准客户端配置 JSON
                            val baseServerUrl = addresses.firstOrNull()?.trimEnd('/') ?: "http://127.0.0.1:$port"
                            val endpointUrl = if (selectedConfigMode == "SSE") {
                                "$baseServerUrl/sse"
                            } else {
                                "$baseServerUrl/mcp"
                            }

                            val generatedJson = remember(selectedConfigMode, baseServerUrl, Prefs.mcpAuthEnabled, Prefs.mcpAuthToken) {
                                if (Prefs.mcpAuthEnabled) {
                                    """{
  "mcpServers": {
    "aoooa": {
      "url": "$endpointUrl",
      "headers": {
        "Authorization": "Bearer ${Prefs.mcpAuthToken}"
      }
    }
  }
}"""
                                } else {
                                    """{
  "mcpServers": {
    "aoooa": {
      "url": "$endpointUrl"
    }
  }
}"""
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.mcpClientConfigTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = s.mcpClientConfigDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("MCP Config", generatedJson))
                                        Toast.makeText(context, s.mcpJsonCopiedNotice, Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.ContentCopy,
                                        contentDescription = s.copyJson,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            // 模式切换胶囊选择：SSE 与 SHTTP
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = selectedConfigMode == "SSE",
                                    onClick = { selectedConfigMode = "SSE" },
                                    label = { Text("SSE", fontWeight = if (selectedConfigMode == "SSE") FontWeight.Bold else FontWeight.Normal) }
                                )
                                FilterChip(
                                    selected = selectedConfigMode == "SHTTP",
                                    onClick = { selectedConfigMode = "SHTTP" },
                                    label = { Text("SHTTP", fontWeight = if (selectedConfigMode == "SHTTP") FontWeight.Bold else FontWeight.Normal) }
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            // 官方标准 JSON 展示框
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = generatedJson,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. 安全拦截规则独立二级菜单卡片
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(SettingsSubPage.MCP_RULES) },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Security,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = s.mcpMenuRulesTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${s.mcpMenuRulesSubtitle} (${ruleCount})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 4. 服务配置独立二级菜单卡片（支持自定义端口与密钥）
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(SettingsSubPage.MCP_CONFIG) },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Tune,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = s.mcpMenuConfigTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${s.port}: $port · ${s.mcpSwitchAuth}: $authStatusText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // 开启局域网访问前的风险提示弹窗：由用户自行决定是否同时启用令牌鉴权
    if (showLanWarnDialog) {
        val authAlreadyOn = Prefs.mcpAuthEnabled
        AdaptiveActionDialog(
            onDismissRequest = { showLanWarnDialog = false },
            icon = {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = s.mcpLanWarnTitle,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            },
            text = { ScrollableDialogText(s.mcpLanWarnMsg) },
            confirmButton = {
                Button(
                    onClick = {
                        if (!authAlreadyOn) {
                            Prefs.mcpAuthEnabled = true
                            AdbManager.log(I18n.current.logMcpLanAuthOn)
                        }
                        showLanWarnDialog = false
                        Prefs.mcpAllowLan = true
                        allowLan = true
                        if (isRunning) {
                            pendingLanState = true
                            showRestartDialog = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        if (authAlreadyOn) s.mcpLanWarnConfirm else s.mcpLanWarnEnableAuth,
                        textAlign = TextAlign.Center
                    )
                }
            },
            dismissButton = {
                if (authAlreadyOn) {
                    TextButton(onClick = { showLanWarnDialog = false }) {
                        Text(s.mcpLanWarnCancel)
                    }
                } else {
                    TextButton(
                        onClick = {
                            AdbManager.log(I18n.current.logMcpLanNoAuthChosen)
                            AdbManager.debugLog("[MCP] 安全提示: allowLan=true 且 authEnabled=false，按用户选择继续")
                            showLanWarnDialog = false
                            Prefs.mcpAllowLan = true
                            allowLan = true
                            if (isRunning) {
                                pendingLanState = true
                                showRestartDialog = true
                            }
                        }
                    ) {
                        Text(
                            text = s.mcpLanWarnKeepOpen,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        )
    }

    // 重启服务确认弹窗
    if (showRestartDialog) {
        AlertDialog(
            onDismissRequest = { showRestartDialog = false },
            title = { Text(s.mcpRestartDialogTitle) },
            text = { Text(s.mcpRestartDialogMsg) },
            confirmButton = {
                TextButton(
                    onClick = {
                        allowLan = pendingLanState
                        Prefs.mcpAllowLan = pendingLanState
                        showRestartDialog = false
                        AdbMcpServer.restart(context)
                    }
                ) {
                    Text(s.mcpRestartConfirm)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        allowLan = pendingLanState
                        Prefs.mcpAllowLan = pendingLanState
                        showRestartDialog = false
                    }
                ) {
                    Text(s.mcpRestartCancel)
                }
            }
        )
    }
}
