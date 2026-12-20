package com.aoooa.adb

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aoooa.adb.adb.AdbConnection
import com.aoooa.adb.adb.AdbPacket
import com.aoooa.adb.bridge.Channel
import com.aoooa.adb.files.FileIdentity
import com.aoooa.adb.files.FilePermissionKind
import com.aoooa.adb.files.FilePermissionOutcome
import com.aoooa.adb.files.FilePermissionReadException
import com.aoooa.adb.files.FilePermissions
import com.aoooa.adb.files.RemoteEntry
import com.aoooa.adb.files.RemoteFiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** 通过假设备通道验证文件权限读取、候选身份解析与修改校验流程。 */
@RunWith(AndroidJUnit4::class)
class RemoteFilesPermissionFlowTest {

    private class Peer : Channel {
        lateinit var connection: AdbConnection
        private var nextRemote = 500
        private val streams = mutableMapOf<Int, Stream>()
        val commands = mutableListOf<String>()
        val replies = ArrayDeque<(String) -> String>()

        class Stream(val localId: Int, val remoteId: Int, val service: String)

        private fun reply(stream: Stream, text: String) {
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
                    val stream = Stream(localId, remoteId, service)
                    streams[localId] = stream
                    connection.onData(AdbPacket(AdbPacket.OKAY, remoteId, localId).toBytes())
                    if (service.startsWith("exec:")) {
                        val command = service.removePrefix("exec:")
                        commands += command
                        reply(stream, replies.removeFirstOrNull()?.invoke(command).orEmpty())
                    }
                }
                AdbPacket.OKAY, AdbPacket.CLSE, AdbPacket.WRTE -> Unit
                else -> Unit
            }
            return true
        }

        override fun close() = Unit
    }

    private val entry = RemoteEntry("a", "/data/local/tmp/a", "-rw-r--r--", 10L, 1L)
    private val shell = FileIdentity(2000, "shell")
    private val before = FilePermissions(0x1A4, shell, shell, "-rw-r--r--", "10", "22")

    private fun replyFor(command: String, payload: String, rc: Int = 0): String {
        val marker = Regex("__PERMISSIONS_[0-9a-f]{32}__").find(command)?.value
            ?: error("missing permissions marker")
        return payload + "\n" + marker + rc + "\n"
    }

    private fun fixture(block: (Peer, RemoteFiles) -> Unit) {
        val peer = Peer()
        val connection = AdbConnection(peer)
        peer.connection = connection
        assertTrue(connection.connect())
        try {
            block(peer, RemoteFiles(connection))
        } finally {
            connection.disconnect()
        }
    }

    @Test fun permissionsParsesStatFields() = fixture { peer, files ->
        peer.replies += { command -> replyFor(command, "755|0|0|root|root|-rwxr-xr-x|10|22") }
        val perms = files.permissions(entry)
        assertEquals(0x1ED, perms.mode)
        assertEquals(FileIdentity(0, "root"), perms.owner)
        assertEquals(FileIdentity(0, "root"), perms.group)
        assertEquals("-rwxr-xr-x", perms.flags)
        assertEquals("10", perms.device)
        assertEquals("22", perms.inode)
    }

    @Test fun permissionsSurfacesDeviceMessageOnNonZeroExit() = fixture { peer, files ->
        peer.replies += { command -> replyFor(command, "stat: Permission denied", 1) }
        val error = assertThrows(FilePermissionReadException::class.java) { files.permissions(entry) }
        assertEquals("stat: Permission denied", error.message)
    }

    @Test fun permissionsRejectsMalformedOutput() = fixture { peer, files ->
        peer.replies += { command -> replyFor(command, "garbage") }
        assertThrows(FilePermissionReadException::class.java) { files.permissions(entry) }
    }

    @Test fun permissionCandidatesMergePasswdEntriesAndProcessIds() = fixture { peer, files ->
        val payload = listOf(
            "root:x:0:0:root:/:/system/bin/sh",
            "shell:x:2000:2000:shell:/:/system/bin/sh",
            "system:x:1000:1000:system:/:/system/bin/sh",
            "2000"
        ).joinToString("\n")
        peer.replies += { command -> replyFor(command, payload) }
        val list = files.permissionCandidates(FilePermissionKind.OWNER, shell)
        assertEquals(
            listOf(FileIdentity(2000, "shell"), FileIdentity(0, "root"), FileIdentity(1000, "system")),
            list
        )
        assertTrue(peer.commands.single().contains("passwd"))
    }

    @Test fun changeModeVerifiesWhenReadbackMatches() = fixture { peer, files ->
        peer.replies += { c -> replyFor(c, "644|2000|2000|shell|shell|-rw-r--r--|10|22") }
        peer.replies += { c -> replyFor(c, "") }
        peer.replies += { c -> replyFor(c, "755|2000|2000|shell|shell|-rwxr-xr-x|10|22") }
        val change = files.changePermission(entry, before, FilePermissionKind.MODE, 0x1EDL)
        assertEquals(FilePermissionOutcome.VERIFIED, change.outcome)
        assertEquals(0x1ED, change.observed?.mode)
        assertNull(change.rawError)
        assertTrue(peer.commands[1].contains("chmod 0755 -- '/data/local/tmp/a'"))
    }

    @Test fun changeModeReportsFailureWhenMutationFails() = fixture { peer, files ->
        peer.replies += { c -> replyFor(c, "644|2000|2000|shell|shell|-rw-r--r--|10|22") }
        peer.replies += { c -> replyFor(c, "chmod: Operation not permitted", 1) }
        peer.replies += { c -> replyFor(c, "644|2000|2000|shell|shell|-rw-r--r--|10|22") }
        val change = files.changePermission(entry, before, FilePermissionKind.MODE, 0x1EDL)
        assertEquals(FilePermissionOutcome.FAILED, change.outcome)
        assertEquals("chmod: Operation not permitted", change.rawError)
        assertEquals(0x1A4, change.observed?.mode)
    }

    @Test fun changeOwnerBuildsChownAndVerifies() = fixture { peer, files ->
        peer.replies += { c -> replyFor(c, "644|2000|2000|shell|shell|-rw-r--r--|10|22") }
        peer.replies += { c -> replyFor(c, "") }
        peer.replies += { c -> replyFor(c, "644|0|0|root|root|-rw-r--r--|10|22") }
        val change = files.changePermission(entry, before, FilePermissionKind.OWNER, 0L)
        assertEquals(FilePermissionOutcome.VERIFIED, change.outcome)
        assertEquals(FileIdentity(0, "root"), change.observed?.owner)
        assertTrue(peer.commands[1].contains("chown 0 -- '/data/local/tmp/a'"))
    }

    @Test fun unchangedRequestSkipsMutationCommand() = fixture { peer, files ->
        peer.replies += { c -> replyFor(c, "644|2000|2000|shell|shell|-rw-r--r--|10|22") }
        val change = files.changePermission(entry, before, FilePermissionKind.MODE, 0x1A4L)
        assertEquals(FilePermissionOutcome.UNCHANGED, change.outcome)
        assertEquals(1, peer.commands.size)
    }
}
