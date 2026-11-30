package com.carnelia.vpn.core.desync

/**
 * A way of delivering the first TLS record so DPI cannot match it, using only what an unprivileged
 * app can do: TCP segmentation, TLS record splitting, an urgent-data byte the server discards, and a
 * first segment that is dropped in transit (TTL 1) and retransmitted out of order.
 */
data class DesyncStrategy(
    /** Split the TLS record in two valid records at this point. */
    val recordSplit: Pos? = null,
    /** TCP segment boundaries. */
    val splits: List<Pos> = emptyList(),
    /** Send one urgent byte right after the first segment (servers drop it, DPI reads it as data). */
    val oobAfterFirst: Boolean = false,
    /** Send the first segment with TTL 1 so it is lost and arrives later, out of order. */
    val disorderFirst: Boolean = false,
    val delayMs: Int = 0
) {
    /** A position in the hello: an absolute byte offset, or relative to the first SNI byte. */
    data class Pos(val fromSni: Boolean, val offset: Int) {
        fun encode() = (if (fromSni) "sni" else "abs") + (if (offset >= 0) "+" else "") + offset
        fun resolve(hello: ByteArray, sni: IntRange?): Int {
            val base = if (fromSni) (sni?.first ?: 40) else 0
            return (base + offset).coerceIn(1, hello.size - 1)
        }
    }

    /** Needs capabilities beyond plain TCP writes (TTL or OOB), so it only works on a real device. */
    val needsSocketControl: Boolean get() = oobAfterFirst || disorderFirst

    fun encode(): String = listOfNotNull(
        recordSplit?.let { "rec=${it.encode()}" },
        splits.takeIf { it.isNotEmpty() }?.let { "split=" + it.joinToString(",") { p -> p.encode() } },
        "oob=1".takeIf { oobAfterFirst },
        "dis=1".takeIf { disorderFirst },
        "delay=$delayMs".takeIf { delayMs > 0 }
    ).joinToString(";").ifEmpty { "none" }

    val label: String get() = encode()

    companion object {
        private val POS_RE = Regex("""^(sni|abs)([+-]\d{1,4})$""")

        private fun parsePos(text: String): Pos? {
            val m = POS_RE.matchEntire(text) ?: return null
            val off = m.groupValues[2].toIntOrNull() ?: return null
            return Pos(m.groupValues[1] == "sni", off)
        }

        /** Strict inverse of [encode]; unknown keys or malformed values make the whole string invalid. */
        fun decode(text: String): DesyncStrategy? {
            if (text == "none") return DesyncStrategy()
            var rec: Pos? = null
            var splits = emptyList<Pos>()
            var oob = false
            var dis = false
            var delay = 0
            for (part in text.split(";")) {
                val kv = part.split("=", limit = 2)
                if (kv.size != 2) return null
                when (kv[0]) {
                    "rec" -> rec = parsePos(kv[1]) ?: return null
                    "split" -> splits = kv[1].split(",").map { parsePos(it) ?: return null }
                    "oob" -> oob = kv[1] == "1"
                    "dis" -> dis = kv[1] == "1"
                    "delay" -> delay = kv[1].toIntOrNull()?.takeIf { it in 0..200 } ?: return null
                    else -> return null
                }
            }
            return DesyncStrategy(rec, splits, oob, dis, delay)
        }

        private fun sni(o: Int) = Pos(true, o)

        /** Ordered from the cheapest and most compatible to the most intrusive; first success wins. */
        val LADDER: List<DesyncStrategy> = listOf(
            DesyncStrategy(splits = listOf(sni(1))),
            DesyncStrategy(recordSplit = sni(1)),
            DesyncStrategy(recordSplit = sni(1), splits = listOf(sni(1)), delayMs = 5),
            DesyncStrategy(splits = listOf(sni(1)), oobAfterFirst = true),
            DesyncStrategy(recordSplit = sni(1), splits = listOf(sni(1)), oobAfterFirst = true),
            DesyncStrategy(splits = listOf(sni(1)), disorderFirst = true)
        )
    }
}
