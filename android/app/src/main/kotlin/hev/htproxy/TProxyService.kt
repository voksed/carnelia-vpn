package hev.htproxy

/**
 * JNI entry points of the hev-socks5-tunnel library. The library registers its natives against this
 * exact class name (`hev/htproxy/TProxyService`) in `JNI_OnLoad`, so neither the package nor the
 * member names may change; the class is kept from shrinking in proguard-rules.pro.
 */
@Suppress("FunctionName")
class TProxyService {

    /** Starts the tunnel thread on [fd] with the YAML config at [configPath]; false when already running. */
    external fun TProxyStartService(configPath: String, fd: Int): Boolean

    /** Stops the tunnel thread and waits for it to finish. */
    external fun TProxyStopService(): Boolean

    external fun TProxyIsRunning(): Boolean

    /** Packet and byte counters: tx packets, tx bytes, rx packets, rx bytes. */
    external fun TProxyGetStats(): LongArray?

    companion object {
        init {
            System.loadLibrary("hev-socks5-tunnel")
        }
    }
}
