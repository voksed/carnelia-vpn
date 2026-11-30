package com.carnelia.vpn.core.desync

import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import java.io.FileDescriptor
import java.net.Socket

/**
 * TTL and urgent-data control through `android.system.Os`; no root needed. `ParcelFileDescriptor.fromSocket`
 * duplicates the descriptor, so options set on the duplicate apply to the socket itself.
 */
class AndroidSocketControl : SocketControl {

    override fun setTtl(socket: Socket, ttl: Int) = withFd(socket) { fd ->
        // Java sockets are dual-stack on Android, so the IPv6 option is what IPv4-mapped traffic honours.
        runCatching { Os.setsockoptInt(fd, OsConstants.IPPROTO_IP, OsConstants.IP_TTL, ttl) }
        runCatching { Os.setsockoptInt(fd, OsConstants.IPPROTO_IPV6, OsConstants.IPV6_UNICAST_HOPS, ttl) }
        Unit
    }

    override fun sendUrgent(socket: Socket, value: Byte) = withFd(socket) { fd ->
        Os.sendto(fd, byteArrayOf(value), 0, 1, OsConstants.MSG_OOB, null, 0)
        Unit
    }

    private inline fun withFd(socket: Socket, block: (FileDescriptor) -> Unit) {
        val pfd = ParcelFileDescriptor.fromSocket(socket)
        try {
            block(pfd.fileDescriptor)
        } finally {
            pfd.close()
        }
    }

    companion object {
        /** An instance on a real Android runtime, null on a plain JVM or in unit tests. */
        fun createOrNull(): SocketControl? = try {
            if (Build.VERSION.SDK_INT > 0) AndroidSocketControl() else null
        } catch (_: Throwable) {
            null
        }
    }
}
