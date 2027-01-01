package com.aoooa.adb

import com.aoooa.adb.mcp.AdbMcpServer
import com.aoooa.adb.mcp.McpOutputCache
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class McpHandshakeTest {
    private fun rpc(body: String): String = runBlocking {
        val cache = McpOutputCache()
        try { AdbMcpServer.handleJsonRpcRequest(body, cache) } finally { cache.close() }
    }

    @Test fun initializeUsesNegotiatedVersionAndBuildIdentity() {
        for ((requested, expected) in listOf("2024-11-05" to "2024-11-05", "2025-11-25" to "2025-11-25", "2026-07-28" to "2025-11-25")) {
            val body = """{"jsonrpc":"2.0","id":"a","method":"initialize","params":{"protocolVersion":"$requested","capabilities":{},"clientInfo":{"name":"test","version":"1"}}}"""
            val response = JSONObject(rpc(body))
            assertEquals("a", response.getString("id"))
            val result = response.getJSONObject("result")
            assertEquals(expected, result.getString("protocolVersion"))
            assertEquals(BuildConfig.VERSION_NAME, result.getJSONObject("serverInfo").getString("version"))
            assertTrue(result.getJSONObject("capabilities").has("tools"))
        }
    }
    @Test fun notificationsAndResponsesHaveNoReply() {
        assertEquals("", rpc("""{"jsonrpc":"2.0","method":"notifications/initialized"}"""))
        assertEquals("", rpc("""{"jsonrpc":"2.0","id":1,"result":{}}"""))
    }
    @Test fun invalidInputsHaveDistinctErrorCodes() {
        val inputs = mapOf("{" to -32700, "[]" to -32600,
            """{"jsonrpc":"2.0","method":"initialize","id":2,"params":{}}""" to -32602,
            """{"jsonrpc":"2.0","method":"unknown","id":3}""" to -32601)
        for ((body, code) in inputs) assertEquals(code, JSONObject(rpc(body)).getJSONObject("error").getInt("code"))
    }
    @Test fun handshakeCreatesOnlyHttpSessions() = runBlocking {
        val registry = com.aoooa.adb.mcp.McpHttpSessions()
        val pages = McpOutputCache()
        val init = """{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-11-25","capabilities":{},"clientInfo":{"name":"test","version":"1"}}}"""
        try {
            val result = AdbMcpServer.dispatchRpc(init, pages, true, registry)
            val id = requireNotNull(result.sessionId)
            val entry = requireNotNull(registry.lookup(id))
            assertEquals("2025-11-25", entry.version)
            assertNull(AdbMcpServer.dispatchRpc(init, pages, false, registry).sessionId)
            assertNull(AdbMcpServer.dispatchRpc(init.replace("2025-11-25", "2024-11-05"), pages, true, registry).sessionId)
            val ping = AdbMcpServer.dispatchRpc("""{"jsonrpc":"2.0","id":8,"method":"ping"}""", entry.pages, false, registry)
            assertEquals(8, JSONObject(ping.json).getInt("id"))
            assertNull(ping.sessionId)
        } finally { pages.close(); registry.clear() }
    }

    @Test fun trailingJsonDoesNotDispatch() {
        val body = """{"jsonrpc":"2.0","id":1,"method":"ping"}{}"""
        assertEquals(-32700, JSONObject(rpc(body)).getJSONObject("error").getInt("code"))
    }

    @Test fun pingPreservesNumericId() {
        val reply = JSONObject(rpc("""{"jsonrpc":"2.0","id":0,"method":"ping"}"""))
        assertEquals(0, reply.getInt("id"))
        assertTrue(reply.has("result"))
    }

    @Test fun initializeAndToolsExposePngIcons() {
        val modern = """{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-11-25","capabilities":{},"clientInfo":{"name":"test","version":"1"}}}"""
        val serverInfo = JSONObject(rpc(modern)).getJSONObject("result").getJSONObject("serverInfo")
        assertTrue(serverInfo.has("icons"))
        val serverIcon = serverInfo.getJSONArray("icons").getJSONObject(0)
        assertTrue(serverIcon.getString("src").startsWith("data:image/png;base64,"))
        assertEquals("image/png", serverIcon.getString("mimeType"))

        val legacy = """{"jsonrpc":"2.0","id":2,"method":"initialize","params":{"protocolVersion":"2024-11-05","capabilities":{},"clientInfo":{"name":"test","version":"1"}}}"""
        val legacyInfo = JSONObject(rpc(legacy)).getJSONObject("result").getJSONObject("serverInfo")
        assertFalse(legacyInfo.has("icons"))

        val tools = JSONObject(rpc("""{"jsonrpc":"2.0","id":3,"method":"tools/list"}""")).getJSONObject("result").getJSONArray("tools")
        assertTrue(tools.length() >= 2)
        for (i in 0 until tools.length()) {
            val tool = tools.getJSONObject(i)
            assertTrue(tool.getString("name"), tool.has("icons"))
            val src = tool.getJSONArray("icons").getJSONObject(0).getString("src")
            assertTrue(src.startsWith("data:image/png;base64,"))
        }
    }
}
