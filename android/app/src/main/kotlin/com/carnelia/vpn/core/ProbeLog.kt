package com.carnelia.vpn.core

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Persistent log of block-detection runs: what each resolver answered, which strategies were tried
 * and how every attempt ended. Kept in memory for the screen and in a file so it survives restarts;
 * old lines are dropped once the limits are reached.
 */
object ProbeLog {

    private const val MAX_LINES = 600
    private const val MAX_FILE_BYTES = 200_000L

    private val lines = ArrayDeque<String>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private var file: File? = null

    /** Points the log at [dir] and loads what earlier runs wrote. Safe to call repeatedly. */
    @Synchronized
    fun attach(dir: File) {
        if (file != null) return
        val f = File(dir, "probe_log.txt")
        file = f
        runCatching { f.readLines().takeLast(MAX_LINES).forEach { lines.addLast(it) } }
    }

    @Synchronized
    fun add(message: String) {
        val line = "${timeFormat.format(Date())} $message"
        lines.addLast(line)
        while (lines.size > MAX_LINES) lines.removeFirst()
        file?.let { f ->
            runCatching {
                f.appendText(line + "\n")
                if (f.length() > MAX_FILE_BYTES) f.writeText(lines.joinToString("\n") + "\n")
            }
        }
    }

    @Synchronized
    fun text(): String = lines.joinToString("\n")

    @Synchronized
    fun tail(count: Int): String = lines.toList().takeLast(count).joinToString("\n")

    @Synchronized
    fun clear() {
        lines.clear()
        runCatching { file?.writeText("") }
    }
}
