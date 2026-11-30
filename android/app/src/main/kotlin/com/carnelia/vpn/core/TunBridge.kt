package com.carnelia.vpn.core

import android.content.Context
import com.carnelia.vpn.utils.AppLogger
import hev.htproxy.TProxyService
import java.io.File

/**
 * Bridge between the VPN's TUN device and a local SOCKS5 endpoint, backed by hev-socks5-tunnel
 * (built from the upstream source, see THIRD_PARTY.md). The caller owns the TUN descriptor: the
 * library only reads and writes it and never closes a descriptor it was handed.
 */
object TunBridge {

    /** MTU of the TUN interface; the userspace stack must not exceed it. */
    const val TUN_MTU = 1280

    private val service by lazy { TProxyService() }

    /** Starts the bridge on [tunFd], forwarding to the SOCKS5 server at 127.0.0.1:[socksPort]. */
    fun start(context: Context, tunFd: Int, socksPort: Int, mtu: Int = TUN_MTU): Boolean {
        val config = File(context.cacheDir, "hev-tunnel.yml")
        config.writeText(
            """
            tunnel:
              mtu: $mtu
              ipv4: 198.18.0.1
            socks5:
              port: $socksPort
              address: 127.0.0.1
              udp: 'udp'
            misc:
              log-level: warn
            """.trimIndent() + "\n"
        )
        return try {
            // The library ignores a start while a session runs, so an interface rebuild stops it first.
            if (service.TProxyIsRunning()) service.TProxyStopService()
            val started = service.TProxyStartService(config.absolutePath, tunFd)
            AppLogger.log("TunBridge: started=$started, SOCKS5 127.0.0.1:$socksPort, MTU $mtu")
            started
        } catch (e: UnsatisfiedLinkError) {
            AppLogger.error("TunBridge: native library unavailable", e)
            false
        }
    }

    /** Stops the bridge; safe to call when it is not running. */
    fun stop() {
        try {
            service.TProxyStopService()
        } catch (e: Throwable) {
            AppLogger.error("TunBridge: stop failed", e)
        }
    }

    val isRunning: Boolean
        get() = try { service.TProxyIsRunning() } catch (_: Throwable) { false }
}
