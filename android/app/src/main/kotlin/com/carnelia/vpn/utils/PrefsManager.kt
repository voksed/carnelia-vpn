package com.carnelia.vpn.utils

import android.content.Context
import android.content.SharedPreferences

object PrefsManager {
    private const val PREFS_NAME = "carnelia_prefs"
    private const val KEY_BATTERY_DIALOG_SHOWN = "battery_dialog_shown"
        fun isBatteryDialogShown(context: Context): Boolean = getPrefs(context).getBoolean(KEY_BATTERY_DIALOG_SHOWN, false)
        fun setBatteryDialogShown(context: Context, shown: Boolean = true) = getPrefs(context).edit().putBoolean(KEY_BATTERY_DIALOG_SHOWN, shown).apply()
    private const val KEY_SPLIT_TUNNELING = "split_tunneling_enabled"
    private const val KEY_SPLIT_TUNNEL_MODE = "split_tunneling_mode" // "allow" or "disallow"
    private const val KEY_SELECTED_APPS = "selected_apps_packages"
    private const val KEY_TOR_BRIDGES = "tor_bridges_custom"
    private const val KEY_GEO_ASSETS_INSTALLED = "geo_assets_ready"
    private const val KEY_BYPASS_RU = "bypass_ru_enabled"
    private const val KEY_AUTO_CONNECT = "auto_connect_enabled" // General switch
    private const val KEY_AUTO_CONNECT_WIFI = "auto_connect_wifi"
    private const val KEY_AUTO_CONNECT_MOBILE = "auto_connect_mobile"
    private const val KEY_TOR_ENABLED = "tor_enabled"
    private const val KEY_USE_INTERNAL_TOR = "use_internal_tor"
    private const val KEY_FRAGMENTATION_ENABLED = "frag_enabled"
    private const val KEY_FRAGMENTATION_MODE = "frag_mode" // "light", "balanced", "aggressive"
    private const val KEY_FRAGMENT_PACKETS = "frag_packets"
    private const val KEY_FRAGMENT_LENGTH = "frag_length"
    private const val KEY_FRAGMENT_INTERVAL = "frag_interval"
    private const val KEY_KILL_SWITCH = "kill_switch_enabled"
    private const val KEY_DNS_SERVER = "dns_server_ip"
    private const val KEY_THEME_COLOR = "theme_accent_color"
    private const val KEY_THEME_INDEX = "theme_index"
    private const val KEY_SECRET_THEME_UNLOCKED = "secret_theme_unlocked"
    private const val KEY_NET_SHIELD = "net_shield_enabled"
    private const val KEY_SECURE_KEYS = "secure_key_check"
    private const val KEY_TOR_SOCKS_PORT = "tor_socks_port"
    private const val KEY_TOR_HTTP_PORT = "tor_http_port"
    private const val KEY_TOR_USE_BRIDGES = "tor_use_bridges"
    private const val KEY_TOR_BRIDGE_TYPE = "tor_bridge_type"
    private const val KEY_I2P_ENABLED = "i2p_enabled"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /** Lets the theme follow preference changes made from another screen while this one stays open. */
    fun registerChangeListener(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        getPrefs(context).registerOnSharedPreferenceChangeListener(listener)

    fun unregisterChangeListener(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        getPrefs(context).unregisterOnSharedPreferenceChangeListener(listener)

    // Drop UDP/443 while desync or fragmentation is active so QUIC cannot bypass it.
    fun isQuicBlockEnabled(context: Context): Boolean = getPrefs(context).getBoolean("block_quic", true)
    fun setQuicBlockEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean("block_quic", enabled).apply()

    /** Forgets everything the block test or the user tuned: learned fragments, desync strategy, DoH flag, QUIC drop. */
    fun resetBypassTuning(context: Context) {
        val prefs = getPrefs(context)
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith("bypass_probe_length") || it.startsWith("bypass_probe_interval") }
            .forEach { editor.remove(it) }
        editor.remove("desync_strategy").remove("bypass_probe_doh").remove("block_quic").apply()
    }

    // Desync strategy learned by the block test when plain fragmentation is not enough; "" = unused.
    fun getDesyncStrategy(context: Context): String = getPrefs(context).getString("desync_strategy", "") ?: ""
    fun setDesyncStrategy(context: Context, encoded: String) = getPrefs(context).edit().putString("desync_strategy", encoded).apply()

    // Hybrid mode: listed domains go direct with desync, the rest through the VPN server.
    fun isHybridEnabled(context: Context): Boolean = getPrefs(context).getBoolean("hybrid_enabled", false)
    fun setHybridEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean("hybrid_enabled", enabled).apply()
    fun getHybridDomains(context: Context): String = getPrefs(context).getString("hybrid_domains", "") ?: ""
    fun setHybridDomains(context: Context, domains: String) = getPrefs(context).edit().putString("hybrid_domains", domains).apply()

    // Hosts the last block test found blocked by SNI, used to fill the hybrid list.
    fun getProbeBlockedHosts(context: Context): Set<String> = getPrefs(context).getStringSet("bypass_probe_blocked", emptySet()) ?: emptySet()
    fun setProbeBlockedHosts(context: Context, hosts: Set<String>) = getPrefs(context).edit().putStringSet("bypass_probe_blocked", hosts).apply()

    // New Features
    fun isNetShieldEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_NET_SHIELD, true) // Default On
    fun setNetShieldEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_NET_SHIELD, enabled).apply()

    // Material You — derive the color scheme from the system wallpaper (Android 12+). Off by
    // default so the ember/teal brand palette is the default experience.
    fun isDynamicColorEnabled(context: Context): Boolean = getPrefs(context).getBoolean("dynamic_color", false)
    fun setDynamicColorEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean("dynamic_color", enabled).apply()

    fun isSecureKeyCheckEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_SECURE_KEYS, true) // Default On
    fun setSecureKeyCheckEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_SECURE_KEYS, enabled).apply()

    fun isSplitTunnelingEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SPLIT_TUNNELING, false)
    }

    fun setSplitTunnelingEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_SPLIT_TUNNELING, enabled).apply()
    }

    fun getSplitTunnelMode(context: Context): String {
        return getPrefs(context).getString(KEY_SPLIT_TUNNEL_MODE, "allow") ?: "allow"
    }

    fun setSplitTunnelMode(context: Context, mode: String) {
        getPrefs(context).edit().putString(KEY_SPLIT_TUNNEL_MODE, mode).apply()
    }
    
    fun isBypassRuEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_BYPASS_RU, false)
    }

    fun setBypassRuEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_BYPASS_RU, enabled).apply()
    }
    
    // Zapret / Advanced Tunnel Settings
    private const val KEY_MUX_ENABLED = "mux_enabled"
    private const val KEY_MUX_TCP = "mux_concurrency_tcp" // New
    private const val KEY_MUX_UDP = "mux_concurrency_udp" // New
    private const val KEY_MUX_QUIC = "mux_quic_mode" // New
    private const val KEY_PREFERRED_IP = "preferred_ip_type" // auto, ipv4, ipv6
    private const val KEY_ALLOW_LAN = "allow_lan_connection"
    private const val KEY_APP_AUTO_START = "app_auto_start"

    fun isMuxEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_MUX_ENABLED, false)
    fun setMuxEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_MUX_ENABLED, enabled).apply()

    fun getMuxTcpConcurrency(context: Context): Int = getPrefs(context).getInt(KEY_MUX_TCP, 8)
    fun setMuxTcpConcurrency(context: Context, value: Int) = getPrefs(context).edit().putInt(KEY_MUX_TCP, value).apply()

    fun getMuxUdpConcurrency(context: Context): Int = getPrefs(context).getInt(KEY_MUX_UDP, 8)
    fun setMuxUdpConcurrency(context: Context, value: Int) = getPrefs(context).edit().putInt(KEY_MUX_UDP, value).apply()

    fun getMuxQuicMode(context: Context): String = getPrefs(context).getString(KEY_MUX_QUIC, "reject") ?: "reject"
    fun setMuxQuicMode(context: Context, value: String) = getPrefs(context).edit().putString(KEY_MUX_QUIC, value).apply()

    fun getPreferredIpType(context: Context): String = getPrefs(context).getString(KEY_PREFERRED_IP, "auto") ?: "auto"
    fun setPreferredIpType(context: Context, type: String) = getPrefs(context).edit().putString(KEY_PREFERRED_IP, type).apply()

    fun isAllowLanEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_ALLOW_LAN, false)
    fun setAllowLanEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_ALLOW_LAN, enabled).apply()
    
    fun isAppAutoStartEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_APP_AUTO_START, false)
    fun setAppAutoStartEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_APP_AUTO_START, enabled).apply()

    fun isAutoConnectEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_AUTO_CONNECT, false)
    }

    fun setAutoConnectEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_CONNECT, enabled).apply()
    }

    fun isAutoConnectWifiEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_AUTO_CONNECT_WIFI, false)
    }

    fun setAutoConnectWifiEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_CONNECT_WIFI, enabled).apply()
    }

    fun isAutoConnectMobileEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_AUTO_CONNECT_MOBILE, false)
    }

    fun setAutoConnectMobileEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_CONNECT_MOBILE, enabled).apply()
    }

    fun isFragmentationEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_FRAGMENTATION_ENABLED, false)
    }

    fun setFragmentationEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_FRAGMENTATION_ENABLED, enabled).apply()
    }
    
    fun getFragmentationMode(context: Context): String {
        return getPrefs(context).getString(KEY_FRAGMENTATION_MODE, "balanced") ?: "balanced"
    }
    
    fun setFragmentationMode(context: Context, mode: String) {
        val editor = getPrefs(context).edit()
        editor.putString(KEY_FRAGMENTATION_MODE, mode)
        
        when (mode) {
            "light" -> {
                editor.putString(KEY_FRAGMENT_PACKETS, "1-1")
                editor.putString(KEY_FRAGMENT_LENGTH, "500-1000")
                editor.putString(KEY_FRAGMENT_INTERVAL, "1-2")
            }
            "balanced" -> {
                editor.putString(KEY_FRAGMENT_PACKETS, "1-2")
                editor.putString(KEY_FRAGMENT_LENGTH, "100-200")
                editor.putString(KEY_FRAGMENT_INTERVAL, "10-20")
            }
            "aggressive" -> {
                editor.putString(KEY_FRAGMENT_PACKETS, "2-5")
                editor.putString(KEY_FRAGMENT_LENGTH, "40-80")
                editor.putString(KEY_FRAGMENT_INTERVAL, "30-50")
            }
            // "custom" -> Do nothing, preserve existing custom values
        }
        editor.apply()
    }
    
    fun getFragmentPackets(context: Context): String {
        return getPrefs(context).getString(KEY_FRAGMENT_PACKETS, "1-2") ?: "1-2"
    }

    fun setFragmentPackets(context: Context, value: String) {
        getPrefs(context).edit().putString(KEY_FRAGMENT_PACKETS, value).apply()
    }

    fun getFragmentLength(context: Context): String {
        return getPrefs(context).getString(KEY_FRAGMENT_LENGTH, "100-200") ?: "100-200"
    }

    fun setFragmentLength(context: Context, value: String) {
        getPrefs(context).edit().putString(KEY_FRAGMENT_LENGTH, value).apply()
    }

    fun getFragmentInterval(context: Context): String {
        return getPrefs(context).getString(KEY_FRAGMENT_INTERVAL, "10-20") ?: "10-20"
    }

    fun setFragmentInterval(context: Context, value: String) {
        getPrefs(context).edit().putString(KEY_FRAGMENT_INTERVAL, value).apply()
    }

    fun isKillSwitchEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_KILL_SWITCH, false)
    }

    fun setKillSwitchEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_KILL_SWITCH, enabled).apply()
    }

    private const val KEY_FALLBACK_ENABLED = "fallback_enabled"
    fun isFallbackEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_FALLBACK_ENABLED, true)
    fun setFallbackEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_FALLBACK_ENABLED, enabled).apply()

    private const val KEY_DOUBLE_TUNNEL_ENABLED = "double_tunnel_enabled"
    private const val KEY_DOUBLE_TUNNEL_SERVER_ID = "double_tunnel_server_id"
    fun isDoubleTunnelEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_DOUBLE_TUNNEL_ENABLED, false)
    fun setDoubleTunnelEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_DOUBLE_TUNNEL_ENABLED, enabled).apply()
    fun getDoubleTunnelServerId(context: Context): String = getPrefs(context).getString(KEY_DOUBLE_TUNNEL_SERVER_ID, "") ?: ""
    fun setDoubleTunnelServerId(context: Context, id: String) = getPrefs(context).edit().putString(KEY_DOUBLE_TUNNEL_SERVER_ID, id).apply()

    private const val KEY_NOISE_MODE_ENABLED = "noise_mode_enabled"
    private const val KEY_NOISE_MODE_INTENSITY = "noise_mode_intensity"
    fun isNoiseModeEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_NOISE_MODE_ENABLED, false)
    fun setNoiseModeEnabled(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_NOISE_MODE_ENABLED, enabled).apply()
    fun getNoiseModeIntensity(context: Context): String = getPrefs(context).getString(KEY_NOISE_MODE_INTENSITY, "low") ?: "low"
    fun setNoiseModeIntensity(context: Context, intensity: String) = getPrefs(context).edit().putString(KEY_NOISE_MODE_INTENSITY, intensity).apply()
    
    fun getDnsServer(context: Context): String {
        return getPrefs(context).getString(KEY_DNS_SERVER, "1.1.1.1") ?: "1.1.1.1"
    }

    fun setDnsServer(context: Context, dns: String) {
        getPrefs(context).edit().putString(KEY_DNS_SERVER, dns).apply()
    }
    
    fun getThemeColor(context: Context): Long {
        // Default Red: 0xFFE53935
        return getPrefs(context).getLong(KEY_THEME_COLOR, 0xFFE53935)
    }

    fun setThemeColor(context: Context, color: Long) {
        getPrefs(context).edit().putLong(KEY_THEME_COLOR, color).apply()
    }

    fun getThemeIndex(context: Context): Int {
        // Default/fallback = DARK (index 2). Old builds had 13 themes at indices 0-12;
        // any stale value outside the current 4-theme range (0-3) falls back to DARK too.
        val stored = getPrefs(context).getInt(KEY_THEME_INDEX, 2)
        return if (stored in 0..3) stored else 2
    }

    fun setThemeIndex(context: Context, index: Int) {
        getPrefs(context).edit().putInt(KEY_THEME_INDEX, index).apply()
    }

    fun isSecretThemeUnlocked(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SECRET_THEME_UNLOCKED, false)
    }

    fun unlockSecretTheme(context: Context) {
        getPrefs(context).edit().putBoolean(KEY_SECRET_THEME_UNLOCKED, true).apply()
    }
    
    // Miner Game
    private const val KEY_MINER_SCORE = "miner_score"
    fun getMinerScore(context: Context): Long = getPrefs(context).getLong(KEY_MINER_SCORE, 0L)
    fun setMinerScore(context: Context, score: Long) = getPrefs(context).edit().putLong(KEY_MINER_SCORE, score).apply()

    fun getSelectedApps(context: Context): Set<String> {
        return getPrefs(context).getStringSet(KEY_SELECTED_APPS, emptySet()) ?: emptySet()
    }

    fun setSelectedApps(context: Context, packages: Set<String>) {
        getPrefs(context).edit().putStringSet(KEY_SELECTED_APPS, packages).apply()
    }
    

    
    fun areGeoAssetsInstalled(context: Context): Boolean {
        // Simple check if preference is set, or better, check file existence (do outside)
        // This pref just marks if we attempted install
        return getPrefs(context).getBoolean(KEY_GEO_ASSETS_INSTALLED, false)
    }

    fun setGeoAssetsInstalled(context: Context, installed: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_GEO_ASSETS_INSTALLED, installed).apply()
    }

    // ==================== GPS Spoof ====================
    private const val KEY_GEO_LAT = "geo_spoof_lat"
    private const val KEY_GEO_LON = "geo_spoof_lon"
    private const val KEY_GEO_MOVE = "geo_spoof_move"
    private const val KEY_GEO_SPEED = "geo_spoof_speed"
    private const val KEY_GEO_BEARING = "geo_spoof_bearing"

    fun getGeoLat(context: Context): Double = java.lang.Double.longBitsToDouble(getPrefs(context).getLong(KEY_GEO_LAT, java.lang.Double.doubleToLongBits(48.8566)))
    fun getGeoLon(context: Context): Double = java.lang.Double.longBitsToDouble(getPrefs(context).getLong(KEY_GEO_LON, java.lang.Double.doubleToLongBits(2.3522)))
    fun isGeoMovementEnabled(context: Context): Boolean = getPrefs(context).getBoolean(KEY_GEO_MOVE, false)
    fun getGeoSpeed(context: Context): Float = getPrefs(context).getFloat(KEY_GEO_SPEED, 1.4f)
    fun getGeoBearing(context: Context): Float = getPrefs(context).getFloat(KEY_GEO_BEARING, 0f)

    fun setGeoCoords(context: Context, lat: Double, lon: Double) {
        getPrefs(context).edit()
            .putLong(KEY_GEO_LAT, java.lang.Double.doubleToLongBits(lat))
            .putLong(KEY_GEO_LON, java.lang.Double.doubleToLongBits(lon))
            .apply()
    }

    fun setGeoMovement(context: Context, enabled: Boolean, speedMs: Float, bearing: Float) {
        getPrefs(context).edit()
            .putBoolean(KEY_GEO_MOVE, enabled)
            .putFloat(KEY_GEO_SPEED, speedMs)
            .putFloat(KEY_GEO_BEARING, bearing)
            .apply()
    }

    fun resetSettings(context: Context) {
        val editor = getPrefs(context).edit()
        editor.clear()
        getPrefs(context).edit().putInt(KEY_THEME_INDEX, 2).apply() // Reset to DARK
        editor.apply()
    }

    // Firewall — apps fully blocked from internet (VPN + direct)
    private const val KEY_FIREWALL_BLOCKED = "firewall_blocked_apps"

    fun getFirewallBlockedApps(context: Context): Set<String> =
        getPrefs(context).getStringSet(KEY_FIREWALL_BLOCKED, emptySet()) ?: emptySet()

    fun setFirewallBlockedApps(context: Context, packages: Set<String>) =
        getPrefs(context).edit().putStringSet(KEY_FIREWALL_BLOCKED, packages).apply()

    fun addFirewallBlockedApp(context: Context, pkg: String) {
        val current = getFirewallBlockedApps(context).toMutableSet()
        current.add(pkg)
        setFirewallBlockedApps(context, current)
    }

    fun removeFirewallBlockedApp(context: Context, pkg: String) {
        val current = getFirewallBlockedApps(context).toMutableSet()
        current.remove(pkg)
        setFirewallBlockedApps(context, current)
    }

    // Blocked domains (xray routing rule — blackhole outbound)
    private const val KEY_BLOCKED_DOMAINS = "blocked_domains_list"

    fun getBlockedDomains(context: Context): Set<String> =
        getPrefs(context).getStringSet(KEY_BLOCKED_DOMAINS, emptySet()) ?: emptySet()

    fun setBlockedDomains(context: Context, domains: Set<String>) =
        getPrefs(context).edit().putStringSet(KEY_BLOCKED_DOMAINS, domains).apply()

    // Black Wall
    fun getBlackWallEnabled(context: Context): Boolean =
        getPrefs(context).getBoolean("black_wall_enabled", false)

    fun setBlackWallEnabled(context: Context, enabled: Boolean) =
        getPrefs(context).edit().putBoolean("black_wall_enabled", enabled).apply()

    fun getBlackWallLevel(context: Context): String =
        getPrefs(context).getString("black_wall_level", "GHOST") ?: "GHOST"

    fun setBlackWallLevel(context: Context, level: String) =
        getPrefs(context).edit().putString("black_wall_level", level).apply()

    // Sites BypassProbe checks, one per line; empty = built-in defaults.
    fun getProbeHosts(context: Context): String =
        getPrefs(context).getString("bypass_probe_hosts", "") ?: ""

    fun setProbeHosts(context: Context, hosts: String) =
        getPrefs(context).edit().putString("bypass_probe_hosts", hosts).apply()

    // Fragmentation learned by BypassProbe, kept per transport because Wi-Fi and mobile
    // operators filter differently. Empty string = not measured yet.
    private fun probeNetworkKey(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        val caps = try { cm?.getNetworkCapabilities(cm.activeNetwork) } catch (_: Exception) { null }
        return when {
            caps == null -> "other"
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> "cell"
            else -> "other"
        }
    }

    private fun probed(context: Context, field: String): String {
        val prefs = getPrefs(context)
        return prefs.getString("bypass_probe_${field}_${probeNetworkKey(context)}", null)
            ?: prefs.getString("bypass_probe_$field", "") ?: ""
    }

    fun getProbedFragmentLength(context: Context): String = probed(context, "length")

    fun getProbedFragmentInterval(context: Context): String = probed(context, "interval")

    fun setProbedFragment(context: Context, length: String, interval: String) {
        val key = probeNetworkKey(context)
        getPrefs(context).edit()
            .putString("bypass_probe_length_$key", length)
            .putString("bypass_probe_interval_$key", interval)
            .apply()
    }

    // Set when the probe saw forged DNS answers, so Xray resolves over DoH.
    fun isProbeDohNeeded(context: Context): Boolean =
        getPrefs(context).getBoolean("bypass_probe_doh", false)

    fun setProbeDohNeeded(context: Context, needed: Boolean) =
        getPrefs(context).edit().putBoolean("bypass_probe_doh", needed).apply()

    // TLS ClientHello (uTLS) fingerprint — какой браузер имитировать по умолчанию,
    // если сервер сам не задал fp= в ссылке. Обходит DPI по белым спискам TLS-отпечатков.
    fun getTlsFingerprint(context: Context): String =
        getPrefs(context).getString("tls_fingerprint_profile", "chrome") ?: "chrome"

    fun setTlsFingerprint(context: Context, fingerprint: String) =
        getPrefs(context).edit().putString("tls_fingerprint_profile", fingerprint).apply()

    // Мульти-хоп: трафик идёт через "входной" сервер, который туннелирует до основного
    // (выходного) — ни один узел не видит одновременно настоящий IP клиента и конечный сайт.
    fun isMultiHopEnabled(context: Context): Boolean =
        getPrefs(context).getBoolean("multihop_enabled", false)

    fun setMultiHopEnabled(context: Context, enabled: Boolean) =
        getPrefs(context).edit().putBoolean("multihop_enabled", enabled).apply()

    fun getMultiHopEntryServerId(context: Context): String? =
        getPrefs(context).getString("multihop_entry_server_id", null)

    fun setMultiHopEntryServerId(context: Context, serverId: String?) =
        getPrefs(context).edit().putString("multihop_entry_server_id", serverId).apply()

    // ── Dual Network (WiFi + Cellular bonding) ────────────────────────────
    fun isDualNetworkEnabled(context: Context): Boolean =
        getPrefs(context).getBoolean("dual_network_enabled", false)
    fun setDualNetworkEnabled(context: Context, enabled: Boolean) =
        getPrefs(context).edit().putBoolean("dual_network_enabled", enabled).apply()

    // ── Smart Port Selector ───────────────────────────────────────────────
    fun isSmartPortEnabled(context: Context): Boolean =
        getPrefs(context).getBoolean("smart_port_enabled", false)
    fun setSmartPortEnabled(context: Context, enabled: Boolean) =
        getPrefs(context).edit().putBoolean("smart_port_enabled", enabled).apply()

    // ── VPN Schedule ──────────────────────────────────────────────────────
    fun isScheduleEnabled(context: Context): Boolean =
        getPrefs(context).getBoolean("schedule_enabled", false)
    fun setScheduleEnabled(context: Context, enabled: Boolean) =
        getPrefs(context).edit().putBoolean("schedule_enabled", enabled).apply()

    fun getScheduleConnectHour(context: Context): Int =
        getPrefs(context).getInt("schedule_connect_hour", 9)
    fun setScheduleConnectHour(context: Context, h: Int) =
        getPrefs(context).edit().putInt("schedule_connect_hour", h).apply()

    fun getScheduleConnectMin(context: Context): Int =
        getPrefs(context).getInt("schedule_connect_min", 0)
    fun setScheduleConnectMin(context: Context, m: Int) =
        getPrefs(context).edit().putInt("schedule_connect_min", m).apply()

    fun getScheduleDisconnectHour(context: Context): Int =
        getPrefs(context).getInt("schedule_disconnect_hour", 23)
    fun setScheduleDisconnectHour(context: Context, h: Int) =
        getPrefs(context).edit().putInt("schedule_disconnect_hour", h).apply()

    fun getScheduleDisconnectMin(context: Context): Int =
        getPrefs(context).getInt("schedule_disconnect_min", 0)
    fun setScheduleDisconnectMin(context: Context, m: Int) =
        getPrefs(context).edit().putInt("schedule_disconnect_min", m).apply()
}
