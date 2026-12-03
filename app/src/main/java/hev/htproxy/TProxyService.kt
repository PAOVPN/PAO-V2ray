package hev.htproxy

/**
 * JNI bridge for heiher/hev-socks5-tunnel (libhev-socks5-tunnel.so).
 * Compiled in CI with -DPKGNAME=hev/htproxy -DCLSNAME=TProxyService.
 */
object TProxyService {
    init {
        System.loadLibrary("hev-socks5-tunnel")
    }

    @JvmStatic
    external fun TProxyStartService(configPath: String, fd: Int)

    @JvmStatic
    external fun TProxyStopService()

    @JvmStatic
    external fun TProxyGetStats(): LongArray?
}
