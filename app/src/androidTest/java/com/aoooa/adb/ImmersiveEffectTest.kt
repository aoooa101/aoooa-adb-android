package com.aoooa.adb

import android.os.Build
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.aoooa.adb.ui.control.ImmersiveEffect
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** 全屏会话的沉浸效果：进入时隐藏系统栏，退出后恢复，避免界面残留错误内边距。 */
class ImmersiveEffectTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun prepareDevice() {
        Assume.assumeFalse("模拟器上系统栏 insets 恢复行为不可靠，仅真机验证", isEmulator())
        // 模拟器长跑时可能已熄屏，熄屏状态下系统栏 insets 不报告可见，先唤醒并保持常亮
        val ui = InstrumentationRegistry.getInstrumentation().uiAutomation
        ui.executeShellCommand("input keyevent KEYCODE_WAKEUP").use { }
        ui.executeShellCommand("wm dismiss-keyguard").use { }
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            compose.activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        android.os.SystemClock.sleep(300)
    }

    private fun isEmulator(): Boolean =
        Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.contains("emulator", ignoreCase = true) ||
            Build.MODEL.contains("sdk", ignoreCase = true) ||
            Build.HARDWARE.contains("goldfish") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.PRODUCT.contains("sdk", ignoreCase = true)

    private fun barsVisible(): Boolean {
        val decor = compose.activity.window.decorView
        val insets = ViewCompat.getRootWindowInsets(decor) ?: return true
        return insets.isVisible(WindowInsetsCompat.Type.systemBars())
    }

    @Test
    fun hidesSystemBarsWhileActiveAndRestoresAfterLeaving() {
        var active by mutableStateOf(true)
        compose.setContent {
            if (active) ImmersiveEffect(enabled = true)
        }

        compose.waitUntil(timeoutMillis = 5_000) { !barsVisible() }
        assertTrue(!barsVisible())
        // 等待隐藏请求在系统侧稳定后再退出，避免恢复请求与隐藏请求相互抵消
        compose.waitForIdle()
        android.os.SystemClock.sleep(500)

        compose.runOnUiThread { active = false }
        compose.waitUntil(timeoutMillis = 10_000) { barsVisible() }
    }
}
