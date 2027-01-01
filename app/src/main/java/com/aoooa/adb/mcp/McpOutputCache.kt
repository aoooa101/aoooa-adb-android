package com.aoooa.adb.mcp

import kotlinx.coroutines.*
import java.util.UUID

internal data class McpOutputPage(
    val content: String,
    val number: Int,
    val totalPages: Int,
    val totalLines: Int
)

/**
 * 分页缓存数据块。
 * lines: 完整输出的行集合
 * pageSize: 每页行数限制
 * createdAt: 创建时间戳
 */
data class PagingSession(
    val sessionId: String,
    val command: String,
    val lines: List<String>,
    val pageSize: Int = 120,
    val createdAt: Long = System.currentTimeMillis()
) {
    val totalPages: Int
        get() = if (lines.isEmpty()) 1 else (lines.size + pageSize - 1) / pageSize

    fun getPage(page: Int): List<String> {
        val validPage = page.coerceIn(1, totalPages)
        val fromIndex = (validPage - 1) * pageSize
        val toIndex = (fromIndex + pageSize).coerceAtMost(lines.size)
        return lines.subList(fromIndex, toIndex)
    }

    fun isLastPage(page: Int): Boolean = page >= totalPages
}

/**
 * MCP 长输出单坑位缓存管理器：
 * 1. 仅当输出超出阈值时建立翻页缓存，短输出零内存开销；
 * 2. 单坑位互斥存储，新命令执行立即清理释放旧缓存；
 * 3. 内置 60 秒自动销毁协程定时器，读取至最后一页时即刻主动回收。
 */
internal class McpOutputCache {

    private val DEFAULT_PAGE_SIZE = 120
    private val CACHE_TTL_MS = 60_000L

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    @Volatile
    private var activeSession: PagingSession? = null

    @Volatile
    private var expireJob: Job? = null

    private val lock = Any()
    private var closed = false

    /** 连接释放后禁止在途任务重建分页状态。 */
    fun close() = synchronized(lock) {
        closed = true
        clearSession()
    }

    /**
     * 判定输出是否需要分页暂存。
     * 若超出单页上限，将旧缓存剔除并存入新会话，启动 60 秒倒计时自毁。
     */
    fun registerOutput(command: String, output: String, pageSize: Int = DEFAULT_PAGE_SIZE): McpOutputPage {
        val lines = output.split('\n')
        if (lines.size <= pageSize) {
            // 短输出不触发缓存机制，直接返回原内容
            clearSession()
            return McpOutputPage(output, 1, 1, lines.size)
        }

        val sessionId = UUID.randomUUID().toString()
        val session = PagingSession(
            sessionId = sessionId,
            command = command,
            lines = lines,
            pageSize = pageSize
        )

        synchronized(lock) {
            if (closed) return McpOutputPage("", 1, 1, 0)
            expireJob?.cancel()
            activeSession = session

            // 启动 60 秒超时自毁协程
            expireJob = scope.launch {
                delay(CACHE_TTL_MS)
                synchronized(lock) {
                    if (activeSession?.sessionId == sessionId) {
                        activeSession = null
                    }
                }
            }
        }

        return session.outputPage(1)
    }

    private fun PagingSession.outputPage(page: Int) = McpOutputPage(
        getPage(page).joinToString("\n"), page.coerceIn(1, totalPages), totalPages, lines.size
    )

    /**
     * 读取指定页码内容。
     * 若访问最后一页，则立即主动清理销毁缓存。
     */
    fun readPage(page: Int): McpOutputPage? {
        synchronized(lock) {
            val session = activeSession ?: return null
            if (session.isLastPage(page)) clearSession()
            return session.outputPage(page)
        }
    }

    /**
     * 主动清空并取消定时器。
     */
    fun clearSession() {
        synchronized(lock) {
            expireJob?.cancel()
            expireJob = null
            activeSession = null
        }
    }
}
