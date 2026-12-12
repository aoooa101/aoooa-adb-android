package com.aoooa.adb

import com.aoooa.adb.mcp.McpProtocol
import org.junit.Assert.*
import org.junit.Test

class McpProtocolTest {
    @Test fun knownRevisionIsEchoed() {
        for (v in listOf("2024-11-05", "2025-06-18", "2025-11-25")) {
            assertEquals(v, McpProtocol.negotiate(v))
            assertTrue(McpProtocol.acceptsHeader(v))
        }
    }
    @Test fun unknownRevisionOnlyFallsBackAtHandshake() {
        for (v in listOf("2025-03-26", "2026-07-28")) {
            assertEquals("2025-11-25", McpProtocol.negotiate(v))
            assertFalse(McpProtocol.acceptsHeader(v))
        }
    }
    @Test fun absentHeaderDiffersFromMissingHandshakeVersion() {
        assertTrue(McpProtocol.acceptsHeader(null))
        assertFalse(McpProtocol.acceptsHeader(""))
        assertNull(McpProtocol.negotiate(null))
        assertNull(McpProtocol.negotiate("invalid"))
    }
    @Test fun standaloneStreamIsNotLegacySse() {
        assertTrue(McpProtocol.postOnly("/mcp", "2025-11-25"))
        assertFalse(McpProtocol.postOnly("/sse", null))
        assertFalse(McpProtocol.postOnly("/mcp", null))
        assertTrue(McpProtocol.postOnly("/", "2025-06-18"))
        assertFalse(McpProtocol.postOnly("/mcp", "2024-11-05"))
    }
    @Test fun localOriginPolicy() {
        assertTrue(McpProtocol.acceptsOrigin(null))
        assertTrue(McpProtocol.acceptsOrigin("http://localhost:8080"))
        assertFalse(McpProtocol.acceptsOrigin(""))
        assertFalse(McpProtocol.acceptsOrigin("https://example.org"))
    }
}
