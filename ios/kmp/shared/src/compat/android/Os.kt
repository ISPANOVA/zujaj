@file:Suppress("unused", "UNUSED_PARAMETER")
package android.os

import zcompat.Host

object Build {
    val MANUFACTURER = "Apple"; val MODEL get() = Host.model; val DEVICE get() = Host.model; val HARDWARE = "Apple"; val DISPLAY get() = Host.osVersion; val FINGERPRINT = "ios"; val BRAND = "Apple"
    object VERSION { val SDK_INT = 35; val RELEASE get() = Host.osVersion; val SECURITY_PATCH get() = Host.osVersion }
}
object SystemClock { fun elapsedRealtime() = zcompat.monotonic() / 1_000_000; fun uptimeMillis() = elapsedRealtime() }
