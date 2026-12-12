package com.aoooa.adb

import com.aoooa.adb.mcp.McpHttpSessions
import org.junit.Assert.*
import org.junit.Test

class McpHttpSessionsTest {
    @Test fun reconnectKeepsPagesButClientsAreIndependent() {
        val registry = McpHttpSessions()
        val a = registry.open("2025-11-25")!!
        val b = registry.open("2025-11-25")!!
        a.pages.registerOutput("cmd", "first\nsecond", 1)
        assertNull(registry.lookup(b.id)!!.pages.readPage(2))
        assertTrue(registry.lookup(a.id)!!.pages.readPage(2)!!.startsWith("second"))
        registry.clear()
    }
    @Test fun deleteAndRestartInvalidateOnlyIntendedSessions() {
        val registry = McpHttpSessions()
        val a = registry.open("2025-06-18")!!
        val b = registry.open("2025-11-25")!!
        assertTrue(registry.remove(a.id))
        assertFalse(registry.remove(a.id))
        assertNull(registry.lookup(a.id))
        assertSame(b, registry.lookup(b.id))
        registry.clear()
        assertNull(registry.lookup(b.id))
    }
    @Test fun expiryReleasesCapacity() {
        var now = 0L
        val registry = McpHttpSessions(1) { now }
        val old = registry.open("2025-11-25")!!
        assertNull(registry.open("2025-11-25"))
        now = 1_800_000L
        assertNull(registry.lookup(old.id))
        assertNotNull(registry.open("2025-11-25"))
        registry.clear()
    }
}
