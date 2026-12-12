package com.aoooa.adb

import com.aoooa.adb.mcp.McpSseSessions
import java.io.PrintWriter
import java.io.StringWriter
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class McpSseSessionsTest {
    private val sessions = McpSseSessions()
    private val first = StringWriter()
    private val second = StringWriter()
    private val a = sessions.open(PrintWriter(first), 2)!!
    private val b = sessions.open(PrintWriter(second), 2)!!

    @Test fun httpResponseNeverGoesToAnOpenStream() {
        val route = sessions.route("/mcp", a.key, true, true) as McpSseSessions.Route.Accepted
        assertNull(route.session)
        assertEquals(200 to "result", route.respond("result", sessions::reply))
        assertEquals(202 to "", route.respond("", sessions::reply))
        assertEquals("", first.toString() + second.toString())
    }

    @Test fun sseReturnsAnEmptyAcknowledgementAndOnlyOneEvent() {
        val route = sessions.route("/messages", b.key, false, true) as McpSseSessions.Route.Accepted
        assertEquals(202 to "", route.respond("result", sessions::reply))
        assertEquals(202 to "", route.respond("", sessions::reply))
        assertEquals("", first.toString())
        assertEquals("event: message\r\ndata: result\r\n\r\n", second.toString())
    }

    @Test fun transportFlagsAndMissingEndpointsAreIndependent() {
        assertEquals(McpSseSessions.Route.Denied(403), sessions.route("/messages", a.key, true, false))
        assertEquals(McpSseSessions.Route.Denied(403), sessions.route("/mcp", "", false, true))
        assertEquals(McpSseSessions.Route.Denied(404), sessions.route("/messages", "", true, true))
    }

    @Test fun disconnectedRouteCannotDeliverOrRepopulateCache() {
        val route = sessions.route("/messages", a.key, true, true) as McpSseSessions.Route.Accepted
        sessions.remove(a)
        a.pages.registerOutput("cmd", "A1\nA2", 1)
        assertNull(a.pages.readPage(2))
        assertEquals(404 to "", route.respond("late", sessions::reply))
        assertEquals("", first.toString() + second.toString())
    }

    @After fun cleanup() = sessions.closeAll()

    @Test fun identicalRpcIdsUseDistinctEndpoints() {
        val one = """{"id":1,"result":"A"}"""
        val two = """{"id":1,"result":"B"}"""
        assertTrue(sessions.reply(sessions.resolve(a.endpoint.substringAfter('?'))!!, one))
        assertTrue(sessions.reply(sessions.resolve(b.endpoint.substringAfter('?'))!!, two))
        assertEquals("event: message\r\ndata: $one\r\n\r\n", first.toString())
        assertEquals("event: message\r\ndata: $two\r\n\r\n", second.toString())
    }

    @Test fun invalidAddressesNeverSelectAnotherClient() {
        sessions.remove(b)
        for (query in listOf("", "sessionId=unknown", b.key, a.key + "&" + b.key)) {
            assertNull(sessions.resolve(query))
        }
    }

    @Test fun limitAndReconnectDiscardDelayedReply() {
        assertNull(sessions.open(PrintWriter(first), 2))
        sessions.remove(a)
        val next = sessions.open(PrintWriter(first), 2)!!
        assertNotEquals(a.key, next.key)
        assertFalse(sessions.reply(a, "old"))
        assertEquals("", first.toString())
        assertTrue(sessions.active(next))
    }

    @Test fun notificationsDoNotWriteEmptyMessages() {
        assertFalse(sessions.reply(a, ""))
        assertTrue(sessions.ping(b))
        assertEquals("", first.toString())
        assertEquals(": ping\r\n\r\n", second.toString())
    }

    @Test fun disconnectOnlyClearsOwnPages() {
        a.pages.registerOutput("cmd", "1\nA", 1)
        b.pages.registerOutput("cmd", "1\nB", 1)
        sessions.remove(a)
        assertNull(a.pages.readPage(2))
        assertTrue(b.pages.readPage(2)!!.startsWith("B"))
    }

    @Test fun failedWriterReleasesSlot() {
        a.writer.close()
        assertFalse(sessions.reply(a, "failed"))
        assertEquals(1, sessions.size)
        assertTrue(sessions.active(b))
    }

    @Test fun stopClearsAllPagesAndRoutes() {
        a.pages.registerOutput("cmd", "1\nA", 1)
        sessions.closeAll()
        assertNull(a.pages.readPage(2))
        assertNull(sessions.resolve(b.key))
        assertEquals(0, sessions.size)
    }
}
