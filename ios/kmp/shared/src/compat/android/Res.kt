@file:Suppress("unused", "UNUSED_PARAMETER")
package android.content.res

import zcompat.Host

class Resources { val displayMetrics get() = android.util.DisplayMetrics(); val configuration get() = Configuration(); fun getDimension(id: Int) = 22f * Host.density }
class Configuration {
    val screenWidthDp get() = (Host.widthPx / Host.density).toInt()
    val screenHeightDp get() = (Host.heightPx / Host.density).toInt()
    val uiMode get() = if (Host.dark) UI_MODE_NIGHT_YES else UI_MODE_NIGHT_NO
    companion object { const val UI_MODE_NIGHT_MASK = 0x30; const val UI_MODE_NIGHT_YES = 0x20; const val UI_MODE_NIGHT_NO = 0x10 }
}
class AssetManager { fun open(name: String): java.io.InputStream = java.io.ByteArrayInputStream(zcompat.asset(name) ?: throw java.io.FileNotFoundException(name)) }
