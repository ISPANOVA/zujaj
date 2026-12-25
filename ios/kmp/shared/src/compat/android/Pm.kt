@file:Suppress("unused", "UNUSED_PARAMETER")
package android.content.pm

import android.content.ComponentName
import android.content.Intent

/** iOS doesn't tell an app which others are installed: everything answers "not here". */
class PackageManager {
    class NameNotFoundException : Exception("not on this phone")
    fun getActivityIcon(c: ComponentName): android.graphics.Bitmap = throw NameNotFoundException()
    fun getApplicationIcon(p: String): android.graphics.Bitmap = zcompat.KnownApps.of(p)?.takeIf { p.contains("://") }?.icon(192) ?: throw NameNotFoundException()
    fun getPackageInfo(p: String, f: Int): Any = throw NameNotFoundException()
    fun getLaunchIntentForPackage(p: String): Intent? = null
    companion object { const val PERMISSION_GRANTED = 0; const val PERMISSION_DENIED = -1 }
}
