package io.github.tom3k5.headphonesshapepeq

import android.app.Application
import io.github.tom3k5.headphonesshapepeq.core.Proven
import io.github.tom3k5.headphonesshapepeq.core.RejectedDevices

/**
 * Sets the one policy switch of the app before anything else runs: which writes, resets and widened limits that no unit has proven yet are on ([Proven]).
 * The "perf" (HeadphonesShape PEQ Private) and "debug" builds are review builds and run them, always labelled "not verified on hardware"; "release" and "beta" run only
 * what is proven.
 */
class HeadphonesShapeApplication : Application() {
    val rejectedDevices by lazy {
        assets.open("rejected-devices.json").bufferedReader().use { RejectedDevices(it.readText()) }
    }

    override fun onCreate() {
        super.onCreate()
        Proven.channel = Proven.channelFor(BuildConfig.BUILD_TYPE)
    }
}
