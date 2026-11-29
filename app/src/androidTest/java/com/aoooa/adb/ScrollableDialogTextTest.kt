package com.aoooa.adb

import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.aoooa.adb.ui.ScrollableDialogText
import com.aoooa.adb.ui.i18n.I18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ScrollableDialogTextTest {
    @get:Rule val compose = createComposeRule()

    @Test fun longDisclaimerScrollsWhileActionsRemainReachableAtLargeFontScale() {
        val strings = I18n.en
        var confirmed = 0
        var dismissed = 0
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.8f)) {
                    AlertDialog(
                        onDismissRequest = {},
                        modifier = Modifier.size(280.dp, 320.dp),
                        title = { Text(strings.disclaimerTitle) },
                        text = { ScrollableDialogText(strings.disclaimerContent) },
                        confirmButton = {
                            TextButton(onClick = { confirmed++ }) { Text(strings.disclaimerAgree) }
                        },
                        dismissButton = {
                            TextButton(onClick = { dismissed++ }) { Text(strings.disclaimerExit) }
                        }
                    )
                }
            }
        }

        val body = compose.onNode(hasScrollAction(), useUnmergedTree = true)
        val range = body.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        compose.runOnIdle { assertTrue(range.maxValue() > 0f) }
        body.performSemanticsAction(SemanticsActions.ScrollBy) { scroll -> scroll(0f, 180f) }
        compose.runOnIdle { assertTrue(range.value() > 0f) }
        compose.onNodeWithText(strings.disclaimerAgree).assertIsDisplayed().performClick()
        compose.onNodeWithText(strings.disclaimerExit).assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(1, confirmed)
            assertEquals(1, dismissed)
        }
    }
}
