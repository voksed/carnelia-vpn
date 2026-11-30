package com.carnelia.vpn.core

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import com.carnelia.vpn.core.desync.AndroidSocketControl
import com.carnelia.vpn.core.desync.ClientHelloBuilder
import com.carnelia.vpn.core.desync.DesyncSender
import com.carnelia.vpn.core.desync.DesyncStrategy
import java.net.InetAddress
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.random.Random

/**
 * BypassProbe — local, serverless block detection and DPI-bypass strategy search.
 *
 * Mirrors the OONI web_connectivity method (DNS → TCP → TLS → HTTP) and, for every
 * host that fails, walks a ladder of TLS ClientHello fragmentation strategies until
 * one gets through. Fragmentation is emulated by a one-shot loopback relay that
 * re-segments the first TLS record exactly as Xray's `sockopt.fragment` does, so a
 * winning strategy transfers one-to-one into the freedom outbound.
 *
 * Verdicts:
 *  - OK            handshake and HTTP response succeed without any help
 *  - DNS_TAMPERED  system resolver answers are unusable, DoH answers work
 *  - IP_BLOCKED    TCP connect is dropped; fragmentation cannot help
 *  - SNI_BLOCKED   TCP is fine, plain TLS dies, a fragmentation strategy works
 *  - UNREACHABLE   nothing in the ladder works; a remote server is required
 *
 * Pure JVM (no Android APIs) so it can also be driven from a desktop test harness.
 * Must not run while a VPN tunnel is up: the probe would measure the tunnel.
 */
object BypassProbe {

    enum class Verdict { OK, DNS_TAMPERED, IP_BLOCKED, SNI_BLOCKED, UNREACHABLE }

    /** A fragmentation setting in Xray notation; [length] == null means pass-through. */
    data class Strategy(val length: IntRange?, val intervalMs: IntRange) {
        val xrayLength: String get() = length?.let { "${it.first}-${it.last}" } ?: ""
        val xrayInterval: String get() = "${intervalMs.first}-${intervalMs.last}"
        val label: String get() = if (length == null) "plain" else "len $xrayLength / $xrayInterval ms"
    }

    data class SiteResult(
        val host: String,
        val verdict: Verdict,
        val strategy: Strategy?,
        val detail: String,
        /** First desync strategy (TTL, urgent byte, record split) that also got through, when tried. */
        val desync: DesyncStrategy? = null,
        /** The system resolver gave no usable answer while DoH did, whatever else blocks the site. */
        val dnsIssue: Boolean = false
    )

    data class Report(val sites: List<SiteResult>, val best: Strategy?, val bestDesync: DesyncStrategy? = null)

    val DEFAULT_HOSTS = listOf(
        "www.youtube.com", "discord.com", "www.instagram.com",
        "www.facebook.com", "x.com", "www.linkedin.com", "telegram.org", "www.tiktok.com"
    )

    private val HOST_RE = Regex("^[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)+$")

    /**
     * Turns free-form user input (domains or full URLs separated by whitespace, commas or
     * semicolons) into a de-duplicated list of valid hostnames; invalid tokens are dropped.
     */
    fun parseHosts(text: String): List<String> = text
        .split(Regex("[\\s,;]+"))
        .map { it.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore('/') }
        .filter { HOST_RE.matches(it) && it.substringAfterLast('.').any(Char::isLetter) }
        .distinct()

    val PLAIN = Strategy(null, 0..0)

    /** Ordered from the cheapest to the most intrusive; the first success wins. */
    val LADDER = listOf(
        Strategy(100..200, 10..20),
        Strategy(40..80, 10..20),
        Strategy(10..30, 10..20),
        Strategy(5..10, 10..20),
        Strategy(1..5, 1..5),
        Strategy(1..3, 1..5),
        Strategy(1..1, 1..5)
    )

    /** Receives one line per probe step; set by the screen to feed [ProbeLog]. */
    @Volatile var logger: (String) -> Unit = {}

    private fun log(message: String) = logger(message)

    private const val PARALLELISM = 4
    private const val CONNECT_TIMEOUT_MS = 4000
    private const val IO_TIMEOUT_MS = 5000

    /**
     * Probes [hosts] on a small thread pool (results keep input order) and returns per-host verdicts plus the strategy that
     * unblocked the most SNI-blocked hosts (null when nothing needed or found one).
     */
    fun run(
        hosts: List<String> = DEFAULT_HOSTS,
        onProgress: (SiteResult) -> Unit = {}
    ): Report {
        val pool = Executors.newFixedThreadPool(minOf(PARALLELISM, maxOf(hosts.size, 1)))
        val results = try {
            hosts.map { host -> pool.submit<SiteResult> { probeHost(host).also(onProgress) } }.map { it.get() }
        } finally {
            pool.shutdown()
        }
        val best = results
            .mapNotNull { it.strategy?.takeIf { s -> s.length != null } }
            .groupingBy { it }.eachCount()
            .maxByOrNull { it.value }?.key
        val bestDesync = results.mapNotNull { it.desync }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
        return Report(results, best, bestDesync)
    }

    /**
     * Runs exactly one configuration (Xray fragmentation or a desync strategy) against [hosts], with no
     * ladder: the answer to "does what I configured work on this network?".
     */
    fun checkCurrent(
        hosts: List<String>,
        fragment: Strategy?,
        desync: DesyncStrategy?,
        onProgress: (SiteResult) -> Unit = {}
    ): List<SiteResult> {
        val pool = Executors.newFixedThreadPool(minOf(PARALLELISM, maxOf(hosts.size, 1)))
        return try {
            hosts.map { host ->
                pool.submit<SiteResult> {
                    val ip = systemAddresses(host).filterNot(::isBogon).firstOrNull() ?: dohAddresses(host).firstOrNull()
                    val result = if (ip == null) {
                        SiteResult(host, Verdict.UNREACHABLE, null, "DNS: no answer from system or DoH")
                    } else {
                        val error = if (desync != null) desyncAttempt(host, ip, desync) else tlsAttempt(host, ip, fragment ?: PLAIN)
                        if (error == null) SiteResult(host, Verdict.OK, fragment, "TLS and HTTP fine ($ip)")
                        else SiteResult(host, Verdict.UNREACHABLE, fragment, "$error ($ip)")
                    }
                    result.also(onProgress)
                }
            }.map { it.get() }
        } finally {
            pool.shutdown()
        }
    }

    internal fun probeHost(host: String): SiteResult {
        val dnsIssue = systemAddresses(host).none { !isBogon(it) } && dohAddresses(host).isNotEmpty()
        val result = probeHostInner(host).copy(dnsIssue = dnsIssue)
        log("$host => ${result.verdict}: ${result.detail}")
        return result
    }

    private fun probeHostInner(host: String): SiteResult {
        val systemIps = systemAddresses(host)
        val dohIps = dohAddresses(host)
        val systemUsable = systemIps.filterNot(::isBogon)
        log("$host DNS system=$systemIps doh=$dohIps")

        val candidate = systemUsable.firstOrNull() ?: dohIps.firstOrNull()
            ?: return SiteResult(host, Verdict.UNREACHABLE, null, "DNS: no answer from system or DoH")

        if (systemUsable.isEmpty()) {
            val dnsDetail = if (systemIps.isEmpty()) "system DNS failed" else "system DNS returned ${systemIps.first()}"
            return when (tlsAttempt(host, candidate, PLAIN)) {
                null -> SiteResult(host, Verdict.DNS_TAMPERED, null, "$dnsDetail; DoH $candidate works")
                else -> escalate(host, addresses(systemUsable, dohIps, candidate), "$dnsDetail; ")
            }
        }

        if (!tcpReachable(candidate)) {
            val alt = dohIps.firstOrNull { it != candidate && tcpReachable(it) }
            if (alt == null) return SiteResult(host, Verdict.IP_BLOCKED, null, "TCP $candidate:443 timed out")
            return escalate(host, addresses(systemUsable, dohIps, alt), "")
        }
        if (tlsAttempt(host, candidate, PLAIN) == null) {
            return SiteResult(host, Verdict.OK, null, "TLS and HTTP fine ($candidate)")
        }
        return escalate(host, addresses(systemUsable, dohIps, candidate), "")
    }

    /** [first] plus one more distinct address when the host has several, so a strategy is not tuned to one IP. */
    private fun addresses(system: List<String>, doh: List<String>, first: String): List<String> =
        (listOf(first) + system + doh).distinct().take(2)

    /** One way of delivering the first record, with a name for the log. */
    private class Candidate(val label: String, val xray: Strategy?, val desync: DesyncStrategy?, val send: (Socket, ByteArray) -> Unit)

    private const val HELLO_TIMEOUT_MS = 3000
    private const val STAGE1_TRIES = 3
    private const val STAGE1_NEED = 2
    private const val VERIFY_LIMIT = 4

    /**
     * Picks a strategy for a blocked host in two stages. Stage 1 sends a browser-shaped ClientHello with
     * every candidate (Xray-style fragments and the desync ladder), repeated and on up to two addresses,
     * and keeps those that draw a TLS reply. Stage 2 loads a real page with the survivors, in order, so a
     * strategy that passes the hello but dies mid-transfer (the ~16 KB cut-off) is not chosen.
     */
    private fun escalate(host: String, ips: List<String>, prefix: String): SiteResult {
        val control = AndroidSocketControl.createOrNull()
        val candidates = LADDER.map { st ->
            Candidate(st.label, st, null) { sock, data -> writeFragmented(sock.getOutputStream(), data, st) }
        } + DesyncStrategy.LADDER.filter { !it.needsSocketControl || control != null }.map { st ->
            Candidate("desync " + st.label, null, st) { sock, data -> DesyncSender.send(sock, data, st, control) }
        }

        val pool = Executors.newFixedThreadPool(4)
        val passed: List<Candidate> = try {
            candidates.map { c ->
                pool.submit(Callable { c to ips.all { ip -> stableHello(host, ip, c) } })
            }.mapNotNull { f -> f.get().takeIf { it.second }?.first }
        } finally {
            pool.shutdown()
        }
        log("$host stage 1 (hello x$STAGE1_TRIES, need $STAGE1_NEED, ${ips.size} address(es)): ${if (passed.isEmpty()) "none passed" else passed.joinToString(" | ") { it.label }}")
        if (passed.isEmpty()) return SiteResult(host, Verdict.UNREACHABLE, null, "${prefix}no strategy drew a TLS reply")

        var verifiedXray: Candidate? = null
        var verifiedDesync: Candidate? = null
        var lastError = ""
        var xrayTries = 0
        var desyncTries = 0
        // Each kind gets its own budget of full-page checks, so a long run of fragment passes cannot starve the desync ones.
        for (c in passed) {
            val isXray = c.xray != null
            if (isXray && (verifiedXray != null || xrayTries >= VERIFY_LIMIT)) continue
            if (!isXray && (verifiedDesync != null || desyncTries >= VERIFY_LIMIT)) continue
            if (isXray) xrayTries++ else desyncTries++
            val err = attempt(host, ips.first(), c.label, c.send)
            if (err == null) {
                if (isXray) verifiedXray = c else verifiedDesync = c
            } else {
                lastError = err
            }
        }
        val verified = listOfNotNull(verifiedXray, verifiedDesync)
        if (verified.isEmpty()) {
            return SiteResult(host, Verdict.UNREACHABLE, null, "${prefix}hello passes (${passed.first().label}) but a full page does not: $lastError")
        }
        val note = "; verified: ${verified.joinToString(" | ") { it.label }}"
        return SiteResult(
            host, Verdict.SNI_BLOCKED, verifiedXray?.xray,
            "${prefix}${if (verifiedXray != null) "works with ${verifiedXray.label}" else "only desync works"}$note",
            verifiedDesync?.desync
        )
    }

    /** True when [c] draws a TLS reply to a browser-shaped hello in at least [STAGE1_NEED] of [STAGE1_TRIES] tries. */
    private fun stableHello(host: String, ip: String, c: Candidate): Boolean {
        var ok = 0
        var failed = 0
        var last = ""
        while (ok < STAGE1_NEED && failed <= STAGE1_TRIES - STAGE1_NEED) {
            val started = System.nanoTime()
            val err = helloAttempt(ip, ClientHelloBuilder.build(host), c.send)
            if (err == null) ok++ else { failed++; last = err }
            log("  $host @ $ip [${c.label}] hello -> ${err ?: "TLS reply"} (${(System.nanoTime() - started) / 1_000_000} ms)")
        }
        return ok >= STAGE1_NEED
    }

    /** Sends [hello] with [send] and waits for the first byte of a TLS record in reply; null on success. */
    private fun helloAttempt(ip: String, hello: ByteArray, send: (Socket, ByteArray) -> Unit): String? = try {
        Socket().use { s ->
            s.tcpNoDelay = true
            s.connect(InetSocketAddress(ip, 443), CONNECT_TIMEOUT_MS)
            s.soTimeout = HELLO_TIMEOUT_MS
            send(s, hello)
            when (val first = s.getInputStream().read()) {
                0x16, 0x15 -> null
                -1 -> "connection closed"
                else -> "unexpected byte 0x" + first.toString(16)
            }
        }
    } catch (e: Exception) {
        e.javaClass.simpleName + (e.message?.let { ": ${it.take(40)}" } ?: "")
    }

    /** Returns null on success, otherwise a short failure description. */
    internal fun tlsAttempt(host: String, ip: String, strategy: Strategy): String? =
        attempt(host, ip, strategy.label) { sock, data -> writeFragmented(sock.getOutputStream(), data, strategy) }

    /** Same handshake and HTTP check as [tlsAttempt], delivering the first record with a desync strategy. */
    internal fun desyncAttempt(host: String, ip: String, strategy: DesyncStrategy): String? {
        val control = AndroidSocketControl.createOrNull()
        return attempt(host, ip, "desync " + strategy.label) { sock, data -> DesyncSender.send(sock, data, strategy, control) }
    }

    private fun attempt(host: String, ip: String, label: String, send: (Socket, ByteArray) -> Unit): String? {
        val started = System.nanoTime()
        val result = attemptInner(host, ip, send)
        log("  $host @ $ip [$label] -> ${result ?: "OK"} (${(System.nanoTime() - started) / 1_000_000} ms)")
        return result
    }

    private fun attemptInner(host: String, ip: String, send: (Socket, ByteArray) -> Unit): String? {
        val relay = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val pump = Thread { runRelay(relay, ip, send) }.apply { isDaemon = true; start() }
        return try {
            val raw = Socket()
            raw.connect(InetSocketAddress("127.0.0.1", relay.localPort), CONNECT_TIMEOUT_MS)
            raw.soTimeout = IO_TIMEOUT_MS
            val ssl = SSLContext.getDefault().socketFactory.createSocket(raw, host, 443, true) as SSLSocket
            ssl.use {
                val params = it.sslParameters
                params.serverNames = listOf(SNIHostName(host))
                params.endpointIdentificationAlgorithm = "HTTPS"
                it.sslParameters = params
                it.startHandshake()
                it.getOutputStream().apply {
                    write("GET / HTTP/1.1\r\nHost: $host\r\nAccept-Encoding: identity\r\nConnection: close\r\nUser-Agent: Mozilla/5.0\r\n\r\n".toByteArray())
                    flush()
                }
                readPage(it.getInputStream())
            }
        } catch (e: Exception) {
            e.javaClass.simpleName + (e.message?.let { ": ${it.take(60)}" } ?: "")
        } finally {
            runCatching { relay.close() }
            pump.interrupt()
        }
    }

    /**
     * Reads the response until it ends or [PAGE_BYTES] have arrived. A response that stalls after some
     * data, in particular near 16 KB, is reported as a failure; null means the page came through.
     */
    private fun readPage(input: InputStream): String? {
        val buf = ByteArray(8192)
        var total = 0
        var statusChecked = false
        try {
            while (total < PAGE_BYTES) {
                val n = input.read(buf)
                if (n < 0) break
                if (!statusChecked) {
                    if (n < 5 || String(buf, 0, 5) != "HTTP/") return "no HTTP response"
                    statusChecked = true
                }
                total += n
            }
        } catch (e: java.net.SocketTimeoutException) {
            return if (total in 8_000..40_000) "stalled after $total bytes (about 16 KB)" else "stalled after $total bytes"
        }
        return if (total == 0) "no HTTP response" else null
    }

    private const val PAGE_BYTES = 48_000

    private fun runRelay(relay: ServerSocket, ip: String, send: (Socket, ByteArray) -> Unit) {
        try {
            relay.accept().use { client ->
                Socket().use { upstream ->
                    upstream.tcpNoDelay = true
                    upstream.connect(InetSocketAddress(ip, 443), CONNECT_TIMEOUT_MS)
                    val up = upstream.getOutputStream()
                    val cin = client.getInputStream()
                    val first = readFirstRecord(cin)
                    if (first != null) send(upstream, first)
                    val back = Thread { copy(upstream.getInputStream(), client.getOutputStream()) }
                        .apply { isDaemon = true; start() }
                    copy(cin, up)
                    back.join(IO_TIMEOUT_MS.toLong())
                }
            }
        } catch (_: Exception) {
            // The probing side reports the failure; the relay only has to die quietly.
        }
    }

    /** Reads one complete TLS record (5-byte header + body), or null if the stream ends first. */
    private fun readFirstRecord(input: InputStream): ByteArray? {
        val out = ByteArrayOutputStream()
        val header = ByteArray(5)
        if (!readFully(input, header)) return null
        out.write(header)
        val len = ((header[3].toInt() and 0xFF) shl 8) or (header[4].toInt() and 0xFF)
        val body = ByteArray(len)
        if (!readFully(input, body)) return null
        out.write(body)
        return out.toByteArray()
    }

    private fun readFully(input: InputStream, buf: ByteArray): Boolean {
        var off = 0
        while (off < buf.size) {
            val n = input.read(buf, off, buf.size - off)
            if (n < 0) return false
            off += n
        }
        return true
    }

    private fun writeFragmented(out: OutputStream, data: ByteArray, strategy: Strategy) {
        val chunks = splitChunks(data.size, strategy.length, Random)
        var pos = 0
        for ((i, size) in chunks.withIndex()) {
            out.write(data, pos, size)
            out.flush()
            pos += size
            if (i < chunks.lastIndex && strategy.intervalMs.last > 0) {
                Thread.sleep(Random.nextLong(strategy.intervalMs.first.toLong(), strategy.intervalMs.last.toLong() + 1))
            }
        }
    }

    /** Chunk sizes summing to [total], each drawn from [range]; a single chunk when [range] is null. */
    internal fun splitChunks(total: Int, range: IntRange?, random: Random): List<Int> {
        if (range == null) return listOf(total)
        val sizes = ArrayList<Int>()
        var left = total
        while (left > 0) {
            val size = minOf(left, random.nextInt(range.first, range.last + 1))
            sizes.add(size)
            left -= size
        }
        return sizes
    }

    private fun copy(input: InputStream, out: OutputStream) {
        val buf = ByteArray(8192)
        try {
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                out.flush()
            }
        } catch (_: Exception) {
        }
    }

    internal fun systemAddresses(host: String): List<String> = try {
        InetAddress.getAllByName(host).filterIsInstance<java.net.Inet4Address>().mapNotNull { it.hostAddress }
    } catch (_: Exception) {
        emptyList()
    }

    /** DNS-over-HTTPS A lookup against 1.1.1.1 by IP, so no system resolution is involved. */
    internal fun dohAddresses(host: String): List<String> = try {
        val conn = URL("https://1.1.1.1/dns-query?name=$host&type=A").openConnection() as HttpsURLConnection
        conn.connectTimeout = CONNECT_TIMEOUT_MS
        conn.readTimeout = IO_TIMEOUT_MS
        conn.setRequestProperty("accept", "application/dns-json")
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        val answers = JSONObject(body).optJSONArray("Answer")
        (0 until (answers?.length() ?: 0))
            .map { answers!!.getJSONObject(it) }
            .filter { it.optInt("type") == 1 }
            .map { it.getString("data") }
    } catch (_: Exception) {
        emptyList()
    }

    private fun tcpReachable(ip: String): Boolean = tcpReachableRaw(ip).also { log("  TCP $ip:443 ${if (it) "open" else "no answer"}") }

    private fun tcpReachableRaw(ip: String): Boolean = try {
        Socket().use { it.connect(InetSocketAddress(ip, 443), CONNECT_TIMEOUT_MS) }
        true
    } catch (_: Exception) {
        false
    }

    /** Loopback, unspecified, private and link-local answers are typical DNS sinkholes. */
    internal fun isBogon(ip: String): Boolean {
        val p = ip.split(".").mapNotNull { it.toIntOrNull() }
        if (p.size != 4) return true
        return p[0] == 0 || p[0] == 127 || p[0] == 10 ||
            (p[0] == 172 && p[1] in 16..31) || (p[0] == 192 && p[1] == 168) ||
            (p[0] == 169 && p[1] == 254)
    }
}
