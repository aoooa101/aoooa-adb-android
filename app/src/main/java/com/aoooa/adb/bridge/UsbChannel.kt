package com.aoooa.adb.bridge

import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager

/**
 * USB 传输通道：通过 UsbManager 直接打开设备的 ADB 接口。
 * ADB 接口特征：class=0xFF(255) subclass=0x42(66) protocol=0x01。
 *
 * 读写均采用 bulkTransfer 同步方式，与写操作统一 API，
 * 避免 UsbRequest 在部分设备上的兼容性问题。
 *
 * 读循环：轮询 bulkTransfer IN（超时 500ms），收到数据后回调 onData。
 */
class UsbChannel(
    private val onData: (ByteArray) -> Unit,
    private val onStatus: (String) -> Unit = {}
) : Channel {

    companion object {
        const val ADB_CLASS = 0xFF
        const val ADB_SUBCLASS = 0x42
        const val ADB_PROTOCOL = 0x01
        private const val READ_TIMEOUT_MS = 500
        private const val READ_BUF_SIZE = 16384
    }

    private var connection: UsbDeviceConnection? = null
    private var usbInterface: UsbInterface? = null
    private var bulkIn: UsbEndpoint? = null
    private var bulkOut: UsbEndpoint? = null
    private var readThread: Thread? = null
    private var successfulWriteLogs = 0

    @Volatile
    private var running = false

    /** 权限已授予后同步打开设备并启动读循环。 */
    fun connect(usbManager: UsbManager, device: UsbDevice): Boolean {
        return try {
            val iface = (0 until device.interfaceCount)
                .map { device.getInterface(it) }
                .firstOrNull {
                    it.interfaceClass == ADB_CLASS &&
                        it.interfaceSubclass == ADB_SUBCLASS &&
                        it.interfaceProtocol == ADB_PROTOCOL
                }
            if (iface == null) {
                onStatus("未找到 ADB 接口 (class 255/66/1)，设备可能未开启 USB 调试")
                return false
            }
            onStatus("找到 ADB 接口: #" + iface.id)

            val conn = usbManager.openDevice(device)
            if (conn == null) {
                onStatus("打开 USB 设备失败（可能被系统占用）")
                return false
            }
            onStatus("USB 设备已打开")

            if (!conn.claimInterface(iface, true)) {
                onStatus("声明 USB 接口失败（接口可能被其他应用占用）")
                conn.close()
                return false
            }
            onStatus("USB 接口已就绪并声明")

            var inEp: UsbEndpoint? = null
            var outEp: UsbEndpoint? = null
            for (i in 0 until iface.endpointCount) {
                val ep = iface.getEndpoint(i)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                    if (ep.direction == UsbConstants.USB_DIR_IN && inEp == null) inEp = ep
                    else if (ep.direction == UsbConstants.USB_DIR_OUT && outEp == null) outEp = ep
                }
            }
            if (inEp == null || outEp == null) {
                onStatus("未找到 bulk 端点 (IN=${inEp != null} OUT=${outEp != null})")
                conn.close()
                return false
            }
            onStatus("端点就绪: IN=" + inEp.endpointNumber + " OUT=" + outEp.endpointNumber)

            connection = conn
            usbInterface = iface
            bulkIn = inEp
            bulkOut = outEp
            running = true
            startReadLoop(conn, inEp)
            onStatus("USB 通道已启动")
            true
        } catch (e: Exception) {
            onStatus("USB 连接异常: " + e.message)
            close()
            false
        }
    }

    /**
     * 同步读循环：用 bulkTransfer 轮询替代 UsbRequest 异步方案。
     * 部分厂商 ROM 对 UsbRequest 兼容性不稳定，但 bulkTransfer 同步方式更通用。
     */
    private fun startReadLoop(conn: UsbDeviceConnection, inEp: UsbEndpoint) {
        readThread = Thread {
            var readCount = 0
            var failCount = 0
            val buf = ByteArray(READ_BUF_SIZE)
            while (running) {
                try {
                    val startedAt = android.os.SystemClock.elapsedRealtime()
                    val n = conn.bulkTransfer(inEp, buf, buf.size, READ_TIMEOUT_MS)
                    if (n < 0) {
                        // 超时或无数据，继续轮询
                        if (failCount++ < 3) {
                            onStatus("usb_read: bulkTransfer 超时（等待数据中...）")
                        }
                        if (android.os.SystemClock.elapsedRealtime() - startedAt < 20L) {
                            Thread.sleep(20)
                        }
                        continue
                    }
                    failCount = 0
                    val data = buf.copyOf(n)
                    readCount++
                    if (readCount <= 20) {
                        val preview = data.take(16).joinToString("") { "%02X".format(it) }
                        onStatus("usb_read #$readCount: ${data.size} 字节 [${preview}]")
                    }
                    onData(data)
                } catch (e: Exception) {
                    if (running && failCount++ < 5) {
                        onStatus("usb_read 异常: " + (e.message ?: "未知"))
                    }
                }
            }
        }.also {
            it.isDaemon = true
            it.start()
        }
    }

    @Synchronized
    override fun send(data: ByteArray): Boolean {
        val out = bulkOut ?: return false
        val conn = connection ?: return false
        return try {
            if (data.size <= 24) {
                // 仅 Header（无 Payload，如 OKAY, CLSE 等）
                val n = conn.bulkTransfer(out, data, data.size, 1000)
                if (n != data.size) {
                    onStatus("usb_send 失败: Header 短写 expected=${data.size} actual=$n")
                    return false
                }
                if (successfulWriteLogs < 20) {
                    successfulWriteLogs++
                    onStatus("usb_send 成功: ${data.size} 字节 (Header)")
                }
                true
            } else {
                // 按 ADB 规范分别发送 24 字节 Header 与 Payload
                val header = data.copyOfRange(0, 24)
                val nHdr = conn.bulkTransfer(out, header, 24, 1000)
                if (nHdr != 24) {
                    onStatus("usb_send 失败: Header 短写 expected=24 actual=$nHdr")
                    return false
                }

                val payload = data.copyOfRange(24, data.size)
                var offset = 0
                var segments = 0
                while (offset < payload.size) {
                    val chunk = minOf(payload.size - offset, out.maxPacketSize)
                    val n = conn.bulkTransfer(out, payload.copyOfRange(offset, offset + chunk), chunk, 1000)
                    if (n != chunk) {
                        onStatus("usb_send 失败: Payload 第${segments + 1}段短写 expected=$chunk actual=$n")
                        return false
                    }
                    offset += n
                    segments++
                }
                // 整包写入没有短包结束标记，发送 ZLP 通知设备本次数据传输结束。
                if (payload.size % out.maxPacketSize == 0 && conn.bulkTransfer(out, payload, 0, 1000) != 0) {
                    onStatus("usb_send 失败: ZLP 写入失败")
                    return false
                }
                if (successfulWriteLogs < 20) {
                    successfulWriteLogs++
                    onStatus("usb_send 成功: 24B Header + ${payload.size}B Payload (共${segments + 1}段)")
                }
                true
            }
        } catch (e: Exception) {
            onStatus("usb_send 异常: " + e.message)
            false
        }
    }

    override fun close() {
        running = false
        readThread?.interrupt()
        readThread = null
        try {
            usbInterface?.let { connection?.releaseInterface(it) }
        } catch (e: Exception) {
            onStatus("usb_close 释放接口异常: ${e.javaClass.simpleName}: ${e.message}")
        }
        try {
            connection?.close()
        } catch (e: Exception) {
            onStatus("usb_close 关闭连接异常: ${e.javaClass.simpleName}: ${e.message}")
        }
        connection = null
        usbInterface = null
        bulkIn = null
        bulkOut = null
    }
}