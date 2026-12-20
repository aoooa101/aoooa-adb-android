package com.aoooa.adb

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aoooa.adb.adb.AdbConnection
import com.aoooa.adb.adb.AdbPacket
import com.aoooa.adb.adb.installStream
import com.aoooa.adb.bridge.Channel
import com.aoooa.adb.ui.i18n.I18n
import java.io.ByteArrayOutputStream
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 通过假设备服务流验证流式安装的 create / write / commit / abandon 流程。 */
@RunWith(AndroidJUnit4::class)
class InstallStreamTest {

    private class Peer : Channel {
        lateinit var connection: AdbConnection
        private var nextRemote = 300
        private val streams = mutableMapOf<Int, Stream>()
        val services = mutableListOf<String>()
        var createOutput = "Success: created install session [42]\n"
        var createFallbackOutput = "Success: created install session [43]\n"
        var writeOutput = "Success: streamed bytes\n"
        var commitOutput = "Success\n"
        var commitFallbackOutput = "Success\n"
        var abandonOutput = "Success\n"
        private var writeExpected = -1L

        class Stream(val localId: Int, val remoteId: Int, val service: String) {
            val incoming = ByteArrayOutputStream()
            var replied = false
        }

        override fun send(data: ByteArray): Boolean {
            val packet = AdbPacket.tryParse(data)?.first ?: return true
            when (packet.command) {
                AdbPacket.CNXN -> connection.onData(
                    AdbPacket(AdbPacket.CNXN, 0x01000001, 4096, "device::features=shell_v2\u0000".toByteArray()).toBytes()
                )
                AdbPacket.OPEN -> {
                    val localId = packet.arg0
                    val remoteId = nextRemote++
                    val service = packet.payload.decodeToString().trimEnd('\u0000')
                    services += service
                    val stream = Stream(localId, remoteId, service)
                    streams[localId] = stream
                    connection.onData(AdbPacket(AdbPacket.OKAY, remoteId, localId).toBytes())
                    when {
                        service.contains("install-write") -> {
                            writeExpected = Regex("-S (\\d+)").find(service)?.groupValues?.get(1)?.toLongOrNull() ?: -1L
                        }
                        service.startsWith("exec:cmd package install-create") -> reply(stream, createOutput)
                        service.contains("install-create") -> reply(stream, createFallbackOutput)
                        service.startsWith("exec:cmd package install-commit") -> reply(stream, commitOutput)
                        service.contains("install-commit") -> reply(stream, commitFallbackOutput)
                        service.contains("install-abandon") -> reply(stream, abandonOutput)
                    }
                }
                AdbPacket.WRTE -> {
                    val stream = streams[packet.arg0] ?: return true
                    connection.onData(AdbPacket(AdbPacket.OKAY, packet.arg1, stream.localId).toBytes())
                    if (stream.service.contains("install-write") && !stream.replied) {
                        stream.incoming.write(packet.payload)
                        if (writeExpected >= 0 && stream.incoming.size().toLong() >= writeExpected) {
                            reply(stream, writeOutput)
                        }
                    }
                }
                AdbPacket.OKAY, AdbPacket.CLSE -> Unit
                else -> Unit
            }
            return true
        }

        private fun reply(stream: Stream, text: String) {
            if (stream.replied) return
            stream.replied = true
            val bytes = text.toByteArray()
            var offset = 0
            while (offset < bytes.size) {
                val end = minOf(offset + 4096, bytes.size)
                connection.onData(
                    AdbPacket(AdbPacket.WRTE, stream.remoteId, stream.localId,
                        bytes.copyOfRange(offset, end)).toBytes()
                )
                offset = end
            }
            connection.onData(AdbPacket(AdbPacket.CLSE, stream.remoteId, stream.localId).toBytes())
        }

        override fun close() = Unit
    }

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        Prefs.init(context)
    }

    private fun fixture(block: (Peer, AdbConnection) -> Unit) {
        val peer = Peer()
        val connection = AdbConnection(peer)
        peer.connection = connection
        assertTrue(connection.connect())
        try {
            block(peer, connection)
        } finally {
            connection.disconnect()
        }
    }

    private fun apkFile(size: Int): File =
        File(context.cacheDir, "install-stream-test.apk").apply { writeBytes(ByteArray(size) { it.toByte() }) }

    @Test
    fun installStreamWritesCommitsAndReportsProgress() = fixture { peer, connection ->
        val file = apkFile(64)
        try {
            val progress = mutableListOf<Float>()
            val result = connection.installStream(file, false) { progress += it }
            assertEquals(I18n.current.installSuccessTag, result)
            assertEquals(
                listOf(
                    "exec:cmd package install-create -r -t -S 64",
                    "exec:cmd package install-write -S 64 42 base.apk -",
                    "exec:cmd package install-commit 42"
                ),
                peer.services
            )
            assertTrue(progress.isNotEmpty())
        } finally {
            file.delete()
        }
    }

    @Test
    fun createFailureFallsBackToPm() = fixture { peer, connection ->
        peer.createOutput = "Failure: no session"
        val file = apkFile(32)
        try {
            val result = connection.installStream(file, false) {}
            assertEquals(I18n.current.installSuccessTag, result)
            assertEquals("exec:cmd package install-create -r -t -S 32", peer.services[0])
            assertEquals("exec:pm install-create -r -t -S 32", peer.services[1])
            assertTrue(peer.services[2].contains("install-write -S 32 43"))
            assertEquals("exec:cmd package install-commit 43", peer.services[3])
        } finally {
            file.delete()
        }
    }

    @Test
    fun missingSessionIdReturnsCreateFailedMessage() = fixture { peer, connection ->
        peer.createOutput = "Failure: no session"
        peer.createFallbackOutput = "Failure: again"
        val file = apkFile(16)
        try {
            val result = connection.installStream(file, false) {}
            assertEquals(String.format(I18n.current.installSessionCreateFailed, "Failure: again"), result)
            assertFalse(peer.services.any { it.contains("install-abandon") })
        } finally {
            file.delete()
        }
    }

    @Test
    fun commitFailureAbandonsSession() = fixture { peer, connection ->
        peer.commitOutput = "Failure: commit denied"
        val file = apkFile(24)
        try {
            val result = connection.installStream(file, false) {}
            assertEquals("Failure: commit denied", result)
            assertTrue(peer.services.any { it == "exec:cmd package install-abandon 42" })
        } finally {
            file.delete()
        }
    }

    @Test
    fun disconnectedConnectionReportsNotConnected() = fixture { peer, connection ->
        connection.disconnect()
        val file = apkFile(8)
        try {
            assertEquals(I18n.current.installNotConnected, connection.installStream(file, false) {})
            assertTrue(peer.services.isEmpty())
        } finally {
            file.delete()
        }
    }

    @Test
    fun missingLocalApkIsReportedBeforeOpeningStreams() = fixture { peer, connection ->
        val missing = File(context.cacheDir, "missing-install-stream.apk")
        missing.delete()
        assertEquals(I18n.current.installLocalApkMissing, connection.installStream(missing, false) {})
        assertTrue(peer.services.isEmpty())
    }
}
