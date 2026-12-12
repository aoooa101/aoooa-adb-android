package com.aoooa.adb.mcp

import java.io.PrintWriter
import java.util.UUID

/** 每个 SSE 流持有独立消息地址和分页缓存；注册表锁不覆盖网络写入。 */
internal class McpSseSessions {
    class Session(val writer: PrintWriter) {
        val key = "sessionId=${UUID.randomUUID()}"
        val endpoint = "/messages?$key"
        val pages = McpOutputCache()
    }

    sealed class Route {
        data class Denied(val status: Int) : Route()
        class Accepted(val session: Session?) : Route() {
            fun respond(json: String, send: (Session, String) -> Boolean): Pair<Int, String> {
                if (json.isBlank()) return 202 to ""
                if (session == null) return 200 to json
                return if (send(session, json)) 202 to "" else 404 to ""
            }
        }
    }

    fun route(path: String, query: String, http: Boolean, sse: Boolean): Route {
        if (path != "/messages") return if (http) Route.Accepted(null) else Route.Denied(403)
        if (!sse) return Route.Denied(403)
        val session = resolve(query) ?: return Route.Denied(404)
        return Route.Accepted(session)
    }

    private val streams = mutableMapOf<String, Session>()
    val size: Int get() = synchronized(this) { streams.size }

    @Synchronized fun open(writer: PrintWriter, limit: Int): Session? {
        if (streams.size >= limit) return null
        return Session(writer).also { streams[it.key] = it }
    }

    @Synchronized fun resolve(query: String): Session? = streams[query]
    fun active(session: Session) = resolve(session.key) === session

    fun remove(session: Session) {
        synchronized(this) { if (streams[session.key] === session) streams.remove(session.key) }
        session.pages.close()
    }

    fun closeAll() {
        val removed = synchronized(this) { streams.values.toList().also { streams.clear() } }
        removed.forEach {
            it.pages.close()
            runCatching { it.writer.close() }
        }
    }

    fun ping(session: Session) = write(session, ": ping\r\n\r\n")

    fun reply(session: Session, json: String): Boolean =
        json.isNotBlank() && write(session, "event: message\r\ndata: $json\r\n\r\n")

    private fun write(session: Session, frame: String): Boolean = synchronized(session.writer) {
        if (!active(session)) return@synchronized false
        session.writer.print(frame)
        if (session.writer.checkError()) {
            remove(session)
            false
        } else true
    }
}
