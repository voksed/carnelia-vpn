package com.carnelia.vpn.core

import android.content.Context
import com.carnelia.vpn.data.ServerRepository
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * ConnectionDoctor — answers "why does it not connect?" by walking the connection path in order
 * (network, DNS, server port, TLS handshake, core binary, data through the tunnel) and stopping at
 * the first stage that fails. Stages that do not apply to the selected server are skipped.
 */
object ConnectionDoctor {

    enum class Stage { NETWORK, DNS, SERVER, TLS, CORE, DATA }
    /** WARN is a problem the connection can work around (such as a bad system resolver while DoH works); later stages still run. */
    enum class Status { OK, WARN, FAIL, SKIPPED }

    /** [cutoff] marks a transfer that died near 16 KB, so the UI can explain that specific pattern. */
    data class Step(val stage: Stage, val status: Status, val detail: String, val cutoff: Boolean = false)

    private const val TIMEOUT_MS = 4000

    /** Bytes the tunnel test asks for; well above the ~16 KB cut-off seen with throttled hosting. */
    private const val DATA_BYTES = 200_000
    private const val CUTOFF_MIN = 8_000
    private const val CUTOFF_MAX = 40_000

    private val UDP_PROTOCOLS = setOf(VpnProtocol.WIREGUARD, VpnProtocol.AMNEZIA_WG, VpnProtocol.HYSTERIA2, VpnProtocol.TUIC, VpnProtocol.WARP)

    fun run(context: Context, onStep: (Step) -> Unit): List<Step> {
        val steps = ArrayList<Step>()
        fun emit(step: Step): Boolean {
            steps += step
            onStep(step)
            return step.status != Status.FAIL
        }

        val server = try { ServerRepository(context).getSelectedServer() } catch (_: Exception) { null }
        val serverless = server == null || server.protocol == VpnProtocol.FREEDOM
        val state = VpnGlobalState.connectionState.value
        val connected = state == ConnectionState.CONNECTED

        if (!emit(network())) return steps
        if (!emit(dns())) return steps
        if (!emit(serverPort(server, serverless))) return steps
        if (!emit(tls(server, serverless))) return steps
        if (!emit(core(context, state))) return steps
        emit(tunnelData(connected))
        return steps
    }

    private fun network(): Step =
        if (tcp("1.1.1.1", 443)) Step(Stage.NETWORK, Status.OK, "1.1.1.1:443")
        else Step(Stage.NETWORK, Status.FAIL, "1.1.1.1:443 unreachable")

    private fun dns(): Step {
        val host = "dns.google"
        val system = BypassProbe.systemAddresses(host)
        val usable = system.filterNot(BypassProbe::isBogon)
        if (usable.isNotEmpty()) return Step(Stage.DNS, Status.OK, "system resolver answers")
        val doh = BypassProbe.dohAddresses(host)
        return when {
            doh.isEmpty() -> Step(Stage.DNS, Status.FAIL, "no answer from system or DoH")
            system.isEmpty() -> Step(Stage.DNS, Status.WARN, "system resolver gives no answer, DoH works")
            else -> Step(Stage.DNS, Status.WARN, "system resolver returns ${system.first()}, DoH gives a different answer")
        }
    }

    private fun serverPort(server: VpnServerConfig?, serverless: Boolean): Step {
        if (serverless || server == null) return Step(Stage.SERVER, Status.SKIPPED, "serverless mode")
        if (server.protocol in UDP_PROTOCOLS) return Step(Stage.SERVER, Status.SKIPPED, "UDP protocol, no TCP check possible")
        return if (tcp(server.host, server.port)) Step(Stage.SERVER, Status.OK, "${server.host}:${server.port}")
        else Step(Stage.SERVER, Status.FAIL, "${server.host}:${server.port} timed out")
    }

    /**
     * Completes a TLS handshake with the server, sending no application data. Certificates are not
     * verified on purpose: the question is only whether the server answers a ClientHello, and
     * REALITY servers legitimately present another site's certificate.
     */
    private fun tls(server: VpnServerConfig?, serverless: Boolean): Step {
        if (serverless || server == null) return Step(Stage.TLS, Status.SKIPPED, "serverless mode")
        val security = server.config["security"]?.lowercase()
        if (server.protocol in UDP_PROTOCOLS || security !in setOf("tls", "reality")) {
            return Step(Stage.TLS, Status.SKIPPED, "no TLS on this server")
        }
        val sni = server.config["sni"]?.takeIf { it.isNotBlank() } ?: server.host
        return try {
            val trustAll = arrayOf<TrustManager>(object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
                override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            })
            val ctx = SSLContext.getInstance("TLS").apply { init(null, trustAll, SecureRandom()) }
            val raw = Socket()
            raw.connect(InetSocketAddress(server.host, server.port), TIMEOUT_MS)
            raw.soTimeout = TIMEOUT_MS
            (ctx.socketFactory.createSocket(raw, sni, server.port, true) as SSLSocket).use {
                val params = it.sslParameters
                params.serverNames = listOf(SNIHostName(sni))
                it.sslParameters = params
                it.startHandshake()
            }
            Step(Stage.TLS, Status.OK, "handshake with SNI $sni")
        } catch (e: Exception) {
            Step(Stage.TLS, Status.FAIL, e.javaClass.simpleName)
        }
    }

    private fun core(context: Context, state: ConnectionState): Step {
        val dir = File(context.applicationInfo.nativeLibraryDir)
        val missing = listOf("libxray_core.so", "libsingbox.so", "libhev-socks5-tunnel.so").filterNot { File(dir, it).exists() }
        if (missing.isNotEmpty()) return Step(Stage.CORE, Status.FAIL, "missing: ${missing.joinToString()}")
        val error = VpnGlobalState.lastError.value
        return if (error != null && state != ConnectionState.CONNECTED) Step(Stage.CORE, Status.FAIL, error)
        else Step(Stage.CORE, Status.OK, "cores present, state $state")
    }

    /**
     * With the tunnel up, downloads [DATA_BYTES] and checks that the transfer does not die near
     * 16 KB — the "connects, then nothing loads" pattern reported for filtered foreign hosting.
     */
    private fun tunnelData(connected: Boolean): Step {
        if (!connected) return Step(Stage.DATA, Status.SKIPPED, "not connected")
        var received = 0
        return try {
            val conn = URL("https://speed.cloudflare.com/__down?bytes=$DATA_BYTES").openConnection() as HttpsURLConnection
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.inputStream.use { input ->
                val buf = ByteArray(8192)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    received += n
                }
            }
            when {
                received >= DATA_BYTES -> Step(Stage.DATA, Status.OK, "$received bytes received")
                received in CUTOFF_MIN..CUTOFF_MAX -> Step(Stage.DATA, Status.FAIL, "stream ended after $received bytes (about 16 KB)", cutoff = true)
                else -> Step(Stage.DATA, Status.FAIL, "stream ended after $received bytes")
            }
        } catch (e: Exception) {
            if (received in CUTOFF_MIN..CUTOFF_MAX) Step(Stage.DATA, Status.FAIL, "stalled after $received bytes (about 16 KB)", cutoff = true)
            else Step(Stage.DATA, Status.FAIL, "${e.javaClass.simpleName} after $received bytes")
        }
    }

    private fun tcp(host: String, port: Int): Boolean = try {
        Socket().use { it.connect(InetSocketAddress(host, port), TIMEOUT_MS) }
        true
    } catch (_: Exception) {
        false
    }
}
