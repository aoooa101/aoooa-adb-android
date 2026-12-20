package com.aoooa.adb

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aoooa.adb.pairing.PairingActionReceiver
import com.aoooa.adb.ui.i18n.I18n
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 验证通知栏配对广播接收器对无效配对码与未捕获端口提示的处理。 */
@RunWith(AndroidJUnit4::class)
class PairingActionReceiverTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        Prefs.init(context)
    }

    private fun submit(code: String) {
        val intent = Intent(PairingActionReceiver.ACTION_PAIRING_SUBMIT).apply {
            setPackage(context.packageName)
            putExtra(PairingActionReceiver.EXTRA_PAIR_CODE, code)
        }
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            PairingActionReceiver().onReceive(context, intent)
        }
    }

    @Test
    fun invalidCodeLengthIsLoggedWithoutStartingPairing() {
        val before = AdbManager.logs.size
        submit("12345")
        val expected = String.format(I18n.current.logPairCodeInvalid, "12345")
        assertTrue(AdbManager.logs.drop(before).any { it.contains(expected) })
    }

    @Test
    fun missingDiscoveredPortIsLogged() {
        val before = AdbManager.logs.size
        submit("123456")
        assertTrue(AdbManager.logs.drop(before).any { it.contains(I18n.current.logPairPortNotCaptured) })
    }
}
