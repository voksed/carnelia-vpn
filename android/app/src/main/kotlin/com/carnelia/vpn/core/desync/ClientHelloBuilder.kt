package com.carnelia.vpn.core.desync

import java.io.ByteArrayOutputStream
import java.security.SecureRandom

/**
 * Builds a TLS 1.3 ClientHello shaped like a current browser's (cipher list, extension set, ALPN,
 * padding to 517 bytes) so strategy checks hit DPI with traffic of the size and layout real apps send,
 * instead of whatever a runtime's TLS library happens to emit. The key share is random bytes: a server
 * answers with a ServerHello for any 32-byte x25519 value, which is all the check needs.
 */
object ClientHelloBuilder {

    private const val TARGET_RECORD_SIZE = 517

    private val CIPHERS = intArrayOf(
        0x1a1a, 0x1301, 0x1302, 0x1303, 0xc02b, 0xc02f, 0xc02c, 0xc030, 0xcca9, 0xcca8,
        0xc013, 0xc014, 0x009c, 0x009d, 0x002f, 0x0035
    )

    fun build(host: String, random: SecureRandom = SecureRandom()): ByteArray {
        val name = host.toByteArray(Charsets.US_ASCII)
        val exts = ByteArrayOutputStream()

        fun ext(type: Int, body: ByteArray) {
            exts.write(u16(type)); exts.write(u16(body.size)); exts.write(body)
        }

        ext(0x0a0a, ByteArray(0))                                                   // GREASE
        ext(0x0000, u16(name.size + 3) + byteArrayOf(0) + u16(name.size) + name)    // server_name
        ext(0x0017, ByteArray(0))                                                   // extended_master_secret
        ext(0xff01, byteArrayOf(0))                                                 // renegotiation_info
        ext(0x000a, u16(8) + u16(0x001d) + u16(0x0017) + u16(0x0018) + u16(0x0019)) // supported_groups
        ext(0x000b, byteArrayOf(1, 0))                                              // ec_point_formats
        ext(0x0023, ByteArray(0))                                                   // session_ticket
        ext(0x0010, u16(14) + byteArrayOf(2) + "h2".toByteArray() + byteArrayOf(8) + "http/1.1".toByteArray()) // ALPN
        ext(0x0005, byteArrayOf(1, 0, 0, 0, 0))                                     // status_request
        ext(0x000d, u16(16) + u16(0x0403) + u16(0x0804) + u16(0x0401) + u16(0x0503) + u16(0x0805) + u16(0x0501) + u16(0x0806) + u16(0x0601))
        ext(0x0012, ByteArray(0))                                                   // signed_certificate_timestamp
        ext(0x0033, u16(36) + u16(0x001d) + u16(32) + ByteArray(32).also { random.nextBytes(it) }) // key_share
        ext(0x002d, byteArrayOf(1, 1))                                              // psk_key_exchange_modes
        ext(0x002b, byteArrayOf(4, 3, 4, 3, 3))                                     // supported_versions
        ext(0x001b, byteArrayOf(2, 0, 2))                                           // compress_certificate (brotli)

        val sessionId = ByteArray(32).also { random.nextBytes(it) }
        val clientRandom = ByteArray(32).also { random.nextBytes(it) }
        val ciphers = ByteArrayOutputStream().also { out -> CIPHERS.forEach { out.write(u16(it)) } }.toByteArray()

        // Everything in the handshake body except the extensions length and the padding extension.
        fun body(extBytes: ByteArray): ByteArray = byteArrayOf(3, 3) + clientRandom +
            byteArrayOf(32) + sessionId + u16(ciphers.size) + ciphers + byteArrayOf(1, 0) +
            u16(extBytes.size) + extBytes

        var extBytes = exts.toByteArray()
        val withoutPadding = 5 + 4 + body(extBytes).size
        val pad = TARGET_RECORD_SIZE - withoutPadding - 4
        if (pad > 0) {
            val padding = ByteArrayOutputStream()
            padding.write(extBytes); padding.write(u16(0x0015)); padding.write(u16(pad)); padding.write(ByteArray(pad))
            extBytes = padding.toByteArray()
        }

        val hs = body(extBytes)
        val handshake = byteArrayOf(1) + u24(hs.size) + hs
        return byteArrayOf(0x16, 3, 1) + u16(handshake.size) + handshake
    }

    private fun u16(v: Int) = byteArrayOf((v shr 8).toByte(), v.toByte())
    private fun u24(v: Int) = byteArrayOf((v shr 16).toByte(), (v shr 8).toByte(), v.toByte())
}
