package hev.htproxy

/**
 * JNI bridge matching heiher/hev-socks5-tunnel (libhev-socks5-tunnel.so).
 * Package name must remain 'hev.htproxy' to match the native C JNI symbols.
 */
object TProxyService {
    init {
        System.loadLibrary("hev-socks5-tunnel")
    }

    external fun TProxyStartService(configPath: String, fd: Int)
    external fun TProxyStopService()
    external fun TProxyGetStats(): LongArray?
}
