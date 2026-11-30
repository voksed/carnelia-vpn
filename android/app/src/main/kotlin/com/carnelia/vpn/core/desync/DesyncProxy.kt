package com.carnelia.vpn.core.desync

import com.carnelia.vpn.core.BypassProbe
import com.carnelia.vpn.utils.AppLogger
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors

/**
 * Local SOCKS5 proxy that opens the real connection and delivers the first TLS record with a
 * [DesyncStrategy]. Xray dials through it for sites on the hybrid list (or for everything in
 * serverless mode). Only CONNECT is supported; the app is excluded from its own VPN, so the
 * upstream sockets leave through the normal network.
 */
object DesyncProxy {

    const val PORT = 10812
    private const val CONNECT_TIMEOUT_MS = 6000

    private val pool = Executors.newCachedThreadPool { r -> Thread(r, "desync").apply { isDaemon = true } }
    private val control: SocketControl? by lazy { AndroidSocketControl.createOrNull() }

    /** Runs [block] on the pool; nothing thrown by one flow may reach the thread's uncaught handler and kill the app. */
    private fun spawn(block: () -> Unit) = pool.execute {
        try {
            block()
        } catch (_: Throwable) {
        }
    }

    @Volatile private var server: ServerSocket? = null
    @Volatile private var strategy: DesyncStrategy = DesyncStrategy()
    @Volatile private var useDoh = false

    val isRunning: Boolean get() = server?.isClosed == false

    fun start(strategy: DesyncStrategy, useDoh: Boolean) {
        this.strategy = strategy
        this.useDoh = useDoh
        if (isRunning) return
        try {
            val s = ServerSocket(PORT, 64, InetAddress.getByName("127.0.0.1"))
            s.reuseAddress = true
            server = s
            spawn { acceptLoop(s) }
            AppLogger.log("Desync: proxy on 127.0.0.1:$PORT, strategy ${strategy.encode()}")
        } catch (e: IOException) {
            AppLogger.error("Desync: cannot listen on $PORT", e)
        }
    }

    fun stop() {
        runCatching { server?.close() }
        server = null
    }

    private fun acceptLoop(s: ServerSocket) {
        while (!s.isClosed) {
            val client = try { s.accept() } catch (_: IOException) { return }
            spawn { handle(client) }
        }
    }

    private fun handle(client: Socket) {
        var upstream: Socket? = null
        try {
            client.tcpNoDelay = true
            val cin = client.getInputStream()
            val cout = client.getOutputStream()

            // Greeting: accept "no authentication" regardless of what is offered.
            if (cin.read() != 5) return
            cin.skipN(cin.read())
            cout.write(byteArrayOf(5, 0)); cout.flush()

            // Request
            val head = cin.readN(4) ?: return
            if (head[1].toInt() != 1) { cout.write(reply(7)); return }
            val host = when (head[3].toInt()) {
                1 -> InetAddress.getByAddress(cin.readN(4) ?: return).hostAddress!!
                4 -> InetAddress.getByAddress(cin.readN(16) ?: return).hostAddress!!
                3 -> String(cin.readN(cin.read()) ?: return)
                else -> { cout.write(reply(8)); return }
            }
            val portBytes = cin.readN(2) ?: return
            val port = ((portBytes[0].toInt() and 0xFF) shl 8) or (portBytes[1].toInt() and 0xFF)

            upstream = connect(host, port)
            if (upstream == null) { cout.write(reply(4)); return }
            cout.write(reply(0)); cout.flush()

            val uout = upstream.getOutputStream()
            if (port == 443) {
                val first = readFirstRecord(cin)
                if (first != null && TlsHello.isClientHello(first)) {
                    DesyncSender.send(upstream, first, strategy, control)
                } else if (first != null) {
                    uout.write(first); uout.flush()
                }
            }
            val up = upstream
            spawn { copy(up.getInputStream(), cout, client, up) }
            copy(cin, uout, client, up)
        } catch (_: Exception) {
            // A failed connection only affects its own flow.
        } finally {
            runCatching { client.close() }
            runCatching { upstream?.close() }
        }
    }

    /**
     * Connects to [host]: system resolver first, DNS over HTTPS when it gives no usable address (a typical
     * censorship symptom) or none of its addresses connect. With [useDoh] set, DoH is tried first.
     */
    private fun connect(host: String, port: Int): Socket? {
        val system = runCatching { InetAddress.getAllByName(host).toList() }.getOrDefault(emptyList())
            .filter { it is java.net.Inet6Address || !BypassProbe.isBogon(it.hostAddress ?: "") }
        val doh = lazy {
            BypassProbe.dohAddresses(host).mapNotNull { runCatching { InetAddress.getByName(it) }.getOrNull() }
        }
        val order = if (useDoh) listOf(doh, lazyOf(system)) else listOf(lazyOf(system), doh)
        for (source in order) {
            for (addr in source.value.take(3)) {
                val s = Socket()
                try {
                    s.tcpNoDelay = true
                    s.connect(InetSocketAddress(addr, port), CONNECT_TIMEOUT_MS)
                    return s
                } catch (_: IOException) {
                    runCatching { s.close() }
                }
            }
        }
        return null
    }

    /** Reads one TLS record when the stream starts with one, otherwise whatever arrived first. */
    private fun readFirstRecord(input: InputStream): ByteArray? {
        val header = ByteArray(5)
        val n = input.read(header, 0, 1)
        if (n <= 0) return null
        if ((header[0].toInt() and 0xFF) != 0x16) return header.copyOf(1)
        val rest = input.readN(4) ?: return null
        System.arraycopy(rest, 0, header, 1, 4)
        val len = ((header[3].toInt() and 0xFF) shl 8) or (header[4].toInt() and 0xFF)
        val body = input.readN(len) ?: return null
        return header + body
    }

    private fun copy(input: InputStream, out: OutputStream, a: Socket, b: Socket) {
        val buf = ByteArray(16 * 1024)
        try {
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                out.flush()
            }
        } catch (_: IOException) {
        } finally {
            runCatching { a.close() }
            runCatching { b.close() }
        }
    }

    private fun reply(code: Int) = byteArrayOf(5, code.toByte(), 0, 1, 0, 0, 0, 0, 0, 0)

    private fun InputStream.readN(n: Int): ByteArray? {
        if (n < 0) return null
        val buf = ByteArray(n)
        var off = 0
        while (off < n) {
            val r = read(buf, off, n - off)
            if (r < 0) return null
            off += r
        }
        return buf
    }

    private fun InputStream.skipN(n: Int) { if (n > 0) readN(n) }
}
