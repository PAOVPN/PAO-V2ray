package com.pao.v2raynet

import android.app.Application
import com.pao.v2raynet.core.CrashReporter

/**
 * Application entry point ensuring the global crash logger is registered before
 * any Activity or VpnService starts.
 */
class PaoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
    }
}
