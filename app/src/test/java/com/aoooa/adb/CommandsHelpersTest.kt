package com.aoooa.adb

import com.aoooa.adb.ui.buildDynamicGrantCommands
import org.junit.Assert.assertEquals
import org.junit.Test

class CommandsHelpersTest {

    @Test fun dynamicGrantCommandsIncludePmGrantAndAppOps() {
        val commands = buildDynamicGrantCommands(
            "com.example.app",
            listOf(
                "android.permission.DUMP",
                "android.permission.PACKAGE_USAGE_STATS",
                "android.permission.DUMP"
            )
        )
        assertEquals(
            listOf(
                "pm grant com.example.app android.permission.DUMP",
                "pm grant com.example.app android.permission.PACKAGE_USAGE_STATS",
                "appops set com.example.app GET_USAGE_STATS allow"
            ),
            commands
        )
    }

    @Test fun dynamicGrantCommandsSkipAppOpsWhenPermissionHasNone() {
        val commands = buildDynamicGrantCommands("pkg", listOf("android.permission.READ_LOGS"))
        assertEquals(listOf("pm grant pkg android.permission.READ_LOGS"), commands)
    }

    @Test fun emptyPermissionListProducesNoCommands() {
        assertEquals(emptyList<String>(), buildDynamicGrantCommands("pkg", emptyList()))
    }
}
