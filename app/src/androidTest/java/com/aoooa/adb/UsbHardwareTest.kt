package com.aoooa.adb

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.SystemClock
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import com.aoooa.adb.bridge.UsbChannel
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class UsbHardwareTest {
    private val runner = InstrumentationRegistry.getInstrumentation()
    private val context = runner.targetContext
    private val usb by lazy { context.getSystemService(Context.USB_SERVICE) as UsbManager }

    private fun device(): UsbDevice? {
        val devices = usb.deviceList.values.filter { dev ->
            (0 until dev.interfaceCount).any { i ->
                val port = dev.getInterface(i)
                port.interfaceClass == UsbChannel.ADB_CLASS && port.interfaceSubclass == UsbChannel.ADB_SUBCLASS &&
                    port.interfaceProtocol == UsbChannel.ADB_PROTOCOL
            }
        }
        check(devices.size <= 1) { "请仅连接一台开启 USB 调试的手机" }
        return devices.singleOrNull()
    }

    private fun waitFor(step: String, condition: () -> Boolean) {
        val deadline = SystemClock.elapsedRealtime() + 60_000
        while (!condition()) {
            check(SystemClock.elapsedRealtime() < deadline) { "超时：$step" }
            SystemClock.sleep(200)
        }
    }

    private fun authorize(dev: UsbDevice) {
        if (usb.hasPermission(dev)) return
        val intent = Intent(context.packageName + ".USB_TEST_PERMISSION").setPackage(context.packageName)
        val result = PendingIntent.getBroadcast(context, dev.deviceId, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        try {
            usb.requestPermission(dev, result)
            waitFor("确认 USB 授权") {
                check(usb.deviceList.containsKey(dev.deviceName)) { "授权时设备已拔出" }
                usb.hasPermission(dev)
            }
        } finally { result.cancel() }
    }

    private fun open(dev: UsbDevice): UsbChannel {
        val reader = CountDownLatch(1)
        val channel = UsbChannel(onData = { reader.countDown() }, onStatus = {
            if (it.startsWith("usb_read:")) reader.countDown()
        })
        try {
            assertTrue("无法打开 USB 通道，请关闭其他占用接口的应用", channel.connect(usb, dev))
            assertTrue("读循环未启动", reader.await(5, TimeUnit.SECONDS))
            return channel
        } catch (error: Throwable) {
            channel.close()
            throw error
        }
    }

    @Test fun exerciseUsbHost() {
        assumeTrue(context.packageName == "com.aoooa.adb.hardwaretest")
        assertTrue("设备不支持 USB Host", context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST))
        val guide = runner.startActivitySync(Intent().setClassName(context, "com.aoooa.adb.UsbGuideActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        fun show(message: String) {
            runner.runOnMainSync { guide.findViewById<TextView>(android.R.id.text1).text = message }
            runner.sendStatus(2, android.os.Bundle().apply { putString("usbStep", message) })
        }
        try {
            show("请接入已开启 USB 调试的测试手机（60 秒）")
            waitFor("识别 USB 设备") { device() != null }
            val first = checkNotNull(device())
            if (!usb.hasPermission(first)) show("请允许 USB 访问，授权后保持连接（60 秒）")
            authorize(first)
            show("自动检查端点、读取、关闭和重新打开，请勿拔线")
            val port = (0 until first.interfaceCount).map { first.getInterface(it) }.first {
                it.interfaceClass == UsbChannel.ADB_CLASS && it.interfaceSubclass == UsbChannel.ADB_SUBCLASS &&
                    it.interfaceProtocol == UsbChannel.ADB_PROTOCOL
            }
            val bulk = (0 until port.endpointCount).map { port.getEndpoint(it) }
                .filter { it.type == android.hardware.usb.UsbConstants.USB_ENDPOINT_XFER_BULK && it.maxPacketSize > 0 }
            assertTrue("缺少输入端点", bulk.any { it.direction == android.hardware.usb.UsbConstants.USB_DIR_IN })
            assertTrue("缺少输出端点", bulk.any { it.direction == android.hardware.usb.UsbConstants.USB_DIR_OUT })
            val initial = open(first)
            initial.close()
            initial.close()
            assertFalse(initial.send(byteArrayOf()))
            val channel = open(first)
            try {
                show("现在请拔下数据线，等待下一条提示再插回（60 秒）")
                waitFor("拔线") { !usb.deviceList.containsKey(first.deviceName) }
            } finally { channel.close() }
            assertFalse(channel.send(byteArrayOf()))
            show("请重新插入同一台手机（60 秒）")
            waitFor("重新插入") { device() != null }
            val next = checkNotNull(device())
            assertEquals(first.vendorId, next.vendorId)
            assertEquals(first.productId, next.productId)
            show("请按需再次授权，正在测试重新打开")
            authorize(next)
            open(next).close()
            show("USB 通道测试通过")
            SystemClock.sleep(1500)
        } catch (error: Throwable) {
            show("测试失败：${error.message}")
            SystemClock.sleep(3500)
            throw error
        } finally { runner.runOnMainSync { guide.finish() } }
    }
}
