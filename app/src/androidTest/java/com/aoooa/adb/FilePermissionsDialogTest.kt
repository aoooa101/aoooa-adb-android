package com.aoooa.adb

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoooa.adb.files.FileIdentity
import com.aoooa.adb.files.FilePermissionChange
import com.aoooa.adb.files.FilePermissionKind
import com.aoooa.adb.files.FilePermissionOutcome
import com.aoooa.adb.files.FilePermissions
import com.aoooa.adb.ui.files.FilePermissionsDialog
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.i18n.filePermissions
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FilePermissionsDialogTest {
    @get:Rule val compose = createComposeRule()

    private val strings = I18n.en
    private val labels = strings.filePermissions
    private val shell = FileIdentity(2000, "shell")
    private val alternate = FileIdentity(1000, "system")
    private val initial = FilePermissions(0x1A4, shell, shell, "-rw-r--r--", "1", "2")
    private val requests = mutableListOf<Pair<FilePermissionKind, Long>>()

    private val loadFlags = mutableListOf<Boolean>()
    private val saveFlags = mutableListOf<Boolean>()

    private fun show(
        load: suspend (Boolean) -> FilePermissions = { initial },
        loadCandidates: (suspend (FilePermissionKind, FileIdentity, Boolean) -> List<FileIdentity>)? = null,
        result: FilePermissionChange = FilePermissionChange(initial, FilePermissionOutcome.VERIFIED),
        onClose: () -> Unit = {}
    ) {
        compose.setContent {
            MaterialTheme {
                FilePermissionsDialog(
                    s = strings,
                    load = { su -> loadFlags.add(su); load(su) },
                    loadCandidates = loadCandidates ?: { _, identity, _ -> listOf(identity, alternate) },
                    save = { _, kind, value, su -> saveFlags.add(su); requests.add(kind to value); result },
                    onClose = onClose
                )
            }
        }
    }

    private fun openMode() = compose.onNodeWithText(labels.field(labels.permissions, initial.label)).performClick()

    @Test fun changedModeSendsSelectedBitsAndShowsVerifiedResult() {
        show(result = FilePermissionChange(initial.copy(mode = 0x1A5, flags = "-rw-r--r-x"), FilePermissionOutcome.VERIFIED))
        openMode()
        val execute = compose.onNodeWithContentDescription(labels.field(labels.others, labels.execute))
        execute.assertIsOff().performClick().assertIsOn()
        compose.onNodeWithText(strings.confirm).performClick()
        compose.onNodeWithText(labels.verified).assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(FilePermissionKind.MODE to 0x1A5L), requests) }
    }

    @Test fun cancellingReturnsToSummaryWithoutSaving() {
        show()
        openMode()
        compose.onNodeWithText(strings.cancel).performClick()
        compose.onNodeWithText(labels.field(labels.permissions, initial.label)).assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, requests.size) }
    }

    @Test fun selectingOwnerEnablesConfirmationAndFailureDoesNotShowSuccess() {
        show(result = FilePermissionChange(initial, FilePermissionOutcome.FAILED))
        compose.onNodeWithText(labels.field(labels.changeOwner, shell.label)).performClick()
        compose.onNodeWithText(shell.label).performClick()
        compose.onNodeWithText(strings.confirm).assertIsNotEnabled()
        compose.onNodeWithText(alternate.label).performClick()
        compose.onNodeWithText(strings.confirm).assertIsEnabled().performClick()
        compose.onNodeWithText(labels.failed).assertIsDisplayed()
        compose.onNodeWithText(labels.verified).assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(FilePermissionKind.OWNER to alternate.id), requests) }
    }

    @Test fun elevatingWithSuReloadsAndSavesUsingSu() {
        show()
        compose.onNodeWithText(labels.elevate).performClick()
        compose.onNodeWithText(labels.field(labels.permissions, initial.label)).assertIsDisplayed()
        openMode()
        compose.onNodeWithContentDescription(labels.field(labels.others, labels.execute)).performClick()
        compose.onNodeWithText(strings.confirm).performClick()
        compose.runOnIdle {
            assertEquals(listOf(false, true), loadFlags)
            assertEquals(listOf(true), saveFlags)
            assertEquals(listOf(FilePermissionKind.MODE to 0x1A5L), requests)
        }
    }

    @Test fun readFailureShowsNoticeAndCloseInvokesCallback() {
        var closes = 0
        show(load = { _ -> throw IllegalStateException() }, onClose = { closes++ })
        compose.onNodeWithText(labels.unavailable).assertIsDisplayed()
        compose.onNodeWithText(strings.close).performClick()
        compose.runOnIdle { assertEquals(1, closes) }
    }

    @Test fun suReadFailureReturnsToSummarySoElevationCanBeUnchecked() {
        var closes = 0
        show(load = { su -> if (su) throw IllegalStateException() else initial }, onClose = { closes++ })
        compose.onNodeWithText(labels.elevate).performClick()
        compose.onNodeWithText(labels.unavailable).assertIsDisplayed()
        compose.onNodeWithText(strings.close).performClick()
        compose.onNodeWithText(labels.elevate).assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(listOf(false, true, false), loadFlags)
            assertEquals(0, closes)
        }
    }

    @Test fun suCandidateLoadFailureReturnsToSummarySoElevationCanBeUnchecked() {
        var closes = 0
        show(
            loadCandidates = { _, identity, su -> if (su) throw IllegalStateException() else listOf(identity, alternate) },
            onClose = { closes++ }
        )
        compose.onNodeWithText(labels.elevate).performClick()
        compose.onNodeWithText(labels.field(labels.changeOwner, shell.label)).performClick()
        compose.onNodeWithText(labels.unavailable).assertIsDisplayed()
        compose.onNodeWithText(strings.close).performClick()
        compose.onNodeWithText(labels.elevate).assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(listOf(false, true, false), loadFlags)
            assertEquals(0, closes)
        }
    }
}
