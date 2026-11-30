package com.carnelia.vpn.core.desync

import java.net.Socket

/** Socket operations plain `java.net` does not offer. Implemented on Android; absent on a plain JVM. */
interface SocketControl {
    fun setTtl(socket: Socket, ttl: Int)
    /** Sends [value] as TCP urgent data. */
    fun sendUrgent(socket: Socket, value: Byte)
}

/** Delivers a first TLS record on [socket] according to a [DesyncStrategy]. */
object DesyncSender {

    private const val NORMAL_TTL = 64
    private const val URGENT_BYTE: Byte = 0x00

    /**
     * Writes [hello] using [strategy]. Strategies that need TTL or urgent data fall back to plain
     * segmentation when [control] is null, so the connection still goes through.
     */
    fun send(socket: Socket, hello: ByteArray, strategy: DesyncStrategy, control: SocketControl?) {
        socket.tcpNoDelay = true
        val sni = TlsHello.sniRange(hello)

        var buf = hello
        var shiftFrom = Int.MAX_VALUE
        strategy.recordSplit?.let { rec ->
            val at = rec.resolve(hello, sni)
            if (at > 5 && at < hello.size) {
                buf = TlsHello.splitRecord(hello, at)
                shiftFrom = at
            }
        }
        // TCP boundaries are given against the original hello; points after a record split move by the added header.
        val cuts = strategy.splits.map { p ->
            val at = p.resolve(hello, sni)
            if (at > shiftFrom) at + 5 else at
        }.filter { it in 1 until buf.size }.distinct().sorted()

        val pieces = ArrayList<Pair<Int, Int>>()
        var start = 0
        for (c in cuts) { pieces += start to c; start = c }
        pieces += start to buf.size

        val out = socket.getOutputStream()
        for ((i, piece) in pieces.withIndex()) {
            val (from, to) = piece
            val dropFirst = i == 0 && strategy.disorderFirst && control != null && pieces.size > 1
            if (dropFirst) control!!.setTtl(socket, 1)
            out.write(buf, from, to - from)
            out.flush()
            if (dropFirst) control!!.setTtl(socket, NORMAL_TTL)
            if (i == 0 && strategy.oobAfterFirst && control != null && pieces.size > 1) {
                control.sendUrgent(socket, URGENT_BYTE)
            }
            if (strategy.delayMs > 0 && i < pieces.lastIndex) Thread.sleep(strategy.delayMs.toLong())
        }
    }
}
