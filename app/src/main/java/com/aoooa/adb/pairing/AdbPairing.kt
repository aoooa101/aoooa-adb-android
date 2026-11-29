package com.aoooa.adb.pairing

import android.content.Context
import com.aoooa.adb.AdbManager
import com.aoooa.adb.adb.AdbCrypto
import com.aoooa.adb.adb.ConnectPortRegistry
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.i18n.logWirelessPairingTimeout
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import org.conscrypt.Conscrypt

/**
 * Android 11+ 无线配对逻辑：处理 TLS 1.3 握手、SPAKE2 密钥协商与公钥注册。
 */
object AdbPairing {

    private const val HEADER_VERSION = 1.toByte()
    private const val TYPE_SPAKE2_MSG = 0.toByte()
    private const val TYPE_PEER_INFO = 1.toByte()
    private const val PEER_INFO_SIZE = 8192

    private val CLIENT_NAME = "adb pair client\u0000".toByteArray(Charsets.UTF_8)
    private val SERVER_NAME = "adb pair server\u0000".toByteArray(Charsets.UTF_8)
    private val HKDF_INFO = "adb pairing_auth aes-128-gcm key".toByteArray(Charsets.UTF_8)

    /**
     * 执行 Android 11+ 无线配对流程：
     * 1. 与系统配对服务端建立 TLS 连接并导出 keying material
     * 2. 执行 SPAKE2 密码协商校验配对码
     * 3. 加密注入本端 ADB RSA 公钥与身份 (aoooa-adb@aoooa101)
     * 4. 配对成功后自动直连真实无线调试主端口
     */
    fun pair(context: Context, host: String, port: Int, password: String, onComplete: (Boolean) -> Unit) {
        Thread {
            var rawSocket: Socket? = null
            var sslSocket: SSLSocket? = null
            try {
                AdbManager.debugLog("正在连接无线配对端口: $host:$port ...")
                val crypto = AdbCrypto(context)

                val conscryptProvider = Conscrypt.newProvider()
                java.security.Security.insertProviderAt(conscryptProvider, 1)
                val sslContext = SSLContext.getInstance("TLSv1.3", conscryptProvider)
                val trustManager = arrayOf<TrustManager>(object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                        if (chain.isNullOrEmpty()) {
                            throw java.security.cert.CertificateException("Client certificate chain is empty")
                        }
                    }
                    // 对齐 AOSP adb 客户端: 配对场景对服务端证书不做 X.509 语义校验
                    // (官方 SetCertVerifyCallback 直接 return 1)。安全由 SPAKE2 配对码 +
                    // TLS EKM 通道绑定 + 设备端 adb_keys 公钥白名单共同保证
                    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                        if (chain.isNullOrEmpty()) {
                            throw java.security.cert.CertificateException("Server certificate chain is empty")
                        }
                    }
                    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
                })
                sslContext.init(arrayOf(crypto.getKeyManager()), trustManager, SecureRandom())

                rawSocket = Socket()
                rawSocket.connect(InetSocketAddress(host, port), 8000)
                rawSocket.tcpNoDelay = true
                rawSocket.soTimeout = 15_000

                sslSocket = sslContext.socketFactory.createSocket(rawSocket, host, port, true) as SSLSocket
                sslSocket.enabledProtocols = arrayOf("TLSv1.3")
                sslSocket.useClientMode = true
                sslSocket.soTimeout = rawSocket.soTimeout
                sslSocket.startHandshake()

                AdbManager.debugLog("TLS 握手完成，正在导出通道绑定密钥 (EKM)...")
                val ekm = exportKeyingMaterial(sslSocket, "adb-label\u0000", 64)
                if (ekm == null) {
                    throw IllegalStateException(I18n.current.pairEkmExportFailed)
                }
                AdbManager.debugLog("EKM 导出成功: 长度=${ekm.size} 协议=${sslSocket.session.protocol} cipher=${sslSocket.session.cipherSuite}")
                val fullPassword = password.toByteArray(Charsets.UTF_8) + ekm

                val inStream = DataInputStream(sslSocket.inputStream)
                val outStream = DataOutputStream(sslSocket.outputStream)

                // 1. SPAKE2 密钥协商
                AdbManager.debugLog("正在执行 SPAKE2 密码学握手 (验证 6 位配对码)...")
                val spakeCtx = Spake2(
                    isClient = true,
                    myName = CLIENT_NAME,
                    theirName = SERVER_NAME
                )
                val ourMsg = spakeCtx.generateMessage(fullPassword)

                writePacket(outStream, TYPE_SPAKE2_MSG, ourMsg)
                val (theirType, theirMsg) = readPacket(inStream)
                if (theirType != TYPE_SPAKE2_MSG) {
                    throw IllegalStateException(String.format(I18n.current.pairUnexpectedMessage, theirType))
                }

                val keyMaterial = spakeCtx.processMessage(theirMsg)
                if (keyMaterial.isEmpty()) {
                    throw IllegalStateException(I18n.current.pairCodeOrSpakeFailed)
                }

                // 2. HKDF 派生 AES-128 密钥
                val aesKey = hkdfSha256(keyMaterial, HKDF_INFO, 16)

                // 3. 构造并加密 PeerInfo (注册公钥到系统的 adb_keys)
                val pubKeyStr = crypto.getAdbPublicKeyString()
                val pubKeyBytes = (pubKeyStr + "\u0000").toByteArray(Charsets.UTF_8)
                val peerInfoBuf = ByteArray(PEER_INFO_SIZE)
                peerInfoBuf[0] = 0 // ADB_RSA_PUB_KEY = 0
                System.arraycopy(pubKeyBytes, 0, peerInfoBuf, 1, minOf(pubKeyBytes.size, PEER_INFO_SIZE - 1))

                var encSeq = 0L
                val nonce = ByteArray(12)
                ByteBuffer.wrap(nonce).order(ByteOrder.LITTLE_ENDIAN).putLong(encSeq++)

                val cipherEnc = Cipher.getInstance("AES/GCM/NoPadding")
                cipherEnc.init(Cipher.ENCRYPT_MODE, SecretKeySpec(aesKey, "AES"), GCMParameterSpec(128, nonce))
                val encryptedPeerInfo = cipherEnc.doFinal(peerInfoBuf)

                AdbManager.debugLog("发送已加密设备身份 (aoooa-adb@aoooa101)...")
                writePacket(outStream, TYPE_PEER_INFO, encryptedPeerInfo)

                // 读取被控端返回的加密 PeerInfo
                val (respType, respEnc) = readPacket(inStream)
                verifyPeerInfo(respType, respEnc, I18n.current) {
                    val cipherDec = Cipher.getInstance("AES/GCM/NoPadding")
                    cipherDec.init(Cipher.DECRYPT_MODE, SecretKeySpec(aesKey, "AES"), GCMParameterSpec(128, ByteArray(12)))
                    cipherDec.doFinal(it)
                }

                AdbManager.log(I18n.current.logPairingSuccess)
                PairingService.updateNotificationSuccess(context, I18n.current.logPairingSuccess)

                try { sslSocket.close() } catch (_: Exception) {}
                try { rawSocket.close() } catch (_: Exception) {}

                Thread.sleep(600)
                var connectPort = ConnectPortRegistry.get(host)
                if (connectPort == null) {
                    AdbManager.debugLog("配对目标 $host 的连接端口尚未发现，启动临时 mDNS 发现...")
                    val manager = context.applicationContext.getSystemService(Context.NSD_SERVICE) as? android.net.nsd.NsdManager
                    val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                    val lock = wifi?.createMulticastLock("aoooa_pair_connect_lookup")
                    val discovery = manager?.let {
                        NsdDiscoverySession(it, "_adb-tls-connect._tcp", "AfterPairing") resolved@{ info ->
                            val resolvedHost = info.host?.hostAddress ?: return@resolved
                            if (resolvedHost == host && info.port > 0) {
                                ConnectPortRegistry.put(resolvedHost, info.port)
                            }
                        }
                    }
                    try {
                        try {
                            lock?.acquire()
                        } catch (e: Exception) {
                            AdbManager.debugLog("[mDNS][AfterPairing] 组播锁获取失败: ${e.javaClass.simpleName}: ${e.message}")
                        }
                        if (discovery == null) {
                            AdbManager.debugLog("[mDNS][AfterPairing] NSD 服务不可用")
                        }
                        discovery?.start()
                        for (i in 1..6) {
                            Thread.sleep(500)
                            connectPort = ConnectPortRegistry.get(host)
                            if (connectPort != null) break
                        }
                    } finally {
                        discovery?.close()
                        try {
                            if (lock?.isHeld == true) lock.release()
                        } catch (e: Exception) {
                            AdbManager.debugLog("[mDNS][AfterPairing] 组播锁释放失败: ${e.javaClass.simpleName}: ${e.message}")
                        }
                    }
                }

                PairingService.stop(context)

                if (connectPort != null) {
                    AdbManager.debugLog("自动直连无线调试端口: $host:$connectPort ...")
                    AdbManager.connectTcp(context, host, connectPort)
                } else {
                    AdbManager.debugLog("[AfterPairing] 自动连接失败: host=$host, reason=connect_port_not_discovered")
                    AdbManager.log("${I18n.current.logPairingSuccess}；${I18n.current.logTcpFailed}")
                }
                onComplete(true)
            } catch (e: Exception) {
                val message = if (e is java.net.SocketTimeoutException || e.cause is java.net.SocketTimeoutException) {
                    com.aoooa.adb.ui.i18n.I18n.current.logWirelessPairingTimeout
                } else {
                    "${I18n.current.logPairingFailed}: ${e.message}"
                }
                AdbManager.log(message)
                PairingService.updateNotificationError(context, message)
                try { sslSocket?.close() } catch (_: Exception) {}
                try { rawSocket?.close() } catch (_: Exception) {}
                onComplete(false)
            }
        }.start()
    }

    /** 校验对端加密回复及解密后的固定长度设备身份。 */
    internal fun verifyPeerInfo(
        type: Byte,
        encrypted: ByteArray,
        strings: com.aoooa.adb.ui.i18n.Strings,
        decrypt: (ByteArray) -> ByteArray
    ) {
        check(type == TYPE_PEER_INFO && encrypted.isNotEmpty()) { strings.logPairingFailed }
        val peer = decrypt(encrypted)
        check(peer.size == PEER_INFO_SIZE) { String.format(strings.pairInvalidLength, peer.size) }
        check(peer[0] == 1.toByte()) { strings.logPairingFailed }
    }

    private fun writePacket(out: DataOutputStream, type: Byte, payload: ByteArray) {
        out.writeByte(HEADER_VERSION.toInt())
        out.writeByte(type.toInt())
        out.writeInt(payload.size)
        out.write(payload)
        out.flush()
    }

    private fun readPacket(inStream: DataInputStream): Pair<Byte, ByteArray> {
        val version = inStream.readByte()
        if (version != HEADER_VERSION) {
            throw IllegalStateException(String.format(I18n.current.pairUnsupportedVersion, version))
        }
        val type = inStream.readByte()
        val len = inStream.readInt()
        if (len <= 0 || len > PEER_INFO_SIZE * 2) {
            throw IllegalStateException(String.format(I18n.current.pairInvalidLength, len))
        }
        val payload = ByteArray(len)
        inStream.readFully(payload)
        return type to payload
    }

    private fun exportKeyingMaterial(sslSocket: SSLSocket, label: String, length: Int): ByteArray? {
        return try {
            val result = Conscrypt.exportKeyingMaterial(sslSocket, label, null, length)
            if (result != null && result.isNotEmpty()) result else null
        } catch (e: Throwable) {
            AdbManager.debugLog("Conscrypt.exportKeyingMaterial 异常: ${e.javaClass.simpleName}: ${e.message}")
            null
        }
    }

    private fun hkdfSha256(ikm: ByteArray, info: ByteArray, length: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        val salt = ByteArray(32)
        mac.init(SecretKeySpec(salt, "HmacSHA256"))
        val prk = mac.doFinal(ikm)

        mac.init(SecretKeySpec(prk, "HmacSHA256"))
        mac.update(info)
        mac.update(1.toByte())
        val okm = mac.doFinal()
        return okm.copyOf(length)
    }
}
