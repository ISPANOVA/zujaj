@file:Suppress("UNUSED_PARAMETER")
package androidx.core.content.res
object ResourcesCompat { fun getFont(c: android.content.Context, id: Int): android.graphics.Typeface? = ("font/" + com.smrh.zujaj.R.fonts[id] + ".ttf").let { n -> zcompat.assetPath(n)?.let { android.graphics.Typeface.fromFile(it) } ?: zcompat.asset(n)?.let { android.graphics.Typeface.fromBytes(it) } } }
