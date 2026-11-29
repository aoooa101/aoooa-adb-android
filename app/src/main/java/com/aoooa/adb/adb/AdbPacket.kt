package com.aoooa.adb.adb

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * ADB 报文：24 字节头 + payload（little-endian）。
 *
 * 头结构：
 *   command      (4B)  - CNXN/AUTH/OPEN/WRTE/CLSE/OKAY
 *   arg0         (4B)  - 随命令变化（AUTH 类型 / 流 ID 等）
 *   arg1         (4B)  - 随命令变化
 *   payloadLength (4B)
 *   checksum     (4B)  - payload 字节和 & 0xffffffff
 *   magic        (4B)  - command ^ 0xffffffff
 */
class AdbPacket(
    val command: Int,
    val arg0: Int,
    val arg1: Int,
    val payload: ByteArray = ByteArray(0)
) {
    val payloadLength: Int get() = payload.size

    /** 序列化为字节流（24B 头 + payload） */
    fun toBytes(): ByteArray {
        val buf = ByteBuffer.allocate(24 + payload.size).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(command)
        buf.putInt(arg0)
        buf.putInt(arg1)
        buf.putInt(payload.size)
        buf.putInt(checksum(payload))
        buf.putInt(command xor -1)
        buf.put(payload)
        return buf.array()
    }

    companion object {
        // AOSP 标准小端序命令字：按 Little-Endian 写入后精确对应 ASCII 字符
        const val CNXN = 0x4e584e43 // 字节流: 43 4E 58 4E ("CNXN")
        const val AUTH = 0x48545541 // 字节流: 41 55 54 48 ("AUTH")
        const val OPEN = 0x4e45504f // 字节流: 4F 50 45 4E ("OPEN")
        const val OKAY = 0x59414b4f // 字节流: 4F 4B 41 59 ("OKAY")
        const val CLSE = 0x45534c43 // 字节流: 43 4C 53 45 ("CLSE")
        const val WRTE = 0x45545257 // 字节流: 57 52 54 45 ("WRTE")
        const val STLS = 0x534c5453 // 字节流: 53 54 4C 53 ("STLS", Android 11+ TLS 隧道协商)

        const val STLS_VERSION = 0x01000000

        const val AUTH_TOKEN = 1
        const val AUTH_SIGNATURE = 2
        const val AUTH_PUBLICKEY = 3

        const val VERSION = 0x01000000
        const val MAX_PAYLOAD = 4096

        fun checksum(payload: ByteArray): Int {
            var sum = 0L
            for (b in payload) sum += b.toInt() and 0xff
            return (sum and 0xffffffffL).toInt()
        }

        internal const val HEADER_SIZE = 24
        internal const val MAX_PAYLOAD_LIMIT = 1024 * 1024

        internal data class Header(val command: Int, val arg0: Int, val arg1: Int, val length: Int) {
            fun packet(payload: ByteArray) = AdbPacket(command, arg0, arg1, payload)
        }

        /** 包头不足时返回 null；包头非法时抛出 IOException。 */
        internal fun readHeader(buffer: ByteArray, maxPayload: Int): Header? {
            if (buffer.size < HEADER_SIZE) return null
            val input = ByteBuffer.wrap(buffer).order(ByteOrder.LITTLE_ENDIAN)
            val command = input.int
            val arg0 = input.int
            val arg1 = input.int
            val length = input.int
            input.int // checksum
            if (input.int != (command xor -1)) throw java.io.IOException("Invalid ADB packet magic")
            if (length < 0 || length > minOf(maxPayload, MAX_PAYLOAD_LIMIT)) {
                throw java.io.IOException("Invalid ADB payload length: $length (limit=$maxPayload)")
            }
            return Header(command, arg0, arg1, length)
        }

        /** 返回完整包及消费字节数，数据不足或包头非法时返回 null。 */
        fun tryParse(buffer: ByteArray): Pair<AdbPacket, Int>? {
            val header = try {
                readHeader(buffer, MAX_PAYLOAD_LIMIT)
            } catch (_: java.io.IOException) {
                null
            } ?: return null
            val end = HEADER_SIZE + header.length
            if (buffer.size < end) return null
            return header.packet(buffer.copyOfRange(HEADER_SIZE, end)) to end
        }
    }
}
