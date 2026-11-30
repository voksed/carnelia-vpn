package com.carnelia.vpn.core.desync

/** Minimal TLS ClientHello helpers used by the desync engine. Pure functions, no Android APIs. */
object TlsHello {

    private const val RECORD_HEADER = 5
    private const val HANDSHAKE_TYPE = 0x16

    /** True when [data] starts like a TLS handshake record carrying a ClientHello. */
    fun isClientHello(data: ByteArray): Boolean =
        data.size > RECORD_HEADER + 4 && (data[0].toInt() and 0xFF) == HANDSHAKE_TYPE &&
            (data[1].toInt() and 0xFF) == 0x03 && (data[5].toInt() and 0xFF) == 0x01

    /**
     * Range of the SNI hostname bytes inside [data] (the whole record, header included), or null when
     * the hello has no server_name extension or is malformed.
     */
    fun sniRange(data: ByteArray): IntRange? {
        if (!isClientHello(data)) return null
        try {
            var p = RECORD_HEADER + 4          // record header + handshake header
            p += 2 + 32                         // client version + random
            p += 1 + u8(data, p)                // session id
            p += 2 + u16(data, p)               // cipher suites
            p += 1 + u8(data, p)                // compression methods
            val extEnd = p + 2 + u16(data, p)
            p += 2
            while (p + 4 <= extEnd && p + 4 <= data.size) {
                val type = u16(data, p)
                val len = u16(data, p + 2)
                if (type == 0) {
                    // server_name: list length (2), name type (1), name length (2), name
                    val nameLen = u16(data, p + 4 + 3)
                    val start = p + 4 + 5
                    return if (nameLen > 0 && start + nameLen <= data.size) start until (start + nameLen) else null
                }
                p += 4 + len
            }
        } catch (_: IndexOutOfBoundsException) {
            return null
        }
        return null
    }

    /**
     * Rewrites one TLS record into two valid records, splitting the payload at [pos] (an offset in
     * [data], must lie inside the payload). Servers reassemble handshake messages across records, but
     * a DPI that reads only the first record no longer sees the whole hello. Returns the new buffer.
     */
    fun splitRecord(data: ByteArray, pos: Int): ByteArray {
        require(pos in (RECORD_HEADER + 1) until data.size) { "split point outside the payload" }
        val first = pos - RECORD_HEADER
        val second = data.size - pos
        val out = ByteArray(data.size + RECORD_HEADER)
        System.arraycopy(data, 0, out, 0, RECORD_HEADER)
        out[3] = (first shr 8).toByte(); out[4] = first.toByte()
        System.arraycopy(data, RECORD_HEADER, out, RECORD_HEADER, first)
        System.arraycopy(data, 0, out, pos, RECORD_HEADER)
        out[pos + 3] = (second shr 8).toByte(); out[pos + 4] = second.toByte()
        System.arraycopy(data, pos, out, pos + RECORD_HEADER, second)
        return out
    }

    private fun u8(d: ByteArray, i: Int) = d[i].toInt() and 0xFF
    private fun u16(d: ByteArray, i: Int) = (u8(d, i) shl 8) or u8(d, i + 1)
}
