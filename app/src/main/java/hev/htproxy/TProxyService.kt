package hev.htproxy

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Safe JNI bridge for heiher/hev-socks5-tunnel (libhev-socks5-tunnel.so).
 * Compiled in CI with -DPKGNAME=hev/htproxy -DCLSNAME=TProxyService.
 *
 * Method names and return types MUST match hev-jni.c's RegisterNatives table:
 * - TProxyStartService(Ljava/lang/String;I)Z
 * - TProxyStopService()Z
 * - TProxyIsRunning()Z
 * - TProxyGetStats()[J
 */
object TProxyService {

    @Volatile
    private var libraryLoaded = false

    @Volatile
    private var loadError: Throwable? = null

    @Volatile
    private var workerThread: Thread? = null

    private val startingOrRunning = AtomicBoolean(false)

    @JvmStatic
    external fun TProxyStartService(configPath: String, fd: Int): Boolean

    @JvmStatic
    external fun TProxyStopService(): Boolean

    @JvmStatic
    external fun TProxyIsRunning(): Boolean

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

    /**
     * Launches TProxyStartService on a dedicated daemon background Thread so:
     * 1. Blocking native tunnel loops never stall the caller's coroutine dispatcher.
     * 2. Native JNI thread attachment/stack limits never crash Dispatchers.IO.
     * 3. Immediate startup failures (false return / UnsatisfiedLinkError) surface cleanly.
     */
    fun safeStartService(configPath: String, fd: Int): Result<Unit> {
        val loadRes = ensureLoaded()
        if (loadRes.isFailure) {
            return Result.failure(
                loadRes.exceptionOrNull()
                    ?: UnsatisfiedLinkError("Failed to load libhev-socks5-tunnel.so")
            )
        }

        if (startingOrRunning.get()) {
            safeStopService()
        }

        val startupLatch = CountDownLatch(1)
        val startupError = AtomicReference<Throwable?>(null)
        val started = AtomicBoolean(false)

        val thread = Thread({
            try {
                startingOrRunning.set(true)
                val ok = TProxyStartService(configPath, fd)
                if (!ok) {
                    startupError.compareAndSet(
                        null,
                        IllegalStateException("TProxyStartService returned false")
                    )
                } else {
                    started.set(true)
                }
            } catch (t: Throwable) {
                startupError.compareAndSet(null, t)
            } finally {
                if (!started.get() || startupError.get() != null) {
                    startingOrRunning.set(false)
                }
                startupLatch.countDown()
            }
        }, "hev-socks5-tunnel").apply {
            isDaemon = true
            uncaughtExceptionHandler = Thread.UncaughtExceptionHandler { _, throwable ->
                startupError.compareAndSet(null, throwable)
                startingOrRunning.set(false)
                startupLatch.countDown()
            }
        }

        workerThread = thread
        try {
            thread.start()
            // Wait briefly so immediate errors or non-blocking pthread start results are observed.
            startupLatch.await(250L, TimeUnit.MILLISECONDS)
        } catch (t: Throwable) {
            startupError.compareAndSet(null, t)
        }

        val err = startupError.get()
        if (err != null) {
            startingOrRunning.set(false)
            return Result.failure(err)
        }
        return Result.success(Unit)
    }

    fun safeStopService(): Result<Unit> {
        if (!libraryLoaded) return Result.success(Unit)
        return try {
            TProxyStopService()
            try {
                workerThread?.join(600L)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
            workerThread = null
            startingOrRunning.set(false)
            Result.success(Unit)
        } catch (t: Throwable) {
            workerThread = null
            startingOrRunning.set(false)
            Result.failure(t)
        }
    }

    fun safeIsRunning(): Boolean {
        if (!libraryLoaded) return false
        return try {
            TProxyIsRunning()
        } catch (_: Throwable) {
            false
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
