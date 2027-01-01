package com.aoooa.adb

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.adb.AdbConnection
import com.aoooa.adb.adb.AdbPacket
import com.aoooa.adb.bridge.Channel
import com.aoooa.adb.files.RemoteEntry
import com.aoooa.adb.ui.AppListing
import com.aoooa.adb.ui.DirectoryListing
import com.aoooa.adb.ui.app.AppManagerScreen
import com.aoooa.adb.ui.app.ManagedAppItem
import com.aoooa.adb.ui.files.FileManagerScreen
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.theme.AoooaAdbTheme
import org.junit.After
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ManagerScrollTest {
    @get:Rule val compose = createComposeRule()
    private val ru = I18n.ru
    private val session = AdbManager::class.java.getDeclaredField("connection").apply { isAccessible = true }
    private lateinit var connection: AdbConnection
    private val cache get() = connection.managerCache

    @Before fun connect() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
        assumeTrue(!AdbManager.connected.value && AdbManager.connection == null && !AdbManager.isFastbootMode.value)
        connection = AdbConnection(object : Channel {
            override fun send(data: ByteArray): Boolean {
                if (AdbPacket.tryParse(data)?.first?.command != AdbPacket.CNXN) return false
                connection.onData(AdbPacket(AdbPacket.CNXN, 0x01000000, 4096).toBytes())
                return true
            }
            override fun close() = Unit
        })
        assertTrue(connection.connect())
        compose.runOnIdle {
            session.set(AdbManager, connection)
            AdbManager.connected.value = true
        }
    }

    @After fun disconnect() {
        if (!::connection.isInitialized) return
        compose.runOnUiThread {
            if (AdbManager.connection === connection) {
                AdbManager.connected.value = false
                session.set(AdbManager, null)
            }
            connection.disconnect()
        }
    }

    @Test fun failedRenameShowsErrorWithoutScrollingBackToControls() {
        cache.directory.finish(DirectoryListing("/sdcard", List(150) {
            RemoteEntry("file$it", "/sdcard/file$it", "-rw-r--r--", 100, 0)
        }))
        compose.setContent { AoooaAdbTheme { FileManagerScreen(ru) } }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(80)
        compose.onNodeWithText("file79").assertIsDisplayed()
        compose.onAllNodesWithContentDescription(ru.fileMore).onFirst().performClick()
        compose.onNodeWithText(ru.rename).performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("bad/name")
        compose.onNodeWithText(ru.confirm).performClick()
        compose.onNodeWithText(ru.fileInvalidName).assertIsDisplayed()
        compose.onNodeWithText(ru.close).assertIsDisplayed().performClick()
        compose.onNodeWithText("file79").assertIsDisplayed()
        compose.runOnIdle { assertEquals(80, cache.directoryScroll.value.first) }
    }

    @Test fun oversizedAppListingKeepsIndexAndOffsetAcrossPlaceholder() {
        val listing = AppListing(List(3001) { ManagedAppItem("test.app$it", "App $it", false, false, false) }, null)
        cache.apps.finish(listing)
        assertNull(cache.apps.state.value)
        cache.appScroll.value = 80 to 13
        assertTrue(cache.apps.start(false))
        compose.setContent { AoooaAdbTheme { AppManagerScreen(ru) } }
        compose.onNodeWithText("App 79").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(80 to 13, cache.appScroll.value)
            // Supply the rows after the placeholder has been measured.
            cache.apps.state.value = listing
            cache.apps.loading.value = false
        }
        compose.onNodeWithText("App 79").assertIsDisplayed()
        compose.runOnIdle { assertEquals(80 to 13, cache.appScroll.value) }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(90)
        compose.runOnIdle { assertEquals(90 to 0, cache.appScroll.value) }
    }
}
