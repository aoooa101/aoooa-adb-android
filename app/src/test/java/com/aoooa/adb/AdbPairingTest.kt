package com.aoooa.adb

import com.aoooa.adb.pairing.AdbPairing
import com.aoooa.adb.ui.i18n.I18n
import org.junit.Assert.assertThrows
import org.junit.Test

class AdbPairingTest {
    private val encrypted = byteArrayOf(1)
    private val strings = I18n.en

    @Test
    fun validDeviceIdentityIsAccepted() {
        AdbPairing.verifyPeerInfo(1, encrypted, strings) { ByteArray(8192).apply { this[0] = 1 } }
    }

    @Test
    fun wrongReplyTypeAndEmptyReplyAreRejectedBeforeDecryption() {
        assertThrows(IllegalStateException::class.java) {
            AdbPairing.verifyPeerInfo(0, encrypted, strings) { throw AssertionError("Unexpected decryption") }
        }
        assertThrows(IllegalStateException::class.java) {
            AdbPairing.verifyPeerInfo(1, ByteArray(0), strings) { throw AssertionError("Unexpected decryption") }
        }
    }

    @Test
    fun wrongIdentitySizeAndTypeAreRejected() {
        assertThrows(IllegalStateException::class.java) {
            AdbPairing.verifyPeerInfo(1, encrypted, strings) { ByteArray(8191) }
        }
        assertThrows(IllegalStateException::class.java) {
            AdbPairing.verifyPeerInfo(1, encrypted, strings) { ByteArray(8192) }
        }
    }
}
