package com.carnelia.vpn.core

/**
 * Bypass strategy exchange. A strategy is just three numbers (fragment length, pause between
 * fragments, DNS over HTTPS on/off) encoded in a link, so it can travel through a QR code or a
 * message without servers, subscriptions, keys or any account data. Parsing is strict: anything
 * that is not exactly this shape, or has out-of-range numbers, is rejected.
 */
object StrategyShare {

    data class Strategy(val length: String, val interval: String, val doh: Boolean)

    const val SCHEME = "chimerawire"
    const val HOST = "strategy"

    private val LINK_RE = Regex("""^chimerawire://strategy\?v=1&len=(\d{1,4}(?:-\d{1,4})?)&int=(\d{1,3}(?:-\d{1,3})?)&doh=([01])$""")

    private const val MAX_LENGTH = 1500
    private const val MAX_INTERVAL_MS = 500

    fun toLink(strategy: Strategy): String =
        "$SCHEME://$HOST?v=1&len=${strategy.length}&int=${strategy.interval}&doh=${if (strategy.doh) 1 else 0}"

    /** Returns the strategy for a valid link, or null. Surrounding whitespace is ignored. */
    fun parse(text: String): Strategy? {
        val m = LINK_RE.matchEntire(text.trim()) ?: return null
        val length = m.groupValues[1]
        val interval = m.groupValues[2]
        if (!validRange(length, 1, MAX_LENGTH) || !validRange(interval, 0, MAX_INTERVAL_MS)) return null
        return Strategy(length, interval, m.groupValues[3] == "1")
    }

    private fun validRange(text: String, min: Int, max: Int): Boolean {
        val parts = text.split("-").map { it.toIntOrNull() ?: return false }
        if (parts.any { it !in min..max }) return false
        return parts.size == 1 || parts[0] <= parts[1]
    }
}
