package com.aoooa.adb.ui.control

import android.app.Activity
import android.view.KeyEvent
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import com.aoooa.adb.ui.i18n.control
import com.aoooa.adb.ui.i18n.controlErrorMessage
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.ViewParent
import android.view.Window
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.aoooa.adb.AdbManager
import com.aoooa.adb.Prefs
import com.aoooa.adb.control.ControlSessionConfig
import com.aoooa.adb.control.ControlSessionManager
import com.aoooa.adb.control.ControlSessionPhase
import com.aoooa.adb.control.ScrcpyProtocol
import com.aoooa.adb.ui.i18n.Strings
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * HALF 使用半屏容器；FULL_COMPAT 使用全屏容器；视频均居中等比例显示。
 * 退出逻辑两种布局相同：系统返回键点一次提示，再点一次退出。
 */
enum class ControlDisplayMode {
    HALF,
    FULL_COMPAT
}

@Composable
fun ControlModeScreen(
    s: Strings,
    modifier: Modifier = Modifier
) {
    val connected by AdbManager.connected
    val isFastboot by AdbManager.isFastbootMode
    val deviceName by AdbManager.deviceName
    val phase by ControlSessionManager.phase
    val lastError by ControlSessionManager.lastError
    val activeConfig by ControlSessionManager.activeConfig
    val remoteName by ControlSessionManager.remoteDeviceName

    var maxSize by remember { mutableIntStateOf(Prefs.controlMaxSize) }
    var halfScreen by remember { mutableStateOf(Prefs.controlHalfScreen) }
    var allowControl by remember { mutableStateOf(Prefs.controlAllowControl) }
    var audioEnabled by remember { mutableStateOf(Prefs.controlAudioEnabled) }
    var statusHint by remember { mutableStateOf("") }
    val audioWarning by ControlSessionManager.audioWarning
    var lastBackUptime by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val canStart = connected && !isFastboot
    val preparing = phase == ControlSessionPhase.PREPARING
    val running = phase == ControlSessionPhase.RUNNING
    val displayMode = activeConfig?.displayMode
        ?: if (halfScreen) ControlDisplayMode.HALF else ControlDisplayMode.FULL_COMPAT
    val controlEnabled = activeConfig?.allowControl != false

    LaunchedEffect(lastError, phase, s) {
        if (phase == ControlSessionPhase.ERROR) {
            statusHint = s.controlErrorMessage(lastError)
        }
    }

    fun toastPressAgain() {
        Toast.makeText(context, s.controlPressAgainToExit, Toast.LENGTH_SHORT).show()
    }

    fun handleExitBack() {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastBackUptime < 2000L) {
            lastBackUptime = 0L
            scope.launch { ControlSessionManager.stop("back") }
        } else {
            lastBackUptime = now
            toastPressAgain()
        }
    }

    fun startSession() {
        if (!canStart || preparing || running) return
        statusHint = ""
        lastBackUptime = 0L
        scope.launch {
            val ok = ControlSessionManager.start(
                context = context.applicationContext,
                config = ControlSessionConfig(
                    maxSize = maxSize,
                    halfScreen = halfScreen,
                    allowControl = allowControl,
                    audioEnabled = audioEnabled
                )
            )
            if (!ok && ControlSessionManager.phase.value == ControlSessionPhase.ERROR) {
                statusHint = s.controlErrorMessage(ControlSessionManager.lastError.value)
            }
        }
    }

    BackHandler(enabled = preparing || (running && displayMode == ControlDisplayMode.HALF)) {
        handleExitBack()
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (!running || displayMode == ControlDisplayMode.HALF) {
            if (!running) {
                ControlSetupPane(
                    s = s,
                    connected = connected,
                    isFastboot = isFastboot,
                    deviceName = deviceName,
                    maxSize = maxSize,
                    halfScreen = halfScreen,
                    allowControl = allowControl,
                    audioEnabled = audioEnabled,
                    audioWarning = when {
                        !audioEnabled || audioWarning.isBlank() -> ""
                        audioWarning == "unsupported" -> s.controlAudioUnsupported
                        else -> s.control.audioFailed
                    },
                    preparing = preparing,
                    canStart = canStart,
                    statusHint = statusHint,
                    onMaxSizeChange = {
                        maxSize = it
                        Prefs.controlMaxSize = it
                    },
                    onHalfScreenChange = {
                        halfScreen = it
                        Prefs.controlHalfScreen = it
                    },
                    onAllowControlChange = {
                        allowControl = it
                        Prefs.controlAllowControl = it
                    },
                    onAudioEnabledChange = {
                        audioEnabled = it
                        Prefs.controlAudioEnabled = it
                        if (!it) {
                            // 关闭勾选时清掉历史警告
                            ControlSessionManager.audioWarning.value = ""
                        }
                    },
                    onConnect = { startSession() },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ControlSessionPane(
                    s = s,
                    displayMode = ControlDisplayMode.HALF,
                    maxSize = activeConfig?.maxSize ?: maxSize,
                    deviceLabel = remoteName.ifBlank { deviceName.ifBlank { s.statusConnected } },
                    controlEnabled = controlEnabled,
                    onDisconnect = { scope.launch { ControlSessionManager.stop("disconnect_btn") } },
                    onNavBack = { ControlSessionManager.injectNavBack() },
                    onNavHome = { ControlSessionManager.injectNavHome() },
                    onNavRecents = { ControlSessionManager.injectNavRecents() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

    }

    LaunchedEffect(connected, isFastboot, running) {
        if (running && (!connected || isFastboot)) {
            ControlSessionManager.stop(if (isFastboot) "fastboot" else "adb_lost")
            statusHint = if (isFastboot) s.controlStatusFastboot else s.controlStatusDisconnected
        }
    }
}

/**
 * 全屏控制会话层：直接绘制在主界面最上层（不使用 Dialog 窗口），
 * 使画面真正铺满整屏，并能对 Activity 窗口隐藏系统栏。
 * 仅在会话 RUNNING 且显示模式为 FULL_COMPAT 时由主界面调用。
 */
@Composable
fun ControlFullscreenSession(
    s: Strings,
    modifier: Modifier = Modifier
) {
    val activeConfig by ControlSessionManager.activeConfig
    val remoteName by ControlSessionManager.remoteDeviceName
    val deviceName by AdbManager.deviceName
    val controlEnabled = activeConfig?.allowControl != false
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var lastBackUptime by remember { mutableLongStateOf(0L) }

    fun handleExitBack() {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastBackUptime < 2000L) {
            lastBackUptime = 0L
            scope.launch { ControlSessionManager.stop("back") }
        } else {
            lastBackUptime = now
            Toast.makeText(context, s.controlPressAgainToExit, Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler(enabled = true) { handleExitBack() }
    ImmersiveEffect(enabled = true)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 兜底层：消费空白区域的触摸，避免穿透到下层页面。
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
                }
        )
        ControlSessionPane(
            s = s,
            displayMode = ControlDisplayMode.FULL_COMPAT,
            maxSize = activeConfig?.maxSize ?: Prefs.controlMaxSize,
            deviceLabel = remoteName.ifBlank { deviceName.ifBlank { s.statusConnected } },
            controlEnabled = controlEnabled,
            onDisconnect = { scope.launch { ControlSessionManager.stop("disconnect_btn") } },
            onNavBack = { ControlSessionManager.injectNavBack() },
            onNavHome = { ControlSessionManager.injectNavHome() },
            onNavRecents = { ControlSessionManager.injectNavRecents() },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun ImmersiveEffect(enabled: Boolean) {
    val view = LocalView.current
    val context = LocalContext.current
    DisposableEffect(enabled) {
        // 沉浸模式仅切换系统栏可见性；运行时修改 decorFits 会使 Compose 的 WindowInsets
        // 与窗口 fit 状态不同步，退出后界面保留错误的内边距。
        val window = view.findDialogWindow() ?: context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }

        fun hideBars() {
            if (enabled && controller != null) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }

        var active = true
        if (enabled && window != null && controller != null) {
            hideBars()
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            // 界面首次展示时可能尚未获得焦点，布局完成后再隐藏一次系统栏。
            window.decorView.post { if (active) hideBars() }
        }

        onDispose {
            active = false
            if (enabled) {
                controller?.show(WindowInsetsCompat.Type.systemBars())
            }
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

private fun View.findDialogWindow(): Window? {
    var parent: ViewParent? = this.parent
    while (parent != null) {
        if (parent is DialogWindowProvider) return parent.window
        parent = parent.parent
    }
    return null
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
private fun ControlSetupPane(
    s: Strings,
    connected: Boolean,
    isFastboot: Boolean,
    deviceName: String,
    maxSize: Int,
    halfScreen: Boolean,
    allowControl: Boolean,
    audioEnabled: Boolean,
    audioWarning: String,
    preparing: Boolean,
    canStart: Boolean,
    statusHint: String,
    onMaxSizeChange: (Int) -> Unit,
    onHalfScreenChange: (Boolean) -> Unit,
    onAllowControlChange: (Boolean) -> Unit,
    onAudioEnabledChange: (Boolean) -> Unit,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusText = when {
        isFastboot -> s.controlStatusFastboot
        connected -> s.controlStatusConnected.format(deviceName.ifBlank { s.statusConnected })
        else -> s.controlStatusDisconnected
    }
    val statusColor = when {
        isFastboot -> MaterialTheme.colorScheme.error
        connected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = s.controlTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = statusText,
                        color = statusColor,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    if (!connected || isFastboot) {
                        Text(
                            text = if (isFastboot) s.controlStatusFastboot else s.controlGoHomeConnect,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (statusHint.isNotBlank()) {
                        Text(
                            text = statusHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = s.controlQualityLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(480, 720, 1080).forEach { tier ->
                            FilterChip(
                                selected = maxSize == tier,
                                onClick = { if (!preparing) onMaxSizeChange(tier) },
                                enabled = !preparing,
                                label = { Text("${tier}p") }
                            )
                        }
                    }
                    Text(
                        text = s.controlQualityHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = halfScreen,
                        onCheckedChange = { if (!preparing) onHalfScreenChange(it) },
                        enabled = !preparing
                    )
                    Column(modifier = Modifier.padding(end = 8.dp)) {
                        Text(
                            text = s.controlHalfScreenLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = s.controlHalfScreenHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = allowControl,
                        onCheckedChange = { if (!preparing) onAllowControlChange(it) },
                        enabled = !preparing
                    )
                    Column(modifier = Modifier.padding(end = 8.dp)) {
                        Text(
                            text = s.controlAllowControlLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = s.controlAllowControlHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = audioEnabled,
                            onCheckedChange = { if (!preparing) onAudioEnabledChange(it) },
                            enabled = !preparing
                        )
                        Column(modifier = Modifier.padding(end = 8.dp)) {
                            Text(
                                text = s.controlAudioLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = s.controlAudioHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (audioWarning.isNotBlank()) {
                        Text(
                            text = audioWarning,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = s.controlPlaceholderReady,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider()
        Spacer(Modifier.height(10.dp))

        Button(
            onClick = onConnect,
            enabled = canStart && !preparing,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            // 按钮内容区用 Row+spacedBy 排布，避免 Spacer 命名参数在 CI 上编译翻车
            if (preparing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(s.controlConnecting)
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.Videocam,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(s.controlConnectBtn)
                }
            }
        }
    }
}

@Composable
private fun ControlSessionPane(
    s: Strings,
    displayMode: ControlDisplayMode,
    maxSize: Int,
    deviceLabel: String,
    controlEnabled: Boolean,
    onDisconnect: () -> Unit,
    onNavBack: () -> Unit,
    onNavHome: () -> Unit,
    onNavRecents: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (displayMode) {
            ControlDisplayMode.HALF -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.controlTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$deviceLabel · ${maxSize}p · " +
                                        if (controlEnabled) s.controlAllowControlLabel else s.controlReadonlyBadge,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = onDisconnect) {
                                Text(s.controlDisconnectBtn)
                            }
                        }
                    }

                    RemoteVideoSurface(
                        s = s,
                        controlEnabled = controlEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.58f)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.42f)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!controlEnabled) {
                            Text(
                                text = s.controlSessionStubHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                    }
                }
            }

            ControlDisplayMode.FULL_COMPAT -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    RemoteVideoSurface(
                        s = s,
                        controlEnabled = controlEnabled,
                        modifier = Modifier.fillMaxSize()
                    )
                    OutlinedButton(
                        onClick = onDisconnect,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Text(s.controlDisconnectBtn)
                    }
                }
            }
        }

        if (controlEnabled) {
            FloatingNavCluster(
                s = s,
                onBack = onNavBack,
                onHome = onNavHome,
                onRecents = onNavRecents,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** 视频按比例居中显示时的适配参数；返回 null 表示尺寸未知或容器无界，回退为填满。 */
internal data class VideoFit(val ratio: Float, val matchHeight: Boolean)

internal fun videoFit(videoWidth: Int, videoHeight: Int, maxWidth: Int, maxHeight: Int): VideoFit? {
    if (videoWidth <= 0 || videoHeight <= 0) return null
    if (maxWidth <= 0 || maxHeight <= 0 || maxWidth == Int.MAX_VALUE || maxHeight == Int.MAX_VALUE) return null
    val matchHeight = videoWidth.toLong() * maxHeight < videoHeight.toLong() * maxWidth
    return VideoFit(videoWidth.toFloat() / videoHeight, matchHeight)
}

@Composable
private fun RemoteVideoSurface(
    s: Strings,
    controlEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val videoW by ControlSessionManager.videoWidth
    val videoH by ControlSessionManager.videoHeight
    var hasSurface by remember { mutableStateOf(false) }
    val currentControlEnabled = androidx.compose.runtime.rememberUpdatedState(controlEnabled)
    val touchHandler = remember {
        com.aoooa.adb.control.RemoteTouchHandler { action, id, x, y, width, height ->
            ControlSessionManager.injectTouch(action, x, y, id, width, height)
        }
    }
    DisposableEffect(touchHandler) {
        onDispose { touchHandler.releaseAll() }
    }
    LaunchedEffect(controlEnabled) {
        if (!controlEnabled) touchHandler.releaseAll()
    }

    BoxWithConstraints(
        modifier = modifier
            .background(Color.Black)
            .border(1.dp, Color(0xFF1E293B))
    ) {
        val fit = videoFit(videoW, videoH, constraints.maxWidth, constraints.maxHeight)
        val videoModifier = if (fit != null) {
            Modifier.align(Alignment.Center)
                .aspectRatio(fit.ratio, matchHeightConstraintsFirst = fit.matchHeight)
        } else Modifier.fillMaxSize()
        AndroidView(
            factory = { ctx ->
                object : SurfaceView(ctx) {
                    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
                        super.onWindowFocusChanged(hasWindowFocus)
                        if (!hasWindowFocus) touchHandler.releaseAll()
                    }
                }.apply {
                    setZOrderMediaOverlay(true)
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            hasSurface = true
                            ControlSessionManager.attachSurface(holder.surface)
                        }

                        override fun surfaceChanged(
                            holder: SurfaceHolder,
                            format: Int,
                            width: Int,
                            height: Int
                        ) {
                            touchHandler.releaseAll()
                            ControlSessionManager.attachSurface(holder.surface)
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            touchHandler.releaseAll()
                            hasSurface = false
                            ControlSessionManager.attachSurface(null)
                        }
                    })
                    setOnTouchListener { v, event ->
                        if (!currentControlEnabled.value || !ControlSessionManager.allowControlNow) {
                            touchHandler.releaseAll()
                            return@setOnTouchListener false
                        }
                        touchHandler.updateGeometry(
                            com.aoooa.adb.control.RemoteTouchHandler.Geometry(
                                v.width, v.height,
                                ControlSessionManager.videoWidth.intValue,
                                ControlSessionManager.videoHeight.intValue
                            )
                        )
                        val contacts = (0 until event.pointerCount).map { index ->
                            com.aoooa.adb.control.RemoteTouchHandler.Contact(
                                event.getPointerId(index), event.getX(index), event.getY(index)
                            )
                        }
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN -> {
                                touchHandler.releaseAll()
                                v.parent?.requestDisallowInterceptTouchEvent(true)
                                touchHandler.down(contacts[event.actionIndex])
                            }
                            MotionEvent.ACTION_POINTER_DOWN -> {
                                touchHandler.move(contacts)
                                touchHandler.down(contacts[event.actionIndex])
                            }
                            MotionEvent.ACTION_MOVE -> touchHandler.move(contacts)
                            MotionEvent.ACTION_POINTER_UP -> {
                                touchHandler.move(contacts)
                                touchHandler.up(event.getPointerId(event.actionIndex))
                            }
                            MotionEvent.ACTION_UP -> {
                                touchHandler.move(contacts)
                                touchHandler.releaseAll()
                                v.parent?.requestDisallowInterceptTouchEvent(false)
                            }
                            MotionEvent.ACTION_CANCEL -> {
                                touchHandler.releaseAll()
                                v.parent?.requestDisallowInterceptTouchEvent(false)
                            }
                            else -> return@setOnTouchListener false
                        }
                        true
                    }
                }
            },
            modifier = videoModifier,
            update = { view ->
                touchHandler.updateGeometry(
                    com.aoooa.adb.control.RemoteTouchHandler.Geometry(
                        view.width, view.height, videoW, videoH
                    )
                )
            }
        )

        if (!hasSurface || videoW <= 0) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.dp,
                    color = Color(0xFF94A3B8)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = s.controlPlaceholderRunning,
                    color = Color(0xFF94A3B8),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
internal fun FloatingNavCluster(
    s: Strings,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        var expanded by remember { mutableStateOf(true) }
        var pressed by remember { mutableStateOf(false) }
        var activityTick by remember { mutableLongStateOf(0L) }
        val clusterWidthPx = with(density) { 56.dp.toPx() }
        val toolScrollState = rememberScrollState()
        LaunchedEffect(expanded) { toolScrollState.scrollTo(0) }
        val clusterHeightPx = with(density) { (if (expanded) 338.dp else 48.dp).toPx() }
        val needsScroll = expanded && clusterHeightPx > constraints.maxHeight
        val maxX = (constraints.maxWidth - clusterWidthPx).coerceAtLeast(0f)
        val maxY = (constraints.maxHeight - clusterHeightPx).coerceAtLeast(0f)

        var offsetX by remember { mutableFloatStateOf(maxX) }
        var offsetY by remember { mutableFloatStateOf(maxY * 0.42f) }
        var dockRight by remember { mutableStateOf(true) }

        LaunchedEffect(maxX, maxY) {
            offsetX = if (dockRight) maxX else 0f
            offsetY = offsetY.coerceIn(0f, maxY)
        }
        LaunchedEffect(expanded, pressed, activityTick) {
            if (expanded && !pressed) {
                kotlinx.coroutines.delay(5_000L)
                expanded = false
            }
        }

        Column(
            modifier = Modifier
                .offset {
                    IntOffset(
                        offsetX.coerceIn(0f, maxX).roundToInt(),
                        offsetY.coerceIn(0f, maxY).roundToInt()
                    )
                }
                .width(56.dp)
                .heightIn(max = maxHeight)
                .verticalScroll(toolScrollState, enabled = needsScroll)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        pressed = true
                        activityTick++
                        try {
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                            } while (event.changes.any { it.pressed })
                        } finally {
                            pressed = false
                            activityTick++
                        }
                    }
                }
                .pointerInput(maxX, maxY, needsScroll) {
                    val move: (androidx.compose.ui.input.pointer.PointerInputChange, androidx.compose.ui.geometry.Offset) -> Unit = { change, delta ->
                        change.consume()
                        offsetX = (offsetX + delta.x).coerceIn(0f, maxX)
                        offsetY = (offsetY + delta.y).coerceIn(0f, maxY)
                    }
                    val dock: () -> Unit = {
                        dockRight = offsetX >= maxX / 2f
                        offsetX = if (dockRight) maxX else 0f
                        activityTick++
                    }
                    if (needsScroll) {
                        detectDragGesturesAfterLongPress(onDragEnd = dock, onDragCancel = dock, onDrag = move)
                    } else {
                        detectDragGestures(onDragEnd = dock, onDragCancel = dock, onDrag = move)
                    }
                },
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!expanded) {
                FloatingNavButton(
                    icon = if (dockRight) Icons.Filled.ChevronLeft else Icons.Filled.ChevronRight,
                    label = s.control.expandTools,
                    onClick = { expanded = true; activityTick++ }
                )
            } else {
                FloatingNavButton(
                    icon = if (dockRight) Icons.Filled.ChevronRight else Icons.Filled.ChevronLeft,
                    label = s.control.collapseTools,
                    onClick = { expanded = false; activityTick++ }
                )
                FloatingNavButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    label = s.controlNavBack,
                    onClick = { activityTick++; onBack() }
                )
                FloatingNavButton(
                    icon = Icons.Filled.Home,
                    label = s.controlNavHome,
                    onClick = { activityTick++; onHome() }
                )
                FloatingNavButton(
                    icon = Icons.Filled.RadioButtonUnchecked,
                    label = s.controlNavRecents,
                    onClick = { activityTick++; onRecents() }
                )
                FloatingNavButton(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    label = s.control.volumeUp,
                    onClick = { activityTick++; ControlSessionManager.injectKey(KeyEvent.KEYCODE_VOLUME_UP) }
                )
                FloatingNavButton(
                    icon = Icons.AutoMirrored.Filled.VolumeDown,
                    label = s.control.volumeDown,
                    onClick = { activityTick++; ControlSessionManager.injectKey(KeyEvent.KEYCODE_VOLUME_DOWN) }
                )
            }
        }
    }
}

@Composable
private fun FloatingNavButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color(0xE6101829),
        shadowElevation = 4.dp,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}
