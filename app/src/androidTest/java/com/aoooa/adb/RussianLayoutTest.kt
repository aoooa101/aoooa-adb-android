package com.aoooa.adb

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.aoooa.adb.adb.proxy.ProxyPreferences
import com.aoooa.adb.files.RemoteEntry
import com.aoooa.adb.ui.CommandsScreen
import com.aoooa.adb.ui.KNOWN_ADB_APPS
import com.aoooa.adb.ui.PairOtherDeviceDialog
import com.aoooa.adb.ui.SettingsAboutPage
import com.aoooa.adb.ui.UpdateDownloadDialog
import com.aoooa.adb.ui.WirelessDebugContent
import com.aoooa.adb.ui.app.AppManagerScreen
import com.aoooa.adb.ui.files.DirectoryList
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.i18n.proxy
import com.aoooa.adb.ui.settings.SettingsAdbProxyPage
import com.aoooa.adb.ui.settings.SettingsGeneralPage
import com.aoooa.adb.ui.settings.SettingsPreferencesPage
import com.aoooa.adb.ui.settings.SettingsStoragePage
import com.aoooa.adb.ui.theme.ThemeMode
import com.aoooa.adb.ui.tools.AdbAuthorizationDialog
import com.aoooa.adb.ui.tools.AuthorizationCandidates
import com.aoooa.adb.util.UpdateDownloadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class RussianLayoutTest {
    @get:Rule val compose = createComposeRule()
    private val ru = I18n.ru

    @Before fun init() {
        Prefs.init(ApplicationProvider.getApplicationContext<Context>())
    }

    private fun visibleLabel(label: String, matcher: SemanticsMatcher = hasText(label)): TextLayoutResult {
        val text = compose.onNode(matcher, useUnmergedTree = true)
        text.performScrollTo().assertIsDisplayed()
        val results = mutableListOf<TextLayoutResult>()
        text.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val layout = results.single()
        assertFalse("$label: clipped vertically", layout.didOverflowHeight)
        // Compose 1.7 reconstructs the semantics paragraph at the parent's maximum
        // width. Compare the rendered lines, not that paragraph, with the text node.
        for (line in 0 until layout.lineCount) {
            val width = layout.getLineRight(line) - layout.getLineLeft(line)
            assertTrue("$label: line width $width > ${layout.size.width}", width <= layout.size.width + 1f)
        }
        return layout
    }

    @Test fun aboutActionsAreReadableOnShortScreens() {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.widthIn(max = 360.dp).heightIn(max = 440.dp)) {
                    SettingsAboutPage(ru, LocalContext.current, BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE.toLong(), { _, _ -> }, onNavigate = {})
                }
            }
        }
        val actionSize = visibleLabel(ru.checkUpdate).layoutInput.style.fontSize
        for (label in listOf(ru.aboutGoToRepo, ru.aboutHelpDocs)) {
            assertEquals(label, actionSize, visibleLabel(label).layoutInput.style.fontSize)
            val button = compose.onNodeWithText(label).fetchSemanticsNode().boundsInRoot
            val text = compose.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertEquals(label, button.center.x, text.center.x, 1f)
        }
    }

    @Test fun paletteKeepsLastOptionsVisible() {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.widthIn(max = 360.dp)) {
                    SettingsPreferencesPage(ru, "ru", ThemeMode.SYSTEM, 0xFF2563EBL, {}, {}, {}, {}, {})
                }
            }
        }
        val themeSize = visibleLabel(ThemeMode.SYSTEM.labelRu).layoutInput.style.fontSize
        for (color in listOf(ru.colorOrange, ru.colorCustom)) {
            compose.onNodeWithText(color).performScrollTo().assertIsDisplayed().assertWidthIsAtLeast(48.dp)
            assertEquals(color, themeSize, visibleLabel(color).layoutInput.style.fontSize)
        }
        val langValue = if (Prefs.isLanguageFollowSystem) ru.langSystem else ru.langRu
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(langValue))
        assertEquals(themeSize, visibleLabel(langValue).layoutInput.style.fontSize)
    }

    @Test fun proxyPortActionIsCentered() {
        val enabled = ProxyPreferences.enabled(ApplicationProvider.getApplicationContext())
        compose.setContent {
            MaterialTheme { Box(Modifier.widthIn(max = 300.dp)) { SettingsAdbProxyPage(ru) {} } }
        }
        val label = if (enabled) ru.proxy.savePortAndRestart else ru.proxy.savePort
        assertEquals(TextAlign.Center, visibleLabel(label).layoutInput.style.textAlign)
    }

    @Test fun storageActionCentersWrappedLinesBesideTheIcon() {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.widthIn(max = 300.dp)) {
                    SettingsStoragePage(ru, LocalContext.current, "0 B", {}, {}, {}, {})
                }
            }
        }
        val label = ru.storageClearAllDataBtn
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(label) and hasClickAction())
        val layout = visibleLabel(label, hasText(label) and hasAnyAncestor(hasClickAction()))
        assertTrue(layout.lineCount > 1)
        assertEquals(TextAlign.Center, layout.layoutInput.style.textAlign)
    }

    @Test fun authorizationActionsDoNotOverlap() {
        compose.setContent {
            MaterialTheme { AdbAuthorizationDialog(ru, "ru", false, onDismiss = {}) { _, _ -> } }
        }
        val grant = compose.onNode(hasText(ru.adbAuthGrantBtn.substringBefore("%d"), substring = true) and hasClickAction())
        val cancel = compose.onNodeWithText(ru.cancel)
        val grantBounds = grant.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val cancelBounds = cancel.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(grantBounds.bottom < cancelBounds.top || cancelBounds.right < grantBounds.left)
    }

    @Test fun authorizationListCanInspectAndDeselectApps() {
        val apps = KNOWN_ADB_APPS.take(3)
        val candidates = AuthorizationCandidates(apps.map { it.packageName }.toSet(), apps)
        compose.setContent {
            MaterialTheme {
                AdbAuthorizationDialog(ru, "ru", false, scan = { _, _ -> candidates }, onDismiss = {}) { _, _ -> }
            }
        }
        fun grant(count: Int) = compose.onNodeWithText(ru.adbAuthGrantBtn.format(count))
        compose.waitUntil(5000) {
            compose.onAllNodesWithText(ru.adbAuthGrantBtn.format(apps.size)).fetchSemanticsNodes().isNotEmpty()
        }
        val list = compose.onNode(hasScrollToIndexAction())
        list.performScrollToNode(hasText(apps.first().packageName))
        compose.onNodeWithText(apps.first().packageName).assertIsDisplayed().performClick()
        grant(apps.size - 1).assertIsDisplayed()
        list.performScrollToNode(hasText(ru.adbAuthSelectAll))
        compose.onNodeWithText(ru.adbAuthSelectAll).performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText(ru.adbAuthDeselectAll).performScrollTo().assertIsDisplayed().performClick()
        grant(0).assertIsDisplayed().assertIsNotEnabled()
    }

    @Test fun shortDirectoryListCanScrollPastControlsAndOpenFirstMenu() {
        val entry = RemoteEntry("example.txt", "/sdcard/example.txt", "-rw-r--r--", 120, 0)
        var selected: RemoteEntry? = null
        compose.setContent {
            MaterialTheme {
                DirectoryList(
                    ru, listOf(entry), rememberLazyListState(), busy = false,
                    onOpen = {}, onMore = { selected = it }, modifier = Modifier.height(144.dp)
                ) { Spacer(Modifier.height(220.dp)) }
            }
        }
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(entry.name))
        compose.onNodeWithText(entry.name).assertIsDisplayed()
        compose.onNodeWithContentDescription(ru.fileMore).assertIsDisplayed().performTouchInput { click() }
        compose.runOnIdle { assertEquals(entry, selected) }
    }

    @Test fun wirelessActionsKeepWholeLabelsOnNarrowScreens() {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.widthIn(max = 360.dp)) { WirelessDebugContent(ru) }
            }
        }
        for (label in listOf(ru.pairingSelf, ru.pairingOther, ru.copyLog, ru.clear)) {
            assertEquals(label, 1, visibleLabel(label).lineCount)
        }
    }

    @Test fun deleteRemainsAvailableAfterSelectingAll() {
        compose.setContent {
            MaterialTheme { CommandsScreen(ru, "ru", modifier = Modifier.widthIn(max = 360.dp)) }
        }
        compose.onNodeWithContentDescription(ru.cmdManage).performClick()
        compose.onNodeWithText(ru.cmdManage).performClick()
        compose.onNodeWithText(ru.selectAll).performClick()
        compose.onNodeWithText(ru.deselectAll).assertIsDisplayed()
        compose.onNodeWithText(ru.cmdDeleteBatch).assertIsDisplayed().assertIsEnabled().assertWidthIsAtLeast(80.dp)
    }

    @Test fun installerCanSwitchToFilePicker() {
        compose.setContent {
            MaterialTheme { Box(Modifier.height(144.dp)) { AppManagerScreen(ru) } }
        }
        compose.onNodeWithContentDescription(ru.fileActionInstall).performScrollTo().assertIsDisplayed().performClick()
        compose.onNode(hasText(ru.appSearchHint) and hasAnyAncestor(isDialog())).assertIsDisplayed()
        compose.onNodeWithContentDescription(ru.appSwitchMode).assertIsDisplayed().performClick()
        compose.onNodeWithText(ru.appInstallSwitchToFileHint).assertIsDisplayed()
    }

    @Test fun manualPairingCodeIsReachable() {
        compose.setContent { MaterialTheme { PairOtherDeviceDialog(ru) {} } }
        assertEquals(1, visibleLabel(ru.pairingSmartTab).lineCount)
        compose.onNodeWithText(ru.pairingManualTab).performClick()
        assertEquals(1, visibleLabel(ru.pairingCodeLabel).lineCount)
        compose.onAllNodes(hasSetTextAction()).onLast().performScrollTo()
            .assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }

    @Test fun batteryOptimizationActionFitsBelowDescription() {
        val language = mutableStateOf(ru)
        compose.setContent {
            MaterialTheme {
                Box(Modifier.widthIn(max = 360.dp)) { SettingsGeneralPage(language.value, {}, {}) }
            }
        }
        for (strings in listOf(ru, I18n.en, I18n.zh)) {
            compose.runOnIdle { language.value = strings }
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(strings.batteryOptTitle))
            visibleLabel(strings.batteryOptTitle)
            visibleLabel(strings.batteryOptDesc)
            val action = hasText(strings.batteryOptGoGrant) or hasText(strings.batteryOptGranted)
            visibleLabel("Battery optimization", action)
        }
    }

    @Test fun updateNotificationOptionsKeepWholeLabels() {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.widthIn(max = 360.dp)) { SettingsGeneralPage(ru, {}, {}) }
            }
        }
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(ru.pauseUpdatePermanent))
        for (label in listOf(ru.pauseUpdateNormal, ru.pauseUpdate7Days, ru.pauseUpdate14Days, ru.pauseUpdatePermanent)) {
            assertEquals(label, 1, visibleLabel(label).lineCount)
        }
    }

    @Test fun failedDownloadOnlyWarnsAboutCorruptionForHashMismatch() {
        val mismatch = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                UpdateDownloadDialog(ru, UpdateDownloadState.Failed("", mismatch.value), {}, {}, {})
            }
        }
        compose.onNodeWithText(ru.updateDownloadFailedMessage).assertIsDisplayed()
        compose.onNodeWithText(ru.updateVerifyFailedMessage).assertDoesNotExist()
        compose.runOnIdle { mismatch.value = true }
        compose.onNodeWithText(ru.updateVerifyFailedMessage).assertIsDisplayed()
        compose.onNodeWithText(ru.updateDownloadFailedMessage).assertDoesNotExist()
    }

    @Test fun emptySearchDoesNotSuggestAddingACommand() {
        compose.setContent { MaterialTheme { CommandsScreen(ru, "ru") } }
        compose.onNodeWithContentDescription(ru.cmdManage).performClick()
        compose.onNodeWithText(ru.searchCommands).performClick()
        compose.onNode(hasSetTextAction()).performTextInput("no-match-6598aaac")
        compose.onNodeWithText(ru.cmdNoMatches).assertIsDisplayed()
        compose.onNodeWithText(ru.cmdNoCommands).assertDoesNotExist()
    }

    @Test fun longCommandLeavesCategorySelectable() {
        compose.setContent { MaterialTheme { CommandsScreen(ru, "ru") } }
        compose.onNodeWithContentDescription(ru.cmdManage).performClick()
        compose.onNodeWithText(ru.cmdAddTitle).performClick()
        compose.onNode(hasSetTextAction() and hasText(ru.cmdContentLabel))
            .performTextReplacement("echo example\n".repeat(20))
        visibleLabel(ru.cmdCategoryNameLabel)
        val category = compose.onNode(hasText(ru.catFramework) and hasAnyAncestor(isDialog()))
        category.performScrollTo().assertIsDisplayed().performClick().assertIsSelected()
    }
}
