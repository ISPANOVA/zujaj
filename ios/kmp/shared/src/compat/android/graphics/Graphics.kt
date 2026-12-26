@file:Suppress("unused", "PropertyName", "MemberVisibilityCanBePrivate", "UNUSED_PARAMETER", "ClassName")
package android.graphics

import org.jetbrains.skia.BlendMode
import org.jetbrains.skia.ClipMode
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Font
import org.jetbrains.skia.FontEdging
import org.jetbrains.skia.FontHinting
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.FontStyle
import org.jetbrains.skia.GradientStyle
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.MaskFilter as SkMaskFilter
import org.jetbrains.skia.Matrix33
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.PaintMode
import org.jetbrains.skia.PaintStrokeCap
import org.jetbrains.skia.PaintStrokeJoin
import org.jetbrains.skia.PathDirection
import org.jetbrains.skia.PathFillMode
import org.jetbrains.skia.PathOp
import org.jetbrains.skia.RRect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.TextBlob
import org.jetbrains.skia.TextBlobBuilder
import org.jetbrains.skia.TextLine
import org.jetbrains.skia.shaper.ShapingOptions
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import org.jetbrains.skia.Bitmap as SkBitmap
import org.jetbrains.skia.Canvas as SkCanvas
import org.jetbrains.skia.ColorFilter as SkColorFilter
import org.jetbrains.skia.ColorMatrix as SkColorMatrix
import org.jetbrains.skia.Paint as SkPaint
import org.jetbrains.skia.Path as SkPath
import org.jetbrains.skia.PathEffect as SkPathEffect
import org.jetbrains.skia.PathMeasure as SkPathMeasure
import org.jetbrains.skia.Rect as SkRect
import org.jetbrains.skia.Shader as SkShader
import org.jetbrains.skia.Typeface as SkTypeface

/*
 * The part of android.graphics the app uses, drawn by Skia — the very engine Android's own Canvas uses —
 * so a widget comes out the same on an iPhone.
 */

// ---------------------------------------------------------------------------------------------- geometry
class Rect(var left: Int = 0, var top: Int = 0, var right: Int = 0, var bottom: Int = 0) {
    constructor(r: Rect) : this(r.left, r.top, r.right, r.bottom)
    fun width() = right - left
    fun height() = bottom - top
    fun centerX() = (left + right) shr 1
    fun centerY() = (top + bottom) shr 1
    fun exactCenterX() = (left + right) * 0.5f
    fun exactCenterY() = (top + bottom) * 0.5f
    fun set(l: Int, t: Int, r: Int, b: Int) { left = l; top = t; right = r; bottom = b }
    fun set(r: Rect) = set(r.left, r.top, r.right, r.bottom)
    fun isEmpty() = left >= right || top >= bottom
    fun contains(x: Int, y: Int) = x in left until right && y in top until bottom
    override fun toString() = "Rect($left, $top - $right, $bottom)"
}

class RectF(var left: Float = 0f, var top: Float = 0f, var right: Float = 0f, var bottom: Float = 0f) {
    constructor(r: RectF) : this(r.left, r.top, r.right, r.bottom)
    constructor(r: Rect) : this(r.left.toFloat(), r.top.toFloat(), r.right.toFloat(), r.bottom.toFloat())
    fun width() = right - left
    fun height() = bottom - top
    fun centerX() = (left + right) * 0.5f
    fun centerY() = (top + bottom) * 0.5f
    fun set(l: Float, t: Float, r: Float, b: Float) { left = l; top = t; right = r; bottom = b }
    fun set(r: RectF) = set(r.left, r.top, r.right, r.bottom)
    fun inset(dx: Float, dy: Float) { left += dx; top += dy; right -= dx; bottom -= dy }
    fun offset(dx: Float, dy: Float) { left += dx; right += dx; top += dy; bottom += dy }
    fun offsetTo(l: Float, t: Float) { right += l - left; bottom += t - top; left = l; top = t }
    fun contains(x: Float, y: Float) = left < right && top < bottom && x >= left && x < right && y >= top && y < bottom
    fun isEmpty() = left >= right || top >= bottom
    fun union(r: RectF) { if (r.isEmpty()) return; if (isEmpty()) set(r) else { left = min(left, r.left); top = min(top, r.top); right = max(right, r.right); bottom = max(bottom, r.bottom) } }
    fun intersects(l: Float, t: Float, r: Float, b: Float) = left < r && l < right && top < b && t < bottom
    fun intersect(r: RectF): Boolean {
        if (!intersects(r.left, r.top, r.right, r.bottom)) return false
        left = max(left, r.left); top = max(top, r.top); right = min(right, r.right); bottom = min(bottom, r.bottom); return true
    }
    override fun equals(other: Any?) = other is RectF && left == other.left && top == other.top && right == other.right && bottom == other.bottom
    override fun hashCode() = ((left.hashCode() * 31 + top.hashCode()) * 31 + right.hashCode()) * 31 + bottom.hashCode()
    override fun toString() = "RectF($left, $top, $right, $bottom)"
    internal val sk: SkRect get() = SkRect(min(left, right), min(top, bottom), max(left, right), max(top, bottom))
}

class Point(var x: Int = 0, var y: Int = 0)
class PointF(var x: Float = 0f, var y: Float = 0f)

object Color {
    const val BLACK = -0x1000000
    const val DKGRAY = -0xbbbbbc
    const val GRAY = -0x777778
    const val LTGRAY = -0x333334
    const val WHITE = -0x1
    const val RED = -0x10000
    const val GREEN = -0xff0100
    const val BLUE = -0xffff01
    const val YELLOW = -0x100
    const val CYAN = -0xff0001
    const val MAGENTA = -0xff01
    const val TRANSPARENT = 0
    fun alpha(c: Int) = c ushr 24
    fun red(c: Int) = (c shr 16) and 0xFF
    fun green(c: Int) = (c shr 8) and 0xFF
    fun blue(c: Int) = c and 0xFF
    fun argb(a: Int, r: Int, g: Int, b: Int) = (a shl 24) or (r shl 16) or (g shl 8) or b
    fun rgb(r: Int, g: Int, b: Int) = argb(255, r, g, b)
    fun parseColor(s: String): Int {
        require(s.startsWith("#")) { "Unknown color" }
        val v = s.substring(1).toLong(16)
        return when (s.length) { 7 -> (v or 0xFF000000L).toInt(); 9 -> v.toInt(); else -> throw IllegalArgumentException("Unknown color") }
    }
    fun RGBToHSV(r0: Int, g0: Int, b0: Int, hsv: FloatArray) {
        val r = r0 / 255f; val g = g0 / 255f; val b = b0 / 255f
        val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val d = mx - mn
        var h = if (d == 0f) 0f else when (mx) { r -> 60 * (((g - b) / d) % 6); g -> 60 * ((b - r) / d + 2); else -> 60 * ((r - g) / d + 4) }
        if (h < 0) h += 360f
        hsv[0] = h; hsv[1] = if (mx == 0f) 0f else d / mx; hsv[2] = mx
    }
    fun colorToHSV(c: Int, hsv: FloatArray) = RGBToHSV(red(c), green(c), blue(c), hsv)
    fun HSVToColor(hsv: FloatArray) = HSVToColor(255, hsv)
    fun HSVToColor(a: Int, hsv: FloatArray): Int {
        val h = ((hsv[0] % 360f) + 360f) % 360f; val s = hsv[1].coerceIn(0f, 1f); val v = hsv[2].coerceIn(0f, 1f)
        val c = v * s; val x = c * (1 - abs((h / 60f) % 2 - 1)); val m = v - c
        val (r, g, b) = when ((h / 60f).toInt()) { 0 -> Triple(c, x, 0f); 1 -> Triple(x, c, 0f); 2 -> Triple(0f, c, x); 3 -> Triple(0f, x, c); 4 -> Triple(x, 0f, c); else -> Triple(c, 0f, x) }
        fun q(f: Float) = ((f + m) * 255f + 0.5f).toInt().coerceIn(0, 255)
        return argb(a, q(r), q(g), q(b))
    }
    fun luminance(c: Int): Float {
        fun l(v: Int): Double { val s = v / 255.0; return if (s <= 0.04045) s / 12.92 else kotlin.math.exp(2.4 * kotlin.math.ln((s + 0.055) / 1.055)) }
        return (0.2126 * l(red(c)) + 0.7152 * l(green(c)) + 0.0722 * l(blue(c))).toFloat()
    }
}

class Matrix() {
    internal var m = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
    constructor(o: Matrix?) : this() { if (o != null) m = o.m.copyOf() }
    private fun mul(a: FloatArray, b: FloatArray) = FloatArray(9) { i -> val r = i / 3; val c = i % 3; a[r * 3] * b[c] + a[r * 3 + 1] * b[3 + c] + a[r * 3 + 2] * b[6 + c] }
    private fun t(x: Float, y: Float) = floatArrayOf(1f, 0f, x, 0f, 1f, y, 0f, 0f, 1f)
    private fun s(x: Float, y: Float, px: Float = 0f, py: Float = 0f) = floatArrayOf(x, 0f, px - x * px, 0f, y, py - y * py, 0f, 0f, 1f)
    private fun r(d: Float, px: Float = 0f, py: Float = 0f): FloatArray {
        val a = d * kotlin.math.PI / 180; val si = kotlin.math.sin(a).toFloat(); val co = kotlin.math.cos(a).toFloat()
        return floatArrayOf(co, -si, si * py + (1 - co) * px, si, co, -si * px + (1 - co) * py, 0f, 0f, 1f)
    }
    fun reset() { m = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f) }
    fun set(o: Matrix?) { if (o == null) reset() else m = o.m.copyOf() }
    fun setScale(x: Float, y: Float) { m = s(x, y) }
    fun setScale(x: Float, y: Float, px: Float, py: Float) { m = s(x, y, px, py) }
    fun setTranslate(x: Float, y: Float) { m = t(x, y) }
    fun setRotate(d: Float) { m = r(d) }
    fun setRotate(d: Float, px: Float, py: Float) { m = r(d, px, py) }
    fun postTranslate(x: Float, y: Float): Boolean { m = mul(t(x, y), m); return true }
    fun postScale(x: Float, y: Float): Boolean { m = mul(s(x, y), m); return true }
    fun postScale(x: Float, y: Float, px: Float, py: Float): Boolean { m = mul(s(x, y, px, py), m); return true }
    fun postRotate(d: Float): Boolean { m = mul(r(d), m); return true }
    fun postRotate(d: Float, px: Float, py: Float): Boolean { m = mul(r(d, px, py), m); return true }
    fun postConcat(o: Matrix): Boolean { m = mul(o.m, m); return true }
    fun preTranslate(x: Float, y: Float): Boolean { m = mul(m, t(x, y)); return true }
    fun preScale(x: Float, y: Float): Boolean { m = mul(m, s(x, y)); return true }
    fun preScale(x: Float, y: Float, px: Float, py: Float): Boolean { m = mul(m, s(x, y, px, py)); return true }
    fun preRotate(d: Float): Boolean { m = mul(m, r(d)); return true }
    fun preRotate(d: Float, px: Float, py: Float): Boolean { m = mul(m, r(d, px, py)); return true }
    fun preConcat(o: Matrix): Boolean { m = mul(m, o.m); return true }
    fun getValues(v: FloatArray) { m.copyInto(v) }
    fun setValues(v: FloatArray) { m = v.copyOf(9) }
    fun mapPoints(p: FloatArray) { var i = 0; while (i + 1 < p.size) { val x = p[i]; val y = p[i + 1]; p[i] = m[0] * x + m[1] * y + m[2]; p[i + 1] = m[3] * x + m[4] * y + m[5]; i += 2 } }
    fun mapRadius(r: Float) = r * kotlin.math.sqrt(abs(m[0] * m[4] - m[1] * m[3]))
    fun mapRect(r: RectF): Boolean {
        val p = floatArrayOf(r.left, r.top, r.right, r.top, r.right, r.bottom, r.left, r.bottom); mapPoints(p)
        r.set(minOf(p[0], p[2], minOf(p[4], p[6])), minOf(p[1], p[3], minOf(p[5], p[7])), maxOf(p[0], p[2], maxOf(p[4], p[6])), maxOf(p[1], p[3], maxOf(p[5], p[7]))); return true
    }
    fun mapRect(dst: RectF, src: RectF): Boolean { dst.set(src); return mapRect(dst) }
    fun invert(o: Matrix): Boolean {
        val a = m; val det = a[0] * a[4] - a[1] * a[3]; if (det == 0f) return false; val d = 1 / det
        o.m = floatArrayOf(a[4] * d, -a[1] * d, (a[1] * a[5] - a[2] * a[4]) * d, -a[3] * d, a[0] * d, (a[2] * a[3] - a[0] * a[5]) * d, 0f, 0f, 1f); return true
    }
    /** The perspective that takes four corners to four others (the only form the app uses). */
    fun setPolyToPoly(src: FloatArray, si: Int, dst: FloatArray, di: Int, n: Int): Boolean {
        require(n == 4)
        val a = Array(8) { DoubleArray(9) }
        for (i in 0 until 4) { val x = src[si + i * 2].toDouble(); val y = src[si + i * 2 + 1].toDouble(); val u = dst[di + i * 2].toDouble(); val v = dst[di + i * 2 + 1].toDouble()
            a[i * 2] = doubleArrayOf(x, y, 1.0, 0.0, 0.0, 0.0, -u * x, -u * y, u); a[i * 2 + 1] = doubleArrayOf(0.0, 0.0, 0.0, x, y, 1.0, -v * x, -v * y, v) }
        for (c in 0 until 8) { val p = (c until 8).maxBy { abs(a[it][c]) }; if (abs(a[p][c]) < 1e-9) return false; val t = a[p]; a[p] = a[c]; a[c] = t
            for (r in 0 until 8) if (r != c) { val f = a[r][c] / a[c][c]; for (k in c until 9) a[r][k] -= f * a[c][k] } }
        m = FloatArray(9) { if (it == 8) 1f else (a[it][8] / a[it][it]).toFloat() }; return true
    }
    internal val sk get() = Matrix33(*m)
    companion object { const val MSCALE_X = 0; const val MSKEW_X = 1; const val MTRANS_X = 2; const val MSKEW_Y = 3; const val MSCALE_Y = 4; const val MTRANS_Y = 5 }
}

// ---------------------------------------------------------------------------------------------- effects
object PorterDuff {
    enum class Mode(internal val sk: BlendMode) {
        CLEAR(BlendMode.CLEAR), SRC(BlendMode.SRC), DST(BlendMode.DST), SRC_OVER(BlendMode.SRC_OVER), DST_OVER(BlendMode.DST_OVER), SRC_IN(BlendMode.SRC_IN), DST_IN(BlendMode.DST_IN),
        SRC_OUT(BlendMode.SRC_OUT), DST_OUT(BlendMode.DST_OUT), SRC_ATOP(BlendMode.SRC_ATOP), DST_ATOP(BlendMode.DST_ATOP), XOR(BlendMode.XOR), DARKEN(BlendMode.DARKEN), LIGHTEN(BlendMode.LIGHTEN),
        MULTIPLY(BlendMode.MODULATE), SCREEN(BlendMode.SCREEN), ADD(BlendMode.PLUS), OVERLAY(BlendMode.OVERLAY)
    }
}
open class Xfermode internal constructor(internal val sk: BlendMode)
class PorterDuffXfermode(mode: PorterDuff.Mode) : Xfermode(mode.sk)

open class MaskFilter internal constructor(internal val sk: SkMaskFilter?)
class BlurMaskFilter(radius: Float, style: Blur) : MaskFilter(SkMaskFilter.makeBlur(style.sk, sigma(radius))) {
    enum class Blur(internal val sk: FilterBlurMode) { NORMAL(FilterBlurMode.NORMAL), SOLID(FilterBlurMode.SOLID), OUTER(FilterBlurMode.OUTER), INNER(FilterBlurMode.INNER) }
    internal companion object { fun sigma(r: Float) = if (r > 0) 0.57735f * r + 0.5f else 0.001f }
}

open class PathEffect internal constructor(internal val sk: SkPathEffect)
class DashPathEffect(intervals: FloatArray, phase: Float) : PathEffect(SkPathEffect.makeDash(intervals, phase))
class CornerPathEffect(radius: Float) : PathEffect(SkPathEffect.makeCorner(radius))

open class ColorFilter internal constructor(internal val sk: SkColorFilter)
class PorterDuffColorFilter(color: Int, mode: PorterDuff.Mode) : ColorFilter(SkColorFilter.makeBlend(color, mode.sk))
class LightingColorFilter(mul: Int, add: Int) : ColorFilter(SkColorFilter.makeLighting(mul, add))
class ColorMatrixColorFilter(a: FloatArray) : ColorFilter(SkColorFilter.makeMatrix(SkColorMatrix(*FloatArray(20) { if (it % 5 == 4) a[it] / 255f else a[it] }))) {
    constructor(m: ColorMatrix) : this(m.array)
}
class ColorMatrix() {
    val array = floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
    constructor(src: FloatArray) : this() { src.copyInto(array, 0, 0, 20) }
    fun set(src: FloatArray) { src.copyInto(array, 0, 0, 20) }
    fun reset() { for (i in 0 until 20) array[i] = if (i % 6 == 0) 1f else 0f }
    fun setScale(r: Float, g: Float, b: Float, a: Float) { reset(); array[0] = r; array[6] = g; array[12] = b; array[18] = a }
    fun setSaturation(s: Float) {
        reset(); val i = 1 - s; val r = 0.213f * i; val g = 0.715f * i; val b = 0.072f * i
        array[0] = r + s; array[1] = g; array[2] = b; array[5] = r; array[6] = g + s; array[7] = b; array[10] = r; array[11] = g; array[12] = b + s
    }
    fun setConcat(a: ColorMatrix, b: ColorMatrix) {
        val t = FloatArray(20); val x = a.array; val y = b.array; var k = 0
        for (j in 0 until 20 step 5) { for (i in 0 until 4) t[k++] = x[j] * y[i] + x[j + 1] * y[i + 5] + x[j + 2] * y[i + 10] + x[j + 3] * y[i + 15]; t[k++] = x[j] * y[4] + x[j + 1] * y[9] + x[j + 2] * y[14] + x[j + 3] * y[19] + x[j + 4] }
        t.copyInto(array)
    }
    fun postConcat(o: ColorMatrix) = setConcat(o, this)
    fun preConcat(o: ColorMatrix) = setConcat(this, o)
}

abstract class Shader {
    enum class TileMode(internal val sk: FilterTileMode) { CLAMP(FilterTileMode.CLAMP), REPEAT(FilterTileMode.REPEAT), MIRROR(FilterTileMode.MIRROR), DECAL(FilterTileMode.DECAL) }
    private var local: Matrix? = null
    private var made: SkShader? = null
    fun setLocalMatrix(m: Matrix?) { local = m?.let { Matrix(it) }; made = null }
    internal abstract fun make(m: Matrix33?): SkShader
    internal val sk: SkShader get() = made ?: make(local?.sk).also { made = it }
    protected fun style(t: TileMode, m: Matrix33?) = GradientStyle(t.sk, true, m)
}
class LinearGradient(private val x0: Float, private val y0: Float, private val x1: Float, private val y1: Float, private val colors: IntArray, private val pos: FloatArray?, private val tile: TileMode) : Shader() {
    constructor(x0: Float, y0: Float, x1: Float, y1: Float, c0: Int, c1: Int, tile: TileMode) : this(x0, y0, x1, y1, intArrayOf(c0, c1), null, tile)
    override fun make(m: Matrix33?) = if (x0 == x1 && y0 == y1) SkShader.makeColor(colors.last()) else SkShader.makeLinearGradient(x0, y0, x1, y1, colors, pos, style(tile, m))
}
class RadialGradient(private val x: Float, private val y: Float, private val r: Float, private val colors: IntArray, private val pos: FloatArray?, private val tile: TileMode) : Shader() {
    constructor(x: Float, y: Float, r: Float, c0: Int, c1: Int, tile: TileMode) : this(x, y, r, intArrayOf(c0, c1), null, tile)
    init { require(r > 0) { "radius must be > 0" } }
    override fun make(m: Matrix33?) = SkShader.makeRadialGradient(x, y, r, colors, pos, style(tile, m))
}
class SweepGradient(private val x: Float, private val y: Float, private val colors: IntArray, private val pos: FloatArray?) : Shader() {
    constructor(x: Float, y: Float, c0: Int, c1: Int) : this(x, y, intArrayOf(c0, c1), null)
    override fun make(m: Matrix33?) = SkShader.makeSweepGradient(x, y, 0f, 360f, colors, pos, style(TileMode.CLAMP, m))
}
class BitmapShader(private val b: Bitmap, private val tx: TileMode, private val ty: TileMode) : Shader() {
    override fun make(m: Matrix33?) = b.image().makeShader(tx.sk, ty.sk, SMOOTH, m)
}
internal val SMOOTH: SamplingMode = SamplingMode.LINEAR
internal val NEAREST: SamplingMode = SamplingMode.DEFAULT
/** for pictures drawn much smaller than they are (badges, photos): no jagged edges */
internal val SHRINK: SamplingMode = FilterMipmap(FilterMode.LINEAR, MipmapMode.LINEAR)

// ---------------------------------------------------------------------------------------------- type
class Typeface internal constructor(internal val sk: SkTypeface, val style: Int = 0, internal val fakeBold: Boolean = false) {
    companion object {
        const val NORMAL = 0; const val BOLD = 1; const val ITALIC = 2; const val BOLD_ITALIC = 3
        val DEFAULT: Typeface by lazy { Typeface(system(FontStyle.NORMAL)) }
        val DEFAULT_BOLD: Typeface by lazy { Typeface(system(FontStyle.BOLD), BOLD) }
        val SANS_SERIF get() = DEFAULT
        val MONOSPACE get() = DEFAULT
        val SERIF get() = DEFAULT
        private fun system(s: FontStyle): SkTypeface = FontMgr.default.matchFamilyStyle(null, s) ?: FontMgr.default.legacyMakeTypeface("", s) ?: SkTypeface.makeEmpty()
        fun create(t: Typeface?, style: Int): Typeface = if (style and BOLD != 0 && t != null) Typeface(t.sk, style, true) else if (style and BOLD != 0) DEFAULT_BOLD else t ?: DEFAULT
        fun create(family: String?, style: Int): Typeface = if (style and BOLD != 0) DEFAULT_BOLD else DEFAULT
        /** the file stays on disk and is read as needed */
        fun fromFile(p: String): Typeface? = FontMgr.default.makeFromFile(p, 0)?.let { Typeface(it) }
        fun fromBytes(b: ByteArray): Typeface? = FontMgr.default.makeFromData(Data.makeFromBytes(b))?.let { Typeface(it) }
    }
}

open class Paint() {
    enum class Align { LEFT, CENTER, RIGHT }
    enum class Style(internal val sk: PaintMode) { FILL(PaintMode.FILL), STROKE(PaintMode.STROKE), FILL_AND_STROKE(PaintMode.STROKE_AND_FILL) }
    enum class Cap(internal val sk: PaintStrokeCap) { BUTT(PaintStrokeCap.BUTT), ROUND(PaintStrokeCap.ROUND), SQUARE(PaintStrokeCap.SQUARE) }
    enum class Join(internal val sk: PaintStrokeJoin) { MITER(PaintStrokeJoin.MITER), ROUND(PaintStrokeJoin.ROUND), BEVEL(PaintStrokeJoin.BEVEL) }
    class FontMetrics(var top: Float = 0f, var ascent: Float = 0f, var descent: Float = 0f, var bottom: Float = 0f, var leading: Float = 0f)
    class FontMetricsInt(var top: Int = 0, var ascent: Int = 0, var descent: Int = 0, var bottom: Int = 0, var leading: Int = 0)

    constructor(flags: Int) : this() { this.flags = flags }
    constructor(o: Paint) : this() { set(o) }

    var flags = 0
    var color = Color.BLACK
    var alpha: Int
        get() = Color.alpha(color)
        set(v) { color = (color and 0xFFFFFF) or ((v and 0xFF) shl 24) }
    var style = Style.FILL
    var strokeWidth = 0f
    var strokeCap = Cap.BUTT
    var strokeJoin = Join.MITER
    var strokeMiter = 4f
    var shader: Shader? = null
    var maskFilter: MaskFilter? = null
    var pathEffect: PathEffect? = null
    var colorFilter: ColorFilter? = null
    var xfermode: Xfermode? = null
    var textSize = 12f
    var typeface: Typeface? = null
    var textAlign = Align.LEFT
    var letterSpacing = 0f
    var isFakeBoldText = false
    var textSkewX = 0f
    var textScaleX = 1f
    var isStrikeThruText = false
    var isUnderlineText = false
    var fontFeatureSettings: String? = null
    var isDither = false
    var isSubpixelText = false
    var isLinearText = false
    var isAntiAlias: Boolean
        get() = flags and ANTI_ALIAS_FLAG != 0
        set(v) { flags = if (v) flags or ANTI_ALIAS_FLAG else flags and ANTI_ALIAS_FLAG.inv() }
    var isFilterBitmap: Boolean
        get() = flags and FILTER_BITMAP_FLAG != 0
        set(v) { flags = if (v) flags or FILTER_BITMAP_FLAG else flags and FILTER_BITMAP_FLAG.inv() }
    internal var shR = 0f; internal var shX = 0f; internal var shY = 0f; internal var shC = 0
    fun setShadowLayer(r: Float, dx: Float, dy: Float, c: Int) { shR = r; shX = dx; shY = dy; shC = c }
    fun clearShadowLayer() { shR = 0f }
    fun reset() { set(Paint()) }
    fun set(o: Paint) {
        flags = o.flags; color = o.color; style = o.style; strokeWidth = o.strokeWidth; strokeCap = o.strokeCap; strokeJoin = o.strokeJoin; strokeMiter = o.strokeMiter; shader = o.shader
        maskFilter = o.maskFilter; pathEffect = o.pathEffect; colorFilter = o.colorFilter; xfermode = o.xfermode; textSize = o.textSize; typeface = o.typeface; textAlign = o.textAlign
        letterSpacing = o.letterSpacing; isFakeBoldText = o.isFakeBoldText; textSkewX = o.textSkewX; textScaleX = o.textScaleX; shR = o.shR; shX = o.shX; shY = o.shY; shC = o.shC
    }

    internal fun sk(): SkPaint = SkPaint().also { p ->
        p.isAntiAlias = isAntiAlias
        p.color = color
        p.mode = style.sk
        p.strokeWidth = strokeWidth; p.strokeCap = strokeCap.sk; p.strokeJoin = strokeJoin.sk; p.strokeMiter = strokeMiter
        shader?.let { p.shader = it.sk }
        maskFilter?.sk?.let { p.maskFilter = it }
        pathEffect?.let { p.pathEffect = it.sk }
        colorFilter?.let { p.colorFilter = it.sk }
        xfermode?.let { p.blendMode = it.sk }
    }
    /** The blurred copy drawn under the shape, like Android's shadow layer; null when there is none. */
    internal fun shadow(): SkPaint? {
        if (shR <= 0f || Color.alpha(shC) == 0) return null
        val a = if (Color.alpha(shC) == 255) Color.alpha(color) else Color.alpha(shC)
        return sk().also { p -> p.shader = null; p.color = (shC and 0xFFFFFF) or (a shl 24); p.maskFilter = SkMaskFilter.makeBlur(FilterBlurMode.NORMAL, BlurMaskFilter.sigma(shR)) }
    }

    // ---- text
    internal fun font(): Font {
        val t = typeface ?: Typeface.DEFAULT
        return Font(t.sk, textSize).apply {
            edging = FontEdging.ANTI_ALIAS; hinting = FontHinting.NONE; isSubpixel = true; isLinearMetrics = true
            isEmboldened = isFakeBoldText || t.fakeBold; skewX = textSkewX; scaleX = textScaleX
        }
    }
    val fontMetrics: FontMetrics get() { val m = font().metrics; return FontMetrics(m.top, m.ascent, m.descent, m.bottom, m.leading) }
    val fontMetricsInt: FontMetricsInt get() = fontMetrics.let { FontMetricsInt(floor(it.top).toInt(), floor(it.ascent + 0.5f).toInt(), floor(it.descent + 0.5f).toInt(), ceil(it.bottom).toInt(), it.leading.toInt()) }
    val fontSpacing: Float get() = fontMetrics.let { it.descent - it.ascent + it.leading }
    fun ascent() = fontMetrics.ascent
    fun descent() = fontMetrics.descent
    fun measureText(s: String): Float = if (s.isEmpty()) 0f else Text.shape(this, s).width
    fun measureText(s: CharSequence, a: Int, b: Int) = measureText(s.subSequence(a, b).toString())
    fun measureText(s: String, a: Int, b: Int) = measureText(s.substring(a, b))
    fun getTextBounds(s: String, a: Int, b: Int, out: Rect) {
        val r = Text.shape(this, s.substring(a, b)).ink
        out.set(floor(r.left).toInt(), floor(r.top).toInt(), ceil(r.right).toInt(), ceil(r.bottom).toInt())
    }
    fun getTextPath(s: String, a: Int, b: Int, x: Float, y: Float, path: Path) {
        val f = font(); val g = Text.shape(this, s.substring(a, b)); path.sk.reset()
        path.sk.addPath(g.path(f), x, y)
    }
    fun breakText(s: String, forwards: Boolean, maxW: Float, out: FloatArray?): Int { var n = s.length; while (n > 0 && measureText(s.substring(0, n)) > maxW) n--; out?.set(0, measureText(s.substring(0, n))); return n }
    fun hasGlyph(s: String) = (typeface ?: Typeface.DEFAULT).sk.getStringGlyphs(s).none { it == 0.toShort() }

    companion object {
        const val ANTI_ALIAS_FLAG = 1; const val FILTER_BITMAP_FLAG = 2; const val DITHER_FLAG = 4; const val UNDERLINE_TEXT_FLAG = 8; const val STRIKE_THRU_TEXT_FLAG = 16
        const val FAKE_BOLD_TEXT_FLAG = 32; const val LINEAR_TEXT_FLAG = 64; const val SUBPIXEL_TEXT_FLAG = 128
    }
}

/** Shaping (joined Arabic, mixed directions, missing glyphs from the system fonts) and letter spacing. */
internal object Text {
    /** a stretch of one direction, already shaped, [x] from the start of the line */
    class Part(val blob: TextBlob, val x: Float, val glyphs: ShortArray, val xs: FloatArray, val ys: FloatArray, private val own: Font?) {
        /** the ink of the letters themselves (a blob only knows a loose box) */
        val ink: SkRect by lazy {
            val f = own ?: return@lazy blob.tightBounds
            var l = Float.MAX_VALUE; var t = Float.MAX_VALUE; var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
            f.getBounds(glyphs).forEachIndexed { i, k -> if (k.width > 0f || k.height > 0f) { l = min(l, xs[i] + k.left); r = max(r, xs[i] + k.right); t = min(t, ys[i] + k.top); b = max(b, ys[i] + k.bottom) } }
            if (l > r) SkRect(0f, 0f, 0f, 0f) else SkRect(l, t, r, b)
        }
    }
    class Shaped(val parts: List<Part>, val width: Float) {
        val ink: SkRect by lazy {
            var l = Float.MAX_VALUE; var t = Float.MAX_VALUE; var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
            for (p in parts) { val k = p.ink; if (k.width <= 0f && k.height <= 0f) continue; l = min(l, k.left + p.x); r = max(r, k.right + p.x); t = min(t, k.top); b = max(b, k.bottom) }
            if (l > r) SkRect(0f, 0f, 0f, 0f) else SkRect(l, t, r, b)
        }
        fun path(f: Font): SkPath { val out = SkPath(); for (p in parts) p.glyphs.forEachIndexed { i, g -> f.getPath(g)?.let { out.addPath(it, p.x + p.xs[i], p.ys[i]) } }; return out }
        inline fun each(b: (TextBlob, Float) -> Unit) { for (p in parts) b(p.blob, p.x) }
    }
    private fun rtl(c: Char) = (c in '\u0590'..'\u08FF' || c in '\uFB1D'..'\uFDFF' || c in '\uFE70'..'\uFEFE') && !arDigit(c) && c != '\u066A' && c != '\u066B' && c != '\u066C' && c !in '\u06F0'..'\u06F9'
    private fun arDigit(c: Char) = c in '\u0660'..'\u0669'
    /** Android takes the direction from the first letter that has one. */
    fun isRtl(s: String): Boolean { for (c in s) { if (c == '\u200F' || rtl(c)) return true; if (c == '\u200E' || c.isLetter()) return false }; return false }
    private val LTR = ShapingOptions.DEFAULT.withLeftToRight(true)
    private val RTL = ShapingOptions.DEFAULT.withLeftToRight(false)

    /** The Unicode bidirectional rules for one line (no nested embeddings): the level of every character. */
    private fun levels(s: String, base: Int): IntArray {
        val n = s.length; val t = CharArray(n) // L R E(uropean number) A(rabic number) S(eparator +-) C(ommon separator) T(erminator) N(eutral)
        for (i in 0 until n) { val c = s[i]; t[i] = when {
            c == '\u200F' || rtl(c) -> 'R'; c in '0'..'9' || c in '\u06F0'..'\u06F9' -> 'E'; arDigit(c) || c == '\u066B' || c == '\u066C' -> 'A'
            c == '+' || c == '-' -> 'S'; c == ',' || c == '.' || c == ':' || c == '/' || c == '\u00A0' -> 'C'; c in "%$#\u00B0\u20AC\u00A3\u066A" -> 'T'; c == '\u200E' || c.isLetter() -> 'L'
            c.isLowSurrogate() && i > 0 -> t[i - 1]; c == '\uFE0F' || c == '\u200D' -> if (i > 0) t[i - 1] else 'N'; else -> 'N' } }
        var strong = if (base == 1) 'R' else 'L'
        val arabicBefore = BooleanArray(n); var ar = false
        for (i in 0 until n) { if (t[i] == 'R') ar = true else if (t[i] == 'L') ar = false; arabicBefore[i] = ar }
        for (i in 0 until n) if (t[i] == 'E' && arabicBefore[i]) t[i] = 'A'
        for (i in 1 until n - 1) if ((t[i] == 'S' && t[i - 1] == 'E' && t[i + 1] == 'E') || (t[i] == 'C' && (t[i - 1] == 'E' || t[i - 1] == 'A') && t[i - 1] == t[i + 1])) t[i] = t[i - 1]
        var i = 0
        while (i < n) { if (t[i] != 'T') { i++; continue }; var j = i; while (j < n && t[j] == 'T') j++; val near = (i > 0 && t[i - 1] == 'E') || (j < n && t[j] == 'E'); for (k in i until j) t[k] = if (near) 'E' else 'N'; i = j }
        for (k in 0 until n) { if (t[k] == 'S' || t[k] == 'C') t[k] = 'N'; if (t[k] == 'L' || t[k] == 'R') strong = t[k]; if (t[k] == 'E' && strong == 'L') t[k] = 'L' }
        i = 0
        val b = if (base == 1) 'R' else 'L'
        fun side(c: Char) = if (c == 'L') 'L' else 'R'
        while (i < n) { if (t[i] != 'N') { i++; continue }; var j = i; while (j < n && t[j] == 'N') j++; val l = if (i > 0) side(t[i - 1]) else b; val r = if (j < n) side(t[j]) else b; for (k in i until j) t[k] = if (l == r) l else b; i = j }
        return IntArray(n) { k -> if (base == 0) when (t[k]) { 'L' -> 0; 'R' -> 1; else -> 2 } else if (t[k] == 'R') 1 else 2 }
    }

    private data class Key(val t: Typeface, val size: Float, val bold: Boolean, val skew: Float, val sx: Float, val gap: Float, val s: String, val rtl: Boolean)
    private val cache = object : android.util.LruCache<Key, Shaped>(600) {}
    fun forget() = cache.evictAll()
    /** the same words are measured several times while a design is fitted, so shaped lines are kept */
    fun shape(p: Paint, s: String, rtl: Boolean = isRtl(s)): Shaped {
        val k = Key(p.typeface ?: Typeface.DEFAULT, p.textSize, p.isFakeBoldText, p.textSkewX, p.textScaleX, p.letterSpacing, s, rtl)
        return cache.get(k) ?: make(p, s, rtl).also { cache.put(k, it) }
    }
    private fun make(p: Paint, s: String, rtl: Boolean): Shaped {
        val f = p.font()
        val complex = s.any { rtl(it) || arDigit(it) || it.isSurrogate() || it > '\u2FFF' } || f.typeface?.getStringGlyphs(s)?.any { it == 0.toShort() } != false
        if (p.letterSpacing != 0f && !complex) return spaced(f, s, p.letterSpacing * p.textSize)
        if (!complex && !rtl) return part(f, s, LTR, 0f).let { (q, w) -> Shaped(listOfNotNull(q), w) }
        val lv = levels(s, if (rtl) 1 else 0)
        // stretches of one level, put in the order they are seen
        val runs = ArrayList<IntArray>(); var a = 0
        for (i in 1..s.length) if (i == s.length || lv[i] != lv[a]) { runs.add(intArrayOf(a, i, lv[a])); a = i }
        for (level in (runs.maxOfOrNull { it[2] } ?: 0) downTo 1) { var i = 0; while (i < runs.size) { if (runs[i][2] < level) { i++; continue }; var j = i; while (j < runs.size && runs[j][2] >= level) j++; runs.subList(i, j).reverse(); i = j } }
        var x = 0f; val parts = ArrayList<Part>()
        for ((b, e, l) in runs) { val (q, w) = part(f, s.substring(b, e), if (l % 2 == 1) RTL else LTR, x); q?.let { parts.add(it) }; x += w }
        return Shaped(parts, x)
    }
    private fun part(f: Font, s: String, o: ShapingOptions, x: Float): Pair<Part?, Float> {
        val line = TextLine.make(s, f, o); val pos = line.positions
        return line.textBlob?.let { Part(it, x, line.glyphs, FloatArray(pos.size / 2) { i -> pos[i * 2] }, FloatArray(pos.size / 2) { i -> pos[i * 2 + 1] }, f.takeIf { k -> k.typeface?.getStringGlyphs(s)?.none { g -> g == 0.toShort() } == true }) } to line.width
    }
    private fun spaced(f: Font, s: String, extra: Float): Shaped {
        val g = f.getStringGlyphs(s); val w = f.getWidths(g); val xs = FloatArray(g.size); var x = 0f
        for (i in g.indices) { xs[i] = x; x += w[i] + extra }
        return Shaped(listOfNotNull(TextBlobBuilder().appendRunPos(f, g, Array(g.size) { i -> org.jetbrains.skia.Point(xs[i], 0f) }).build()?.let { Part(it, 0f, g, xs, FloatArray(g.size), f) }), x)
    }
}

// ---------------------------------------------------------------------------------------------- paths
class Path() {
    enum class Direction(internal val sk: PathDirection) { CW(PathDirection.CLOCKWISE), CCW(PathDirection.COUNTER_CLOCKWISE) }
    enum class Op(internal val sk: PathOp) { DIFFERENCE(PathOp.DIFFERENCE), INTERSECT(PathOp.INTERSECT), UNION(PathOp.UNION), XOR(PathOp.XOR), REVERSE_DIFFERENCE(PathOp.REVERSE_DIFFERENCE) }
    enum class FillType(internal val sk: PathFillMode) { WINDING(PathFillMode.WINDING), EVEN_ODD(PathFillMode.EVEN_ODD), INVERSE_WINDING(PathFillMode.INVERSE_WINDING), INVERSE_EVEN_ODD(PathFillMode.INVERSE_EVEN_ODD) }
    internal var sk = SkPath()
    constructor(o: Path) : this() { sk = SkPath().addPath(o.sk); fillType = o.fillType }
    var fillType = FillType.WINDING
        set(v) { field = v; sk.fillMode = v.sk }
    val isEmpty: Boolean get() = sk.isEmpty
    fun reset() { sk = SkPath(); fillType = FillType.WINDING }
    fun rewind() = reset()
    fun moveTo(x: Float, y: Float) { sk.moveTo(x, y) }
    fun rMoveTo(x: Float, y: Float) { sk.rMoveTo(x, y) }
    fun lineTo(x: Float, y: Float) { sk.lineTo(x, y) }
    fun rLineTo(x: Float, y: Float) { sk.rLineTo(x, y) }
    fun quadTo(a: Float, b: Float, c: Float, d: Float) { sk.quadTo(a, b, c, d) }
    fun rQuadTo(a: Float, b: Float, c: Float, d: Float) { sk.rQuadTo(a, b, c, d) }
    fun cubicTo(a: Float, b: Float, c: Float, d: Float, e: Float, f: Float) { sk.cubicTo(a, b, c, d, e, f) }
    fun rCubicTo(a: Float, b: Float, c: Float, d: Float, e: Float, f: Float) { sk.rCubicTo(a, b, c, d, e, f) }
    fun arcTo(r: RectF, start: Float, sweep: Float) { sk.arcTo(r.sk, start, sweep, false) }
    fun arcTo(r: RectF, start: Float, sweep: Float, move: Boolean) { sk.arcTo(r.sk, start, sweep, move) }
    fun arcTo(l: Float, t: Float, r: Float, b: Float, start: Float, sweep: Float, move: Boolean) = arcTo(RectF(l, t, r, b), start, sweep, move)
    fun close() { sk.closePath() }
    fun addRect(r: RectF, d: Direction) { sk.addRect(r.sk, d.sk) }
    fun addRect(l: Float, t: Float, r: Float, b: Float, d: Direction) = addRect(RectF(l, t, r, b), d)
    fun addOval(r: RectF, d: Direction) { sk.addOval(r.sk, d.sk) }
    fun addOval(l: Float, t: Float, r: Float, b: Float, d: Direction) = addOval(RectF(l, t, r, b), d)
    fun addCircle(x: Float, y: Float, r: Float, d: Direction) { sk.addCircle(x, y, r, d.sk) }
    fun addArc(r: RectF, start: Float, sweep: Float) { sk.addArc(r.sk, start, sweep) }
    fun addArc(l: Float, t: Float, r: Float, b: Float, start: Float, sweep: Float) = addArc(RectF(l, t, r, b), start, sweep)
    fun addRoundRect(r: RectF, rx: Float, ry: Float, d: Direction) { sk.addRRect(rr(r, rx, ry), d.sk) }
    fun addRoundRect(l: Float, t: Float, r: Float, b: Float, rx: Float, ry: Float, d: Direction) = addRoundRect(RectF(l, t, r, b), rx, ry, d)
    fun addRoundRect(r: RectF, radii: FloatArray, d: Direction) { val s = r.sk; sk.addRRect(RRect.makeComplexLTRB(s.left, s.top, s.right, s.bottom, radii), d.sk) }
    fun addPath(o: Path) { sk.addPath(o.sk) }
    fun addPath(o: Path, dx: Float, dy: Float) { sk.addPath(o.sk, dx, dy) }
    fun addPath(o: Path, m: Matrix) { sk.addPath(o.sk, m.sk) }
    fun set(o: Path) { sk = SkPath().addPath(o.sk); fillType = o.fillType }
    fun transform(m: Matrix) { sk.transform(m.sk) }
    fun transform(m: Matrix, dst: Path?) { if (dst == null) transform(m) else { dst.set(this); dst.transform(m) } }
    fun offset(dx: Float, dy: Float) { sk.offset(dx, dy) }
    fun computeBounds(r: RectF, exact: Boolean) { val b = sk.computeTightBounds(); r.set(b.left, b.top, b.right, b.bottom) }
    fun op(o: Path, op: Op): Boolean = op(this, o, op)
    fun op(a: Path, b: Path, op: Op): Boolean { val r = SkPath.makeCombining(a.sk, b.sk, op.sk) ?: return false; sk = r; return true }
    internal companion object {
        fun rr(r: RectF, rx: Float, ry: Float): RRect { val s = r.sk; return RRect.makeLTRB(s.left, s.top, s.right, s.bottom, rx.coerceIn(0f, max(0f, s.width / 2)), ry.coerceIn(0f, max(0f, s.height / 2))) }
    }
}

class PathMeasure(path: Path, close: Boolean) {
    private val m = SkPathMeasure(path.sk, close)
    val length: Float get() = m.length
    fun getSegment(a: Float, b: Float, dst: Path, move: Boolean): Boolean = m.getSegment(a, b, dst.sk, move)
    fun getPosTan(d: Float, pos: FloatArray?, tan: FloatArray?): Boolean {
        val p = m.getPosition(d) ?: return false; pos?.let { it[0] = p.x; it[1] = p.y }
        m.getTangent(d)?.let { t -> tan?.let { it[0] = t.x; it[1] = t.y } }; return true
    }
    fun nextContour() = m.nextContour()
}

// ---------------------------------------------------------------------------------------------- pictures
class Bitmap internal constructor(internal val sk: SkBitmap, private var opaqueHint: Boolean = false) {
    enum class Config { ALPHA_8, RGB_565, ARGB_8888, RGBA_F16, HARDWARE }
    enum class CompressFormat(internal val sk: EncodedImageFormat) { JPEG(EncodedImageFormat.JPEG), PNG(EncodedImageFormat.PNG), WEBP(EncodedImageFormat.WEBP), WEBP_LOSSY(EncodedImageFormat.WEBP), WEBP_LOSSLESS(EncodedImageFormat.WEBP) }
    val width: Int = sk.width
    val height: Int = sk.height
    val byteCount: Int get() = width * height * 4
    val allocationByteCount get() = byteCount
    val isMutable get() = true
    val config: Config? get() = Config.ARGB_8888
    var isRecycled = false; private set
    var density = 0
    fun hasAlpha() = true
    fun prepareToDraw() {}
    fun recycle() { if (!isRecycled) { isRecycled = true; img?.close(); img = null; sk.close() } }

    private var img: Image? = null
    private var imgGen = -1
    /** The picture as Skia wants it for drawing; kept until the pixels change. */
    internal fun image(): Image { val g = sk.generationId; img?.let { if (imgGen == g) return it }; return Image.makeFromBitmap(sk).also { img = it; imgGen = sk.generationId } }

    fun getPixel(x: Int, y: Int): Int = sk.getColor(x, y)
    fun setPixel(x: Int, y: Int, c: Int) { sk.erase(c, org.jetbrains.skia.IRect.makeXYWH(x, y, 1, 1)) }
    fun getPixels(out: IntArray, offset: Int, stride: Int, x: Int, y: Int, w: Int, h: Int) {
        val b = sk.readPixels(ImageInfo(w, h, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL), w * 4, x, y) ?: return
        var i = 0
        for (r in 0 until h) { var o = offset + r * stride; for (c in 0 until w) { out[o++] = (b[i].toInt() and 0xFF) or ((b[i + 1].toInt() and 0xFF) shl 8) or ((b[i + 2].toInt() and 0xFF) shl 16) or (b[i + 3].toInt() shl 24); i += 4 } }
    }
    fun setPixels(px: IntArray, offset: Int, stride: Int, x: Int, y: Int, w: Int, h: Int) {
        val b = ByteArray(w * h * 4); var i = 0
        for (r in 0 until h) { var o = offset + r * stride; for (c in 0 until w) { val v = px[o++]; b[i++] = v.toByte(); b[i++] = (v shr 8).toByte(); b[i++] = (v shr 16).toByte(); b[i++] = (v ushr 24).toByte() } }
        val im = Image.makeRaster(ImageInfo(w, h, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL), b, w * 4)
        SkCanvas(sk).drawImageRect(im, SkRect.makeWH(w.toFloat(), h.toFloat()), SkRect.makeXYWH(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat()), NEAREST, SkPaint().apply { blendMode = BlendMode.SRC }, true)
        sk.notifyPixelsChanged()
    }
    fun eraseColor(c: Int) { sk.erase(c) }
    fun copy(c: Config?, mutable: Boolean): Bitmap = make(width, height).also { Canvas(it).drawBitmap(this, 0f, 0f, null) }
    /** Only the shape: painted later in the paint's own colour. */
    fun extractAlpha(): Bitmap = make(width, height).also { o ->
        SkCanvas(o.sk).drawImage(image(), 0f, 0f, SkPaint().apply { colorFilter = SkColorFilter.makeBlend(Color.BLACK, BlendMode.SRC_IN) }); o.sk.notifyPixelsChanged(); o.alphaOnly = true
    }
    internal var alphaOnly = false
    fun compress(f: CompressFormat, q: Int, o: java.io.OutputStream): Boolean { o.write(encode(f, q) ?: return false); return true }
    fun encode(f: CompressFormat, q: Int): ByteArray? = image().encodeToData(f.sk, q)?.let { d -> d.bytes.also { d.close() } }
    fun sameAs(o: Bitmap) = width == o.width && height == o.height && IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }.contentEquals(IntArray(width * height).also { o.getPixels(it, 0, width, 0, 0, width, height) })

    companion object {
        internal fun make(w: Int, h: Int): Bitmap { require(w > 0 && h > 0) { "width and height must be > 0" }; return Bitmap(SkBitmap().apply { allocPixels(ImageInfo.makeN32(w, h, ColorAlphaType.PREMUL)); erase(0) }) }
        fun createBitmap(w: Int, h: Int, c: Config) = make(w, h)
        fun createBitmap(px: IntArray, w: Int, h: Int, c: Config) = make(w, h).also { it.setPixels(px, 0, w, 0, 0, w, h) }
        fun createBitmap(src: Bitmap) = src
        fun createBitmap(src: Bitmap, x: Int, y: Int, w: Int, h: Int) = createBitmap(src, x, y, w, h, null, false)
        fun createBitmap(src: Bitmap, x: Int, y: Int, w: Int, h: Int, m: Matrix?, filter: Boolean): Bitmap {
            val r = RectF(0f, 0f, w.toFloat(), h.toFloat()); m?.mapRect(r)
            val o = make(max(1, kotlin.math.round(r.width()).toInt()), max(1, kotlin.math.round(r.height()).toInt()))
            val c = Canvas(o); c.translate(-r.left, -r.top); m?.let { c.concat(it) }
            c.drawBitmap(src, Rect(x, y, x + w, y + h), RectF(0f, 0f, w.toFloat(), h.toFloat()), Paint(if (filter) Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG else 0)); return o
        }
        fun createScaledBitmap(src: Bitmap, w: Int, h: Int, filter: Boolean): Bitmap {
            if (w == src.width && h == src.height) return src
            return make(w, h).also { Canvas(it).drawBitmap(src, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), Paint(if (filter) Paint.FILTER_BITMAP_FLAG else 0)) }
        }
        fun fromEncoded(b: ByteArray, sample: Int = 1): Bitmap? = runCatching {
            val im = Image.makeFromEncoded(b); val w = max(1, im.width / sample); val h = max(1, im.height / sample); val o = make(w, h)
            SkCanvas(o.sk).drawImageRect(im, SkRect.makeWH(im.width.toFloat(), im.height.toFloat()), SkRect.makeWH(w.toFloat(), h.toFloat()), if (sample > 1) SHRINK else SMOOTH, null, true)
            o.sk.notifyPixelsChanged(); im.close(); o
        }.getOrNull()
    }
}

object BitmapFactory {
    class Options { var inJustDecodeBounds = false; var inSampleSize = 1; var outWidth = 0; var outHeight = 0; var inPreferredConfig: Bitmap.Config? = null; var inMutable = false; var outMimeType: String? = null; var inScaled = false }
    fun decodeByteArray(b: ByteArray, off: Int, len: Int, o: Options? = null): Bitmap? {
        val d = if (off == 0 && len == b.size) b else b.copyOfRange(off, off + len)
        if (o?.inJustDecodeBounds == true) { runCatching { org.jetbrains.skia.Codec.makeFromData(Data.makeFromBytes(d)) }.getOrNull()?.let { o.outWidth = it.width; o.outHeight = it.height } ?: run { o.outWidth = -1; o.outHeight = -1 }; return null }
        return Bitmap.fromEncoded(d, max(1, o?.inSampleSize ?: 1))
    }
    fun decodeFile(path: String, o: Options? = null): Bitmap? { val f = java.io.File(path); if (!f.exists()) return null; val b = f.readBytes(); return decodeByteArray(b, 0, b.size, o) }
    fun decodeStream(s: java.io.InputStream?, pad: Rect?, o: Options?): Bitmap? = s?.readBytes()?.let { decodeByteArray(it, 0, it.size, o) }
    fun decodeStream(s: java.io.InputStream?): Bitmap? = s?.readBytes()?.let { decodeByteArray(it, 0, it.size) }
}

// ---------------------------------------------------------------------------------------------- canvas
class Canvas internal constructor(internal val sk: SkCanvas, private val target: SkBitmap?, val width: Int, val height: Int) {
    constructor(b: Bitmap) : this(SkCanvas(b.sk), b.sk, b.width, b.height)
    private inline fun draw(p: Paint, block: (SkPaint) -> Unit) {
        p.shadow()?.let { s -> sk.save(); sk.translate(p.shX, p.shY); block(s); sk.restore() }
        block(p.sk()); target?.notifyPixelsChanged()
    }
    fun save(): Int = sk.save()
    fun restore() { sk.restore() }
    fun restoreToCount(n: Int) { sk.restoreToCount(n) }
    val saveCount: Int get() = sk.saveCount
    fun saveLayer(r: RectF?, p: Paint?): Int = if (r == null) sk.saveLayer(null, p?.sk()) else sk.saveLayer(r.sk, p?.sk())
    fun saveLayer(l: Float, t: Float, r: Float, b: Float, p: Paint?): Int = saveLayer(RectF(l, t, r, b), p)
    fun saveLayerAlpha(r: RectF?, a: Int): Int = saveLayer(r, Paint().apply { alpha = a })
    fun translate(x: Float, y: Float) { sk.translate(x, y) }
    fun scale(x: Float, y: Float) { sk.scale(x, y) }
    fun scale(x: Float, y: Float, px: Float, py: Float) { sk.translate(px, py); sk.scale(x, y); sk.translate(-px, -py) }
    fun rotate(d: Float) { sk.rotate(d) }
    fun rotate(d: Float, px: Float, py: Float) { sk.rotate(d, px, py) }
    fun skew(x: Float, y: Float) { sk.skew(x, y) }
    fun concat(m: Matrix?) { m?.let { sk.concat(it.sk) } }
    fun clipPath(p: Path): Boolean { sk.clipPath(p.sk, ClipMode.INTERSECT, true); return true }
    fun clipOutPath(p: Path): Boolean { sk.clipPath(p.sk, ClipMode.DIFFERENCE, true); return true }
    fun clipRect(r: RectF): Boolean { sk.clipRect(r.sk, ClipMode.INTERSECT, true); return true }
    fun clipRect(r: Rect): Boolean = clipRect(RectF(r))
    fun clipRect(l: Float, t: Float, r: Float, b: Float): Boolean = clipRect(RectF(l, t, r, b))
    fun clipRect(l: Int, t: Int, r: Int, b: Int): Boolean = clipRect(RectF(l.toFloat(), t.toFloat(), r.toFloat(), b.toFloat()))
    fun clipOutRect(r: RectF): Boolean { sk.clipRect(r.sk, ClipMode.DIFFERENCE, true); return true }
    fun drawColor(c: Int) { sk.drawPaint(SkPaint().apply { color = c }); target?.notifyPixelsChanged() }
    fun drawColor(c: Int, m: PorterDuff.Mode) { sk.drawPaint(SkPaint().apply { color = c; blendMode = m.sk }); target?.notifyPixelsChanged() }
    fun drawPaint(p: Paint) = draw(p) { sk.drawPaint(it) }
    fun drawLine(a: Float, b: Float, c: Float, d: Float, p: Paint) = draw(p) { it.mode = PaintMode.STROKE; sk.drawLine(a, b, c, d, it) }
    fun drawLines(pts: FloatArray, p: Paint) { var i = 0; while (i + 3 < pts.size) { drawLine(pts[i], pts[i + 1], pts[i + 2], pts[i + 3], p); i += 4 } }
    fun drawPoint(x: Float, y: Float, p: Paint) = draw(p) { it.mode = PaintMode.STROKE; sk.drawPoint(x, y, it) }
    fun drawRect(r: RectF, p: Paint) = draw(p) { sk.drawRect(r.sk, it) }
    fun drawRect(r: Rect, p: Paint) = drawRect(RectF(r), p)
    fun drawRect(l: Float, t: Float, r: Float, b: Float, p: Paint) = drawRect(RectF(l, t, r, b), p)
    fun drawRoundRect(r: RectF, rx: Float, ry: Float, p: Paint) { if (r.isEmpty()) return; draw(p) { sk.drawRRect(Path.rr(r, rx, ry), it) } }
    fun drawRoundRect(l: Float, t: Float, r: Float, b: Float, rx: Float, ry: Float, p: Paint) = drawRoundRect(RectF(l, t, r, b), rx, ry, p)
    fun drawCircle(x: Float, y: Float, r: Float, p: Paint) { if (r > 0) draw(p) { sk.drawCircle(x, y, r, it) } }
    fun drawOval(r: RectF, p: Paint) = draw(p) { sk.drawOval(r.sk, it) }
    fun drawOval(l: Float, t: Float, r: Float, b: Float, p: Paint) = drawOval(RectF(l, t, r, b), p)
    fun drawArc(r: RectF, start: Float, sweep: Float, center: Boolean, p: Paint) = draw(p) { val s = r.sk; sk.drawArc(s.left, s.top, s.right, s.bottom, start, sweep, center, it) }
    fun drawArc(l: Float, t: Float, r: Float, b: Float, start: Float, sweep: Float, center: Boolean, p: Paint) = drawArc(RectF(l, t, r, b), start, sweep, center, p)
    fun drawPath(path: Path, p: Paint) = draw(p) { sk.drawPath(path.sk, it) }
    fun drawText(s: String, x: Float, y: Float, p: Paint) = drawText(s, x, y, p, Text.isRtl(s))
    fun drawText(s: String, x: Float, y: Float, p: Paint, rtl: Boolean) {
        if (s.isEmpty()) return
        val g = Text.shape(p, s, rtl); if (g.parts.isEmpty()) return
        val x0 = when (p.textAlign) { Paint.Align.LEFT -> x; Paint.Align.CENTER -> x - g.width / 2; Paint.Align.RIGHT -> x - g.width }
        draw(p) { k -> g.each { b, dx -> sk.drawTextBlob(b, x0 + dx, y, k) } }
        if (p.isStrikeThruText || p.isUnderlineText) { val h = p.textSize / 18; val yy = if (p.isUnderlineText) y + p.textSize / 9 else y - p.textSize * 0.28f; drawRect(x0, yy, x0 + g.width, yy + h, Paint(p).apply { style = Paint.Style.FILL }) }
    }
    fun drawText(s: CharSequence, a: Int, b: Int, x: Float, y: Float, p: Paint) = drawText(s.subSequence(a, b).toString(), x, y, p)
    private fun sampling(p: Paint?, sw: Float, dw: Float) = if (p?.isFilterBitmap != true) (if (abs(sw - dw) < 0.01f) NEAREST else SMOOTH) else if (dw < sw * 0.6f) SHRINK else SMOOTH
    private fun picture(b: Bitmap, p: Paint?): SkPaint? = p?.sk()?.also { k -> k.mode = PaintMode.FILL; if (b.alphaOnly) { k.colorFilter = SkColorFilter.makeBlend(p.color or Color.BLACK, BlendMode.SRC_IN) } }
    fun drawBitmap(b: Bitmap, x: Float, y: Float, p: Paint?) = drawBitmap(b, null, RectF(x, y, x + b.width, y + b.height), p)
    fun drawBitmap(b: Bitmap, src: Rect?, dst: RectF, p: Paint?) {
        val s = if (src == null) SkRect.makeWH(b.width.toFloat(), b.height.toFloat()) else SkRect(src.left.toFloat(), src.top.toFloat(), src.right.toFloat(), src.bottom.toFloat())
        sk.drawImageRect(b.image(), s, dst.sk, sampling(p, s.width, dst.width()), picture(b, p), true); target?.notifyPixelsChanged()
    }
    fun drawBitmap(b: Bitmap, src: Rect?, dst: Rect, p: Paint?) = drawBitmap(b, src, RectF(dst), p)
    fun drawBitmap(b: Bitmap, m: Matrix, p: Paint?) { sk.save(); sk.concat(m.sk); sk.drawImageRect(b.image(), SkRect.makeWH(b.width.toFloat(), b.height.toFloat()), SkRect.makeWH(b.width.toFloat(), b.height.toFloat()), if (p?.isFilterBitmap == true) (if (abs(m.m[0]) < 0.6f && m.m[1] == 0f) SHRINK else SMOOTH) else SMOOTH, picture(b, p), true); sk.restore(); target?.notifyPixelsChanged() }
}

/** empties the store of shaped lines */
fun forgetText() = Text.forget()
