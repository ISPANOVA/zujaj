@file:Suppress("UNUSED_PARAMETER")
package androidx.core.content.res
object ResourcesCompat { fun getFont(c: android.content.Context, id: Int): android.graphics.Typeface? = zcompat.asset("font/" + com.smrh.zujaj.R.fonts[id] + ".ttf")?.let { android.graphics.Typeface.fromBytes(it) } }
