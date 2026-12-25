@file:Suppress("unused")
package androidx.core.graphics

import android.graphics.Color
import kotlin.math.abs
import kotlin.math.pow

object ColorUtils {
    fun calculateLuminance(c: Int): Double { fun l(v: Int): Double { val s = v / 255.0; return if (s < 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4) }; return 0.2126 * l(Color.red(c)) + 0.7152 * l(Color.green(c)) + 0.0722 * l(Color.blue(c)) }
    fun compositeColors(f: Int, b: Int): Int {
        val ba = Color.alpha(b); val fa = Color.alpha(f); val a = 0xFF - (0xFF - ba) * (0xFF - fa) / 0xFF
        fun k(x: Int, y: Int) = if (a == 0) 0 else (0xFF * x * fa + y * ba * (0xFF - fa)) / (a * 0xFF)
        return Color.argb(a, k(Color.red(f), Color.red(b)), k(Color.green(f), Color.green(b)), k(Color.blue(f), Color.blue(b)))
    }
    fun calculateContrast(f: Int, b: Int): Double { val x = calculateLuminance(if (Color.alpha(f) < 255) compositeColors(f, b) else f) + 0.05; val y = calculateLuminance(b) + 0.05; return maxOf(x, y) / minOf(x, y) }
    fun setAlphaComponent(c: Int, a: Int) = (c and 0xFFFFFF) or (a shl 24)
    fun blendARGB(a: Int, b: Int, r: Float): Int { val i = 1 - r; return Color.argb((Color.alpha(a) * i + Color.alpha(b) * r).toInt(), (Color.red(a) * i + Color.red(b) * r).toInt(), (Color.green(a) * i + Color.green(b) * r).toInt(), (Color.blue(a) * i + Color.blue(b) * r).toInt()) }
    fun colorToHSL(c: Int, o: FloatArray) {
        val r = Color.red(c) / 255f; val g = Color.green(c) / 255f; val b = Color.blue(c) / 255f; val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val d = mx - mn; val l = (mx + mn) / 2
        var h = 0f; var s = 0f
        if (mx != mn) { h = when (mx) { r -> ((g - b) / d) % 6f; g -> (b - r) / d + 2f; else -> (r - g) / d + 4f }; s = d / (1f - abs(2f * l - 1f)) }
        h = (h * 60f) % 360f; if (h < 0) h += 360f
        o[0] = h.coerceIn(0f, 360f); o[1] = s.coerceIn(0f, 1f); o[2] = l.coerceIn(0f, 1f)
    }
    fun HSLToColor(v: FloatArray): Int {
        val h = v[0]; val s = v[1]; val l = v[2]; val c = (1f - abs(2 * l - 1f)) * s; val m = l - 0.5f * c; val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
        val (r, g, b) = when ((h.toInt()) / 60) { 0 -> Triple(c, x, 0f); 1 -> Triple(x, c, 0f); 2 -> Triple(0f, c, x); 3 -> Triple(0f, x, c); 4 -> Triple(x, 0f, c); else -> Triple(c, 0f, x) }
        fun q(f: Float) = kotlin.math.round(255 * (f + m)).toInt().coerceIn(0, 255)
        return Color.rgb(q(r), q(g), q(b))
    }
}
