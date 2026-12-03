package hev.htproxy

/**
 * Safe JNI bridge for heiher/hev-socks5-tunnel (libhev-socks5-tunnel.so).
 * Compiled in CI with -DPKGNAME=hev/htproxy -DCLSNAME=TProxyService.
 *
 * Loading happens lazily inside [ensureLoaded] so missing/mismatched ABIs
 * never trigger an uncaught ExceptionInInitializerError at class-load time.
 */
object TProxyService {

    @Volatile
    private var libraryLoaded = false

    @Volatile
    private var loadError: Throwable? = null

    @JvmStatic
    external fun TProxyStartService(configPath: String, fd: Int)

    @JvmStatic
    external fun TProxyStopService()

    @JvmStatic
    external fun TProxyGetStats(): LongArray?

    @Synchronized
    fun ensureLoaded(): Result<Unit> {
        if (libraryLoaded) return Result.success(Unit)
        loadError?.let { return Result.failure(it) }
        return try {
            System.loadLibrary("hev-socks5-tunnel")
            libraryLoaded = true
            Result.success(Unit)
        } catch (t: Throwable) {
            loadError = t
            Result.failure(t)
        }
    }

    fun safeStartService(configPath: String, fd: Int): Result<Unit> {
        val loadRes = ensureLoaded()
        if (loadRes.isFailure) {
            return Result.failure(
                loadRes.exceptionOrNull()
                    ?: UnsatisfiedLinkError("Failed to load libhev-socks5-tunnel.so")
            )
        }
        return try {
            TProxyStartService(configPath, fd)
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun safeStopService(): Result<Unit> {
        if (!libraryLoaded) return Result.success(Unit)
        return try {
            TProxyStopService()
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun safeGetStats(): LongArray? {
        if (!libraryLoaded) return null
        return try {
            TProxyGetStats()
        } catch (_: Throwable) {
            null
        }
    }
}
