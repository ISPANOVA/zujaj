@file:Suppress("unused", "UNUSED_PARAMETER")
package android.text

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Text

class TextPaint(flags: Int = 0) : Paint(flags) { constructor(o: Paint) : this() { set(o) } }
abstract class Layout { enum class Alignment { ALIGN_NORMAL, ALIGN_OPPOSITE, ALIGN_CENTER } }

/** Text broken into lines at spaces, spaced like Android's own StaticLayout. */
class StaticLayout private constructor(private val b: Builder) : Layout() {
    private class Line(val s: String, val rtl: Boolean, val w: Float)
    private val p = b.p
    private val fm = p.fontMetricsInt
    private val lines = ArrayList<Line>()
    private val lineH = (fm.descent - fm.ascent)
    val lineCount get() = lines.size
    init { for (para in b.s.split('\n')) breakUp(para); if (b.max < lines.size) while (lines.size > b.max) lines.removeAt(lines.lastIndex) }
    private fun breakUp(para: String) {
        val rtl = Text.isRtl(para)
        fun add(s: String) { val t = s.trimEnd(); lines += Line(t, rtl, if (t.isEmpty()) 0f else Text.shape(p, t, rtl).width) }
        var cur = ""
        for (word in para.split(Regex("(?<= )|(?<=-)"))) {
            if (p.measureText((cur + word).trimEnd()) <= b.w || cur.isEmpty() && p.measureText(word.trimEnd()) <= b.w) { cur += word; continue }
            if (cur.isNotEmpty()) { add(cur); cur = "" }
            if (p.measureText(word.trimEnd()) <= b.w) { cur = word; continue }
            for (ch in word) { if (cur.isNotEmpty() && p.measureText(cur + ch) > b.w) { add(cur); cur = "" }; cur += ch }
        }
        add(cur)
    }
    private fun step() = kotlin.math.round(lineH * b.mult + b.add).toInt()
    val height: Int get() = if (lines.isEmpty()) 0 else step() * (lines.size - 1) + lineH
    val width get() = b.w
    fun getLineWidth(i: Int) = lines[i].w
    fun draw(c: Canvas) {
        var y = -fm.ascent.toFloat(); val old = p.textAlign; p.textAlign = Paint.Align.LEFT
        for (l in lines) {
            val start = (b.align == Alignment.ALIGN_NORMAL) != l.rtl
            val x = if (b.align == Alignment.ALIGN_CENTER) (b.w - l.w) / 2 else if (start) 0f else b.w - l.w
            c.drawText(l.s, x, y, p, l.rtl); y += step()
        }
        p.textAlign = old
    }
    class Builder private constructor(internal val s: String, internal val p: TextPaint, internal val w: Int) {
        internal var align = Alignment.ALIGN_NORMAL; internal var add = 0f; internal var mult = 1f; internal var max = Int.MAX_VALUE
        fun setAlignment(a: Alignment) = apply { align = a }
        fun setLineSpacing(a: Float, m: Float) = apply { add = a; mult = m }
        fun setIncludePad(v: Boolean) = this
        fun setMaxLines(n: Int) = apply { max = n }
        fun build() = StaticLayout(this)
        companion object { fun obtain(s: CharSequence, a: Int, e: Int, p: TextPaint, w: Int) = Builder(s.subSequence(a, e).toString(), p, w) }
    }
}
