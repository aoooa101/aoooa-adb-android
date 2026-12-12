package com.aoooa.adb.mcp

import java.util.UUID

/** HTTP 会话独立于 TCP 连接；分页内容仍由 McpOutputCache 按 60 秒回收。 */
internal class McpHttpSessions(
    private val limit: Int = 64,
    private val clock: () -> Long = { System.nanoTime() / 1_000_000L }
) {
    class Entry(val version: String, var lastUse: Long) {
        val id = UUID.randomUUID().toString()
        val pages = McpOutputCache()
    }

    private val entries = mutableMapOf<String, Entry>()
    private fun expire(now: Long) {
        val it = entries.values.iterator()
        while (it.hasNext()) {
            val entry = it.next()
            if (now - entry.lastUse >= 1_800_000L) {
                it.remove()
                entry.pages.close()
            }
        }
    }

    @Synchronized fun open(version: String): Entry? {
        val now = clock()
        expire(now)
        if (entries.size >= limit) return null
        return Entry(version, now).also { entries[it.id] = it }
    }

    @Synchronized fun lookup(id: String): Entry? {
        val now = clock()
        expire(now)
        return entries[id]?.also { it.lastUse = now }
    }

    @Synchronized fun remove(id: String): Boolean {
        val entry = entries.remove(id) ?: return false
        entry.pages.close()
        return true
    }

    @Synchronized fun clear() {
        entries.values.forEach { it.pages.close() }
        entries.clear()
    }
}
