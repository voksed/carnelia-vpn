package com.carnelia.vpn.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.carnelia.vpn.BuildConfig
import com.carnelia.vpn.data.ServerRepository
import com.carnelia.vpn.utils.AppLogger
import com.carnelia.vpn.utils.PrefsManager

/**
 * Problem report: environment summary plus the tail of the app log, with everything that could
 * identify a person, server or subscription masked before the text is ever shown or shared.
 */
object ProblemReport {

    private const val LOG_LINES = 150
    private const val PROBE_LINES = 80

    private val URI_RE = Regex("""\b(?:vless|vmess|trojan|ss|hysteria2?|hy2|wireguard|awg|happ|socks5?|https?)://\S+""", RegexOption.IGNORE_CASE)
    private val UUID_RE = Regex("""\b[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\b""")
    private val EMAIL_RE = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val IPV4_RE = Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b""")
    private val IPV6_RE = Regex("""\b(?:[0-9a-fA-F]{1,4}:){3,7}[0-9a-fA-F]{1,4}\b""")
    private val SECRET_KV_RE = Regex("""(?i)\b(password|passwd|pwd|token|secret|psk|pbk|sid|private[_-]?key|public[_-]?key|auth|obfs[_-]?password)(["']?\s*[=:]\s*["']?)[^\s,;"'&]+""")
    private val LONG_TOKEN_RE = Regex("""\b[A-Za-z0-9+/_=-]{32,}\b""")
    private val DOMAIN_RE = Regex("""\b(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\.)+[A-Za-z]{2,}\b""")

    private val SAFE_DOMAIN_PREFIXES = listOf("com.", "org.", "android.", "androidx.", "java.", "javax.", "kotlin.", "kotlinx.", "dalvik.", "libcore.", "sun.")
    private val SAFE_DOMAIN_SUFFIXES = listOf(".so", ".kt", ".java", ".json", ".xml", ".apk", ".log", ".txt", ".png", ".jar", ".dex")

    /** Masks keys, UUIDs, passwords, IP addresses, domains, URLs and e-mail addresses. Pure function. */
    fun mask(text: String): String {
        var s = text
        s = URI_RE.replace(s) { m -> m.value.substringBefore("://") + "://<masked>" }
        s = EMAIL_RE.replace(s, "<email>")
        s = UUID_RE.replace(s, "<uuid>")
        s = SECRET_KV_RE.replace(s) { m -> m.groupValues[1] + m.groupValues[2] + "<masked>" }
        s = IPV6_RE.replace(s, "<ip6>")
        s = IPV4_RE.replace(s) { m -> if (isKeptIp(m.value)) m.value else "<ip>" }
        s = LONG_TOKEN_RE.replace(s, "<key>")
        s = DOMAIN_RE.replace(s) { m -> if (isSafeName(m.value)) m.value else "<domain>" }
        return s
    }

    /** Loopback, link-local and private addresses say nothing about the user and help debugging. */
    private fun isKeptIp(ip: String): Boolean {
        val p = ip.split(".").mapNotNull { it.toIntOrNull() }
        if (p.size != 4 || p.any { it !in 0..255 }) return false
        return p[0] == 127 || p[0] == 10 || p[0] == 0 ||
            (p[0] == 172 && p[1] in 16..31) || (p[0] == 192 && p[1] == 168) || (p[0] == 169 && p[1] == 254)
    }

    private fun isSafeName(name: String): Boolean {
        val n = name.lowercase()
        return SAFE_DOMAIN_PREFIXES.any { n.startsWith(it) } || SAFE_DOMAIN_SUFFIXES.any { n.endsWith(it) }
    }

    /** Builds the masked report for the current device and connection. */
    fun build(context: Context, diagnosis: String = ""): String {
        val lastServer = try { ServerRepository(context).getSelectedServer() } catch (_: Exception) { null }
        val env = buildString {
            appendLine("App: ChimeraWire ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("ABI: ${Build.SUPPORTED_ABIS.joinToString()}")
            appendLine("Network: ${networkType(context)}")
            appendLine("State: ${VpnGlobalState.connectionState.value}")
            VpnGlobalState.lastError.value?.let { appendLine("Last error: $it") }
            appendLine("Protocol: ${lastServer?.protocol ?: "none"}")
            appendLine("Black Wall: ${if (BlackWallEngine.isEnabled(context)) BlackWallEngine.getLevel(context).name else "off"}")
            appendLine("Fragmentation: manual=${PrefsManager.isFragmentationEnabled(context)}, probed=${PrefsManager.getProbedFragmentLength(context).ifEmpty { "-" }}")
            appendLine("Split tunneling: ${if (PrefsManager.isSplitTunnelingEnabled(context)) PrefsManager.getSplitTunnelMode(context) + " (" + PrefsManager.getSelectedApps(context).size + " apps)" else "off"}")
            appendLine("Firewall apps: ${PrefsManager.getFirewallBlockedApps(context).size}")
        }
        ProbeLog.attach(context.filesDir)
        val probeTail = ProbeLog.tail(PROBE_LINES)
        val probe = if (probeTail.isBlank()) "" else "\nBlock test log (last $PROBE_LINES lines):\n" + probeTail + "\n"
        val log = AppLogger.getLogsAsString().lines().takeLast(LOG_LINES).joinToString("\n")
        val diag = if (diagnosis.isBlank()) "" else "\nDiagnosis:\n" + diagnosis + "\n"
        return mask(env + diag + probe + "\nLog (last $LOG_LINES lines):\n" + log)
    }

    private fun networkType(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return "unknown"
        val caps = try { cm.getNetworkCapabilities(cm.activeNetwork) } catch (_: Exception) { null } ?: return "none"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "vpn"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
            else -> "other"
        }
    }
}
