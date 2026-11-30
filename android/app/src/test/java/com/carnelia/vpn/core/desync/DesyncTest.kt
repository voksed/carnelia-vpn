package com.carnelia.vpn.core.desync

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket

class DesyncTest {

    /** A syntactically valid ClientHello record with one server_name extension. */
    private fun hello(host: String): ByteArray {
        val name = host.toByteArray()
        val sniExt = byteArrayOf(0, 0) + u16(name.size + 5) + u16(name.size + 3) + byteArrayOf(0) + u16(name.size) + name
        val extensions = sniExt
        val body = byteArrayOf(3, 3) + ByteArray(32) { it.toByte() } +
            byteArrayOf(0) + u16(2) + byteArrayOf(0x13, 0x01) + byteArrayOf(1, 0) + u16(extensions.size) + extensions
        val handshake = byteArrayOf(1, 0) + u16(body.size) + body
        return byteArrayOf(0x16, 3, 1) + u16(handshake.size) + handshake
    }

    private fun u16(v: Int) = byteArrayOf((v shr 8).toByte(), v.toByte())

    /** Concatenated payload of all handshake records in [stream], as a server would reassemble it. */
    private fun reassemble(stream: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        var p = 0
        while (p + 5 <= stream.size) {
            val len = ((stream[p + 3].toInt() and 0xFF) shl 8) or (stream[p + 4].toInt() and 0xFF)
            assertEquals(0x16, stream[p].toInt() and 0xFF)
            out.write(stream, p + 5, len)
            p += 5 + len
        }
        assertEquals(stream.size, p)
        return out.toByteArray()
    }

    @Test
    fun findsSniHostname() {
        val data = hello("www.tiktok.com")
        val range = TlsHello.sniRange(data)
        assertNotNull(range)
        assertEquals("www.tiktok.com", String(data, range!!.first, range.last - range.first + 1))
    }

    @Test
    fun noSniOnGarbage() {
        assertNull(TlsHello.sniRange(byteArrayOf(1, 2, 3)))
        assertTrue(!TlsHello.isClientHello("GET / HTTP/1.1".toByteArray()))
    }

    @Test
    fun recordSplitKeepsPayloadIntact() {
        val data = hello("www.tiktok.com")
        val at = TlsHello.sniRange(data)!!.first + 1
        val split = TlsHello.splitRecord(data, at)
        assertEquals(data.size + 5, split.size)
        assertArrayEquals(data.copyOfRange(5, data.size), reassemble(split))
    }

    @Test
    fun strategyRoundTripsAndRejectsGarbage() {
        for (s in DesyncStrategy.LADDER) assertEquals(s, DesyncStrategy.decode(s.encode()))
        assertNull(DesyncStrategy.decode("rec=foo"))
        assertNull(DesyncStrategy.decode("delay=9999"))
        assertNull(DesyncStrategy.decode("unknown=1"))
    }

    /** Sends [hello] through [strategy] to a loopback server and returns what the server received. */
    private fun deliver(hello: ByteArray, strategy: DesyncStrategy): ByteArray {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            val received = ByteArrayOutputStream()
            val reader = Thread {
                server.accept().use { s ->
                    val buf = ByteArray(4096)
                    while (true) {
                        val n = s.getInputStream().read(buf)
                        if (n < 0) break
                        received.write(buf, 0, n)
                    }
                }
            }.apply { start() }
            Socket("127.0.0.1", server.localPort).use { DesyncSender.send(it, hello, strategy, control = null) }
            reader.join(3000)
            return received.toByteArray()
        }
    }

    @Test
    fun everyPlainStrategyDeliversTheSamePayload() {
        val data = hello("www.tiktok.com")
        for (s in DesyncStrategy.LADDER.filter { !it.needsSocketControl }) {
            assertArrayEquals(s.encode(), data.copyOfRange(5, data.size), reassemble(deliver(data, s)))
        }
    }

    @Test
    fun controlStrategiesFallBackToPlainWithoutControl() {
        val data = hello("www.tiktok.com")
        val s = DesyncStrategy.LADDER.first { it.needsSocketControl }
        assertArrayEquals(data.copyOfRange(5, data.size), reassemble(deliver(data, s)))
    }
}

class ClientHelloBuilderTest {

    @Test
    fun helloLooksLikeABrowserAndParses() {
        val data = ClientHelloBuilder.build("www.tiktok.com")
        assertEquals(517, data.size)
        assertTrue(TlsHello.isClientHello(data))
        val sni = TlsHello.sniRange(data)
        assertNotNull(sni)
        assertEquals("www.tiktok.com", String(data, sni!!.first, sni.last - sni.first + 1))
        val recordLen = ((data[3].toInt() and 0xFF) shl 8) or (data[4].toInt() and 0xFF)
        assertEquals(data.size - 5, recordLen)
        val handshakeLen = ((data[6].toInt() and 0xFF) shl 16) or ((data[7].toInt() and 0xFF) shl 8) or (data[8].toInt() and 0xFF)
        assertEquals(data.size - 9, handshakeLen)
    }

    @Test
    fun longHostStillFitsWithoutNegativePadding() {
        val host = "a".repeat(60) + ".example.org"
        val data = ClientHelloBuilder.build(host)
        assertTrue(TlsHello.sniRange(data) != null)
    }
}
