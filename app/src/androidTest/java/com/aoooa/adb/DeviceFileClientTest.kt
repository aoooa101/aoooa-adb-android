package com.aoooa.adb

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aoooa.adb.adb.AdbConnection
import com.aoooa.adb.adb.AdbPacket
import com.aoooa.adb.adb.DeviceFileClient
import com.aoooa.adb.bridge.Channel
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** 通过假设备通道验证 exec 与 Sync v1 的文件命令流程。 */
@RunWith(AndroidJUnit4::class)
class DeviceFileClientTest {

    private class Peer : Channel {
        lateinit var connection: AdbConnection
        private var nextRemote = 100
        private val streams = mutableMapOf<Int, Stream>()
        val services = mutableListOf<String>()
        val uploaded = ByteArrayOutputStream()
        var execReply = ""
        var uploadFailure: String? = null
        var syncResponder: ((Stream, String, String) -> Unit)? = null

        class Stream(val localId: Int, val remoteId: Int, val service: String) {
            val incoming = ByteArrayOutputStream()
            var requestId: String? = null
            var requestData: String? = null
            var requestComplete = false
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
                    if (service.startsWith("exec:")) {
                        write(stream, execReply.toByteArray())
                        connection.onData(AdbPacket(AdbPacket.CLSE, remoteId, localId).toBytes())
                    }
                }
                AdbPacket.WRTE -> {
                    val localId = packet.arg0
                    val stream = streams[localId] ?: return true
                    connection.onData(AdbPacket(AdbPacket.OKAY, packet.arg1, localId).toBytes())
                    stream.incoming.write(packet.payload)
                    if (!stream.requestComplete) {
                        val bytes = stream.incoming.toByteArray()
                        if (bytes.size < 8) return true
                        val length = ByteBuffer.wrap(bytes, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                        if (bytes.size < 8 + length) return true
                        stream.requestId = String(bytes, 0, 4, Charsets.US_ASCII)
                        stream.requestData = String(bytes, 8, length, Charsets.UTF_8)
                        stream.requestComplete = true
                        stream.incoming.reset()
                        stream.incoming.write(bytes, 8 + length, bytes.size - 8 - length)
                        syncResponder?.invoke(stream, stream.requestId!!, stream.requestData!!)
                    }
                    drainFrames(stream)
                }
                AdbPacket.OKAY, AdbPacket.CLSE -> Unit
                else -> Unit
            }
            return true
        }

        private fun drainFrames(stream: Stream) {
            var bytes = stream.incoming.toByteArray()
            var offset = 0
            while (true) {
                if (bytes.size - offset < 4) break
                val id = String(bytes, offset, 4, Charsets.US_ASCII)
                if (id == "DONE") {
                    if (bytes.size - offset < 8) break
                    offset += 8
                    val failure = uploadFailure
                    val reply = if (failure == null) {
                        ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                            .put("OKAY".toByteArray(Charsets.US_ASCII)).putInt(0).array()
                    } else {
                        syncFrame("FAIL", failure.toByteArray(Charsets.UTF_8))
                    }
                    write(stream, reply)
                    continue
                }
                if (bytes.size - offset < 8) break
                val length = ByteBuffer.wrap(bytes, offset + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                if (bytes.size - offset - 8 < length) break
                val payload = bytes.copyOfRange(offset + 8, offset + 8 + length)
                offset += 8 + length
                if (id == "DATA") uploaded.write(payload)
            }
            stream.incoming.reset()
            stream.incoming.write(bytes, offset, bytes.size - offset)
        }

        fun write(stream: Stream, bytes: ByteArray, max: Int = 4096) {
            var start = 0
            while (start < bytes.size) {
                val end = minOf(start + max, bytes.size)
                connection.onData(
                    AdbPacket(AdbPacket.WRTE, stream.remoteId, stream.localId,
                        bytes.copyOfRange(start, end)).toBytes()
                )
                start = end
            }
        }

        override fun close() = Unit
    }

    private fun fixture(block: (Peer, DeviceFileClient) -> Unit) {
        val peer = Peer()
        val connection = AdbConnection(peer)
        peer.connection = connection
        assertTrue(connection.connect())
        try {
            block(peer, DeviceFileClient(connection))
        } finally {
            connection.disconnect()
        }
    }

    private fun dent(name: String, mode: Int, size: Int, time: Int): ByteArray {
        val nameBytes = name.toByteArray(Charsets.UTF_8)
        val header = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(mode).putInt(size).putInt(time).putInt(nameBytes.size).array()
        return "DENT".toByteArray(Charsets.US_ASCII) + header + nameBytes
    }

    private fun doneFrame(): ByteArray = "DONE".toByteArray(Charsets.US_ASCII) + ByteArray(16)

    @Test
    fun execReturnsOutputAndClosesStream() = fixture { peer, client ->
        peer.execReply = "hello\n"
        assertEquals("hello\n", client.exec("echo hello"))
        assertEquals(listOf("exec:echo hello"), peer.services)
    }

    @Test
    fun listParsesDirectoryEntriesAndSkipsDotEntries() = fixture { peer, client ->
        peer.syncResponder = { stream, id, path ->
            assertEquals("LIST", id)
            assertEquals("/sdcard", path)
            peer.write(stream,
                dent(".", 0x4000, 0, 1) +
                    dent("file.txt", 0x8000, 12, 2) +
                    dent("..", 0x4000, 0, 3) +
                    dent("sub", 0x4000, 0, 4) +
                    doneFrame())
        }
        val entries = client.list("/sdcard")
        assertEquals(listOf("file.txt", "sub"), entries.map { it.name })
        assertEquals(0x8000, entries[0].mode)
        assertEquals(12L, entries[0].size)
        assertEquals(2L, entries[0].time)
    }

    @Test
    fun downloadWritesDataAndReportsProgress() = fixture { peer, client ->
        val content = "abc".toByteArray() + "defg".toByteArray()
        peer.syncResponder = { stream, id, path ->
            assertEquals("RECV", id)
            assertEquals("/a.bin", path)
            peer.write(stream,
                syncFrame("DATA", content.copyOfRange(0, 3)) +
                    syncFrame("DATA", content.copyOfRange(3, 7)) +
                    doneFrame())
        }
        val output = ByteArrayOutputStream()
        val progress = mutableListOf<Float>()
        client.download("/a.bin", output, content.size.toLong()) { progress += it }
        assertArrayEquals(content, output.toByteArray())
        assertEquals(1f, progress.last(), 0.0001f)
    }

    @Test
    fun downloadFailureRaisesDeviceMessage() = fixture { peer, client ->
        peer.syncResponder = { stream, id, _ ->
            assertEquals("RECV", id)
            peer.write(stream, syncFrame("FAIL", "No such file".toByteArray()))
        }
        val error = runCatching { client.download("/missing", ByteArrayOutputStream(), 0) {} }
        assertTrue(error.isFailure)
        assertTrue(error.exceptionOrNull()!!.message!!.contains("No such file"))
    }

    @Test
    fun uploadSendsDataAndWaitsForDeviceConfirmation() = fixture { peer, client ->
        val data = ByteArray(6000) { (it % 251).toByte() }
        peer.syncResponder = { _, id, path ->
            assertEquals("SEND", id)
            assertEquals("/remote.apk,33188", path)
        }
        val progress = mutableListOf<Float>()
        client.upload("/remote.apk", ByteArrayInputStream(data), data.size.toLong()) { progress += it }
        assertArrayEquals(data, peer.uploaded.toByteArray())
        assertEquals(1f, progress.last(), 0.0001f)
    }

    @Test
    fun uploadFailureRaisesDeviceMessage() = fixture { peer, client ->
        peer.uploadFailure = "device storage full"
        peer.syncResponder = { _, id, _ -> assertEquals("SEND", id) }
        val error = runCatching {
            client.upload("/remote.apk", ByteArrayInputStream(ByteArray(16)), 16) {}
        }
        assertTrue(error.isFailure)
        assertTrue(error.exceptionOrNull()!!.message!!.contains("device storage full"))
    }
}

private fun syncFrame(id: String, payload: ByteArray): ByteArray =
    ByteBuffer.allocate(8 + payload.size).order(ByteOrder.LITTLE_ENDIAN)
        .put(id.toByteArray(Charsets.US_ASCII)).putInt(payload.size).put(payload).array()
