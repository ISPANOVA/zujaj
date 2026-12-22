package com.smrh.zujaj.render

import android.graphics.*
import com.smrh.zujaj.data.Calendars
import com.smrh.zujaj.data.MatchRepo
import com.smrh.zujaj.data.PrayerRepo
import com.smrh.zujaj.render.RenderCtx.Companion.withAlpha
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.*

/**
 * The December 2026 widgets: couples, day streaks, football, living dhikr and the second living-weather set.
 * Every design reads its colours, sizes and background from the editor like the rest of the catalogue.
 */

// ================================================================================================ shared bits
private fun al(r: RenderCtx) = if (r.ar) Paint.Align.RIGHT else Paint.Align.LEFT
private fun sx(r: RenderCtx, l: Float, rt: Float) = if (r.ar) rt else l

private fun heartPath(cx: Float, cy: Float, s: Float): Path = Path().apply {
    // s = half width
    moveTo(cx, cy + s * 0.95f)
    cubicTo(cx - s * 1.25f, cy + s * 0.1f, cx - s * 1.05f, cy - s * 1.05f, cx, cy - s * 0.42f)
    cubicTo(cx + s * 1.05f, cy - s * 1.05f, cx + s * 1.25f, cy + s * 0.1f, cx, cy + s * 0.95f)
    close()
}

private fun photoIn(r: RenderCtx, i: Int): Bitmap? = r.cfg.photos.getOrNull(i)?.let { AppIcons.loadFile(it, 700) }

/** A round (or any path) photo; with no photo, a soft placeholder with a person glyph. */
private fun photoClip(r: RenderCtx, i: Int, clip: Path, bounds: RectF, ring: Int = 0) {
    val b = photoIn(r, i)
    val c = r.canvas
    c.save(); c.clipPath(clip)
    if (b != null) {
        val sc = max(bounds.width() / b.width, bounds.height() / b.height)
        val w = b.width * sc; val h = b.height * sc
        c.drawBitmap(b, null, RectF(bounds.centerX() - w / 2, bounds.centerY() - h / 2, bounds.centerX() + w / 2, bounds.centerY() + h / 2), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    } else {
        c.drawRect(bounds, Paint().apply { shader = LinearGradient(0f, bounds.top, 0f, bounds.bottom, withAlpha(r.accent, 120), withAlpha(r.accent, 40), Shader.TileMode.CLAMP) })
        Glyphs.person(c, bounds.centerX(), bounds.centerY(), min(bounds.width(), bounds.height()) * 0.42f, withAlpha(r.c1, 170))
    }
    c.restore()
    if (ring != 0) c.drawPath(clip, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f * r.u; color = ring })
    if (b == null) r.hit(bounds, HitAction.Cmd("edit"))
}

private fun avatar(r: RenderCtx, i: Int, cx: Float, cy: Float, rad: Float, ring: Int = r.c1) =
    photoClip(r, i, Path().apply { addCircle(cx, cy, rad, Path.Direction.CW) }, RectF(cx - rad, cy - rad, cx + rad, cy + rad), ring)

private fun pill(r: RenderCtx, cx: Float, cy: Float, label: String, size: Float, fg: Int, bg: Int, font: F = r.sansBold) {
    val w = r.measure(label, size, font) + size * 1.4f
    r.canvas.drawRoundRect(RectF(cx - w / 2, cy - size * 0.95f, cx + w / 2, cy + size * 0.95f), size, size, r.fillPaint(bg))
    r.text(label, cx, cy, size, fg, font, Paint.Align.CENTER)
}

// ================================================================================================ COUPLE
object CoupleR {
    /** "Menna & Samir" → the two names (either may be blank). */
    private fun names(r: RenderCtx): Pair<String, String> {
        val t = r.cfg.title.trim()
        val parts = t.split("&", "|", "+", "و ", " و", "❤", ",").map { it.trim() }.filter { it.isNotEmpty() }
        return (parts.getOrNull(0) ?: "") to (parts.getOrNull(1) ?: "")
    }
    private fun start(r: RenderCtx): LocalDate? = r.cfg.targetMillis.takeIf { it > 0 }?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }
    private fun startOr(r: RenderCtx): LocalDate = start(r) ?: r.today.minusDays(412)
    fun days(r: RenderCtx) = ChronoUnit.DAYS.between(startOr(r), r.today).coerceAtLeast(0)

    /** years, months, days together */
    private fun ymd(r: RenderCtx): Triple<Int, Int, Int> {
        val p = java.time.Period.between(startOr(r), r.today)
        return Triple(p.years.coerceAtLeast(0), p.months.coerceAtLeast(0), p.days.coerceAtLeast(0))
    }

    /** The next occasion: the next anniversary, the next month-mark, or the next round 100 days, whichever is first. */
    private fun next(r: RenderCtx): Pair<String, Long> {
        val s = startOr(r); val t = r.today
        val yrs = ChronoUnit.YEARS.between(s, t) + 1
        val anniv = s.plusYears(yrs)
        val mons = ChronoUnit.MONTHS.between(s, t) + 1
        val month = s.plusMonths(mons)
        val d = days(r); val hund = s.plusDays((d / 100 + 1) * 100)
        val opts = listOf(
            r.t("${yrs.ordinal()} anniversary", "عيدكم الـ${r.n(yrs.toInt())}") to anniv,
            r.t("${mons} months together", "${r.n(mons.toInt())} شهر مع بعض") to month,
            r.t("${(d / 100 + 1) * 100} days", "${r.n(((d / 100 + 1) * 100).toInt())} يوم") to hund,
        )
        val (label, date) = opts.minByOrNull { it.second }!!
        return label to ChronoUnit.DAYS.between(t, date)
    }
    private fun Long.ordinal(): String = "$this" + when { this % 100 in 11..13 -> "th"; this % 10 == 1L -> "st"; this % 10 == 2L -> "nd"; this % 10 == 3L -> "rd"; else -> "th" }
    private fun inDays(r: RenderCtx, n: Long) = when { n == 0L -> r.t("today 🎉", "النهارده 🎉"); n == 1L -> r.t("tomorrow", "بكرة"); else -> r.t("in ${n} days", "بعد ${r.n(n.toInt())} يوم") }
    private fun together(r: RenderCtx) = r.t("days together", "يوم مع بعض")
    private fun nameLine(r: RenderCtx): String { val (a, b) = names(r); return if (a.isBlank() && b.isBlank()) r.t("You & Me", "أنا وإنت") else "$a ♥ $b" }
    private fun setHint(r: RenderCtx, x: Float, y: Float, al: Paint.Align) {
        if (start(r) == null && r.preview.not()) r.text(r.t("Tap to set your date", "اضغط وحدد تاريخكم"), x, y, 8.5f * r.u, r.accent, r.sansBold, al)
    }

    fun wide(r: RenderCtx) {
        val p = r.pad; val cy = r.h * 0.42f; val rad = min(r.h * 0.27f, r.w * 0.11f)
        val ax = p + rad + 6 * r.u; val bx = r.w - p - rad - 6 * r.u
        avatar(r, 0, ax, cy, rad); avatar(r, 1, bx, cy, rad)
        r.canvas.drawPath(heartPath(r.w / 2, r.h * 0.2f, 8 * r.u), r.fillPaint(r.accent))
        r.textTight(r.n(days(r).toString()), r.w / 2, cy + r.h * 0.02f, r.h * 0.3f * r.s1, r.c1, r.sansBold, maxW = bx - ax - 2 * rad - 10 * r.u)
        r.text(together(r), r.w / 2, r.h * 0.66f, 9.5f * r.u * r.s2, r.c2, r.sansBold, Paint.Align.CENTER, maxW = bx - ax - 2 * rad)
        val (lab, n) = next(r)
        r.text(nameLine(r), ax, r.h * 0.88f, 9 * r.u * r.s2, r.c1, r.sansBold, Paint.Align.LEFT, maxW = r.w * 0.42f)
        r.text("$lab · ${inDays(r, n)}", bx + rad, r.h * 0.88f, 9 * r.u * r.s2, r.accent, r.sansBold, Paint.Align.RIGHT, maxW = r.w * 0.5f)
        setHint(r, r.w / 2, r.h * 0.78f, Paint.Align.CENTER)
    }

    fun small(r: RenderCtx) {
        val cx = r.w / 2; val s = min(r.w, r.h) * 0.36f
        val hp = heartPath(cx, r.h * 0.46f, s)
        r.canvas.drawPath(hp, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, r.h * 0.1f, 0f, r.h * 0.9f, r.accent, withAlpha(r.accent, 150), Shader.TileMode.CLAMP) })
        r.textTight(r.n(days(r).toString()), cx, r.h * 0.42f, s * 0.62f * r.s1, Color.WHITE, r.sansBold, maxW = s * 1.4f)
        r.text(r.t("days", "يوم"), cx, r.h * 0.6f, 9 * r.u * r.s2, withAlpha(Color.WHITE, 220), r.sansBold, Paint.Align.CENTER)
        val ar = 13 * r.u
        avatar(r, 0, cx - ar * 0.75f, r.h - r.pad - ar * 0.6f, ar); avatar(r, 1, cx + ar * 0.75f, r.h - r.pad - ar * 0.6f, ar)
    }

    fun heart(r: RenderCtx) {
        val cx = r.w / 2; val s = min(r.w, r.h) * 0.42f; val cy = r.h * 0.47f
        val hp = heartPath(cx, cy, s)
        val bounds = RectF(cx - s * 1.3f, cy - s * 1.1f, cx + s * 1.3f, cy + s)
        val left = Path(hp).apply { op(Path().apply { addRect(0f, 0f, cx, r.h, Path.Direction.CW) }, Path.Op.INTERSECT) }
        val right = Path(hp).apply { op(Path().apply { addRect(cx, 0f, r.w, r.h, Path.Direction.CW) }, Path.Op.INTERSECT) }
        photoClip(r, 0, left, RectF(bounds.left, bounds.top, cx, bounds.bottom))
        photoClip(r, 1, right, RectF(cx, bounds.top, bounds.right, bounds.bottom))
        r.canvas.drawPath(hp, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f * r.u; color = r.c1 })
        r.canvas.drawLine(cx, cy - s * 0.42f, cx, cy + s * 0.95f, Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2f * r.u; color = r.c1 })
        pill(r, cx, r.h - r.pad - 6 * r.u, r.n(days(r).toString()) + " " + r.t("days ♥", "يوم ♥"), 9.5f * r.u * r.s2, Color.BLACK, r.c1)
    }

    fun banner(r: RenderCtx) {
        val rad = r.h * 0.3f; val cy = r.h / 2
        val x0 = if (r.ar) r.w - r.pad - rad else r.pad + rad
        avatar(r, 0, x0, cy, rad); avatar(r, 1, x0 + (if (r.ar) -1 else 1) * rad * 1.35f, cy, rad)
        val tx = if (r.ar) x0 - rad * 2.6f else x0 + rad * 2.6f
        r.text(r.n(days(r).toString()) + " " + together(r) + " ♥", tx, cy - r.h * 0.13f, 13 * r.u * r.s1, r.c1, r.sansBold, al(r), maxW = r.w * 0.6f)
        val (lab, n) = next(r)
        r.text("$lab · ${inDays(r, n)}", tx, cy + r.h * 0.2f, 9 * r.u * r.s2, r.accent, r.sansBold, al(r), maxW = r.w * 0.6f)
    }

    fun large(r: RenderCtx) {
        val p = r.pad; val ph = r.h * 0.5f; val gap = 6 * r.u
        val wHalf = (r.w - 2 * p - gap) / 2
        for (i in 0..1) {
            val rc = RectF(p + i * (wHalf + gap), p, p + i * (wHalf + gap) + wHalf, p + ph)
            photoClip(r, i, Path().apply { addRoundRect(rc, 16 * r.u, 16 * r.u, Path.Direction.CW) }, rc)
        }
        r.canvas.drawCircle(r.w / 2, p + ph / 2, 15 * r.u, r.fillPaint(r.cfg.bgColor))
        r.canvas.drawPath(heartPath(r.w / 2, p + ph / 2, 8.5f * r.u), r.fillPaint(r.accent))
        val (y, m, d) = ymd(r)
        val cells = listOf(y to r.t("years", "سنة"), m to r.t("months", "شهر"), d to r.t("days", "يوم")).let { if (r.ar) it.reversed() else it }
        val top = p + ph + 10 * r.u; val cw = (r.w - 2 * p) / 3
        cells.forEachIndexed { i, (v, l) ->
            val cx = p + cw * (i + 0.5f)
            r.textTight(r.n(v), cx, top + 18 * r.u, 26 * r.u * r.s1, r.c1, r.sansBold, maxW = cw - 6 * r.u)
            r.text(l, cx, top + 40 * r.u, 9 * r.u * r.s2, r.c2, r.sansBold, Paint.Align.CENTER)
        }
        val (lab, n) = next(r)
        r.text(nameLine(r) + "  ·  " + r.n(days(r).toString()) + " " + together(r), r.w / 2, r.h - p - 22 * r.u, 10 * r.u * r.s2, r.c1, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * p)
        r.text("$lab · ${inDays(r, n)}", r.w / 2, r.h - p - 6 * r.u, 9.5f * r.u * r.s2, r.accent, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * p)
    }

    fun count(r: RenderCtx) {
        val p = r.pad
        val (y, m, d) = ymd(r)
        val ar0 = 11 * r.u
        val ax = if (r.ar) p + ar0 else r.w - p - ar0
        avatar(r, 1, ax, p + 8 * r.u, ar0); avatar(r, 0, ax + (if (r.ar) 1 else -1) * ar0 * 1.5f, p + 8 * r.u, ar0)
        r.text(nameLine(r), sx(r, p, r.w - p), p + 8 * r.u, 10 * r.u * r.s2, r.accent, r.sansBold, al(r), maxW = r.w - 2 * p - 50 * r.u)
        val cells = listOf(y to r.t("Years", "سنين"), m to r.t("Months", "شهور"), d to r.t("Days", "أيام")).let { if (r.ar) it.reversed() else it }
        val cw = (r.w - 2 * p - 12 * r.u) / 3; val top = r.h * 0.3f; val bh = r.h * 0.5f
        cells.forEachIndexed { i, (v, l) ->
            val rc = RectF(p + i * (cw + 6 * r.u), top, p + i * (cw + 6 * r.u) + cw, top + bh)
            r.canvas.drawRoundRect(rc, 14 * r.u, 14 * r.u, r.fillPaint(withAlpha(r.c1, 22)))
            r.textTight(r.n(v), rc.centerX(), rc.top + bh * 0.42f, bh * 0.42f * r.s1, r.c1, r.sansBold, maxW = cw - 8 * r.u)
            r.text(l, rc.centerX(), rc.top + bh * 0.8f, 9 * r.u * r.s2, r.c2, r.sansBold, Paint.Align.CENTER)
        }
        setHint(r, r.w / 2, r.h - p, Paint.Align.CENTER)
    }

    fun polaroid(r: RenderCtx) {
        val c = r.canvas; val pw = min(r.w * 0.34f, r.h * 0.62f); val ph = pw * 1.18f; val cy = r.h * 0.46f
        for (i in 0..1) {
            val cx = r.w / 2 + (if (i == 0) -1 else 1) * pw * 0.42f
            c.save(); c.rotate(if (i == 0) -7f else 6f, cx, cy)
            val card = RectF(cx - pw / 2, cy - ph / 2, cx + pw / 2, cy + ph / 2)
            c.drawRoundRect(card, 4 * r.u, 4 * r.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; setShadowLayer(8 * r.u, 0f, 3 * r.u, 0x55000000) })
            val img = RectF(card.left + pw * 0.07f, card.top + pw * 0.07f, card.right - pw * 0.07f, card.top + pw * 0.93f)
            photoClip(r, i, Path().apply { addRect(img, Path.Direction.CW) }, img)
            c.restore()
        }
        c.drawPath(heartPath(r.w / 2, cy - ph * 0.1f, 10 * r.u), r.fillPaint(r.accent))
        r.text(r.n(days(r).toString()) + " " + together(r), r.w / 2, r.h - r.pad - 4 * r.u, 11 * r.u * r.s1, r.c1, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * r.pad)
    }

    fun tall(r: RenderCtx) {
        val p = r.pad; val rad = min(r.w * 0.3f, r.h * 0.13f)
        avatar(r, 0, r.w / 2, p + rad + 4 * r.u, rad)
        r.canvas.drawPath(heartPath(r.w / 2, p + rad * 2 + 18 * r.u, 9 * r.u), r.fillPaint(r.accent))
        avatar(r, 1, r.w / 2, p + rad * 3 + 32 * r.u, rad)
        val y0 = p + rad * 4 + 48 * r.u
        r.textTight(r.n(days(r).toString()), r.w / 2, y0 + 16 * r.u, 34 * r.u * r.s1, r.c1, r.sansBold, maxW = r.w - 2 * p)
        r.text(together(r), r.w / 2, y0 + 40 * r.u, 9.5f * r.u * r.s2, r.c2, r.sansBold, Paint.Align.CENTER)
        val (lab, n) = next(r)
        r.text(lab, r.w / 2, r.h - p - 22 * r.u, 9.5f * r.u * r.s2, r.accent, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * p)
        r.text(inDays(r, n), r.w / 2, r.h - p - 6 * r.u, 9.5f * r.u * r.s2, r.c1, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * p)
    }

    fun ring(r: RenderCtx) {
        val cx = r.w / 2; val cy = r.h * 0.46f; val rad = min(r.w, r.h) * 0.36f
        val s = startOr(r); val yrs = ChronoUnit.YEARS.between(s, r.today)
        val from = s.plusYears(yrs); val to = s.plusYears(yrs + 1)
        val f = ChronoUnit.DAYS.between(from, r.today).toFloat() / ChronoUnit.DAYS.between(from, to).coerceAtLeast(1)
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 7 * r.u; strokeCap = Paint.Cap.ROUND; color = withAlpha(r.c1, 34) }
        val oval = RectF(cx - rad, cy - rad, cx + rad, cy + rad)
        r.canvas.drawArc(oval, -90f, 360f, false, st)
        r.canvas.drawArc(oval, -90f, 360f * f, false, st.apply { color = r.accent })
        val ir = rad - 12 * r.u
        avatar(r, 0, cx - ir * 0.38f, cy - ir * 0.25f, ir * 0.38f); avatar(r, 1, cx + ir * 0.38f, cy - ir * 0.25f, ir * 0.38f)
        r.textTight(r.n(days(r).toString()), cx, cy + ir * 0.42f, ir * 0.36f * r.s1, r.c1, r.sansBold, maxW = ir * 1.5f)
        val left = ChronoUnit.DAYS.between(r.today, to)
        r.text(r.t("anniversary ", "عيدكم ") + inDays(r, left), cx, r.h - r.pad + 2 * r.u, 8.5f * r.u * r.s2, r.c2, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * r.pad)
    }

    fun minimal(r: RenderCtx) {
        val (a, b) = names(r)
        // the two photos, small, in the corners
        val ar0 = min(r.h * 0.16f, 22 * r.u)
        avatar(r, 0, r.pad + ar0 + 2 * r.u, r.pad + ar0 + 2 * r.u, ar0); avatar(r, 1, r.w - r.pad - ar0 - 2 * r.u, r.pad + ar0 + 2 * r.u, ar0)
        val font = if (r.ar) F.RUQAA else F.PLAYFAIR
        r.textTight(if (a.isBlank() && b.isBlank()) r.t("You & Me", "أنا وإنت") else "$a  &  $b", r.w / 2, r.h * 0.3f, r.h * 0.2f * r.s1, r.c1, font, maxW = r.w - 2 * r.pad, maxH = r.h * 0.3f)
        r.text(r.t("since ", "من ") + Calendars.monthName(startOr(r).monthValue, r.ar) + " " + r.n(startOr(r).year), r.w / 2, r.h * 0.56f, 9.5f * r.u * r.s2, r.c2, r.sans, Paint.Align.CENTER)
        pill(r, r.w / 2, r.h * 0.8f, "♥ " + r.n(days(r).toString()) + " " + together(r), 10 * r.u * r.s2, r.cfg.bgColor, r.accent)
    }
}

// ================================================================================================ STREAK
object StreakR {
    private fun done(r: RenderCtx, d: LocalDate) = d.toEpochDay() in r.cfg.days
    fun streak(r: RenderCtx): Int {
        var d = r.today
        if (!done(r, d)) d = d.minusDays(1)
        var n = 0
        while (done(r, d) && n < 5000) { n++; d = d.minusDays(1) }
        return n
    }
    private fun best(r: RenderCtx): Int {
        val s = r.cfg.days.toSortedSet(); var best = 0; var run = 0; var prev = Long.MIN_VALUE
        for (d in s) { run = if (d == prev + 1) run + 1 else 1; best = max(best, run); prev = d }
        return best
    }
    private fun title(r: RenderCtx) = r.cfg.title.ifBlank {
        when (r.cfg.variant) { 1 -> r.t("Quran", "ورد القرآن"); 2 -> r.t("Workout", "التمرين"); 3 -> r.t("Water", "شرب المية"); 4 -> r.t("Walk", "المشي"); 5 -> r.t("Reading", "القراءة"); else -> r.t("My streak", "تحدّي الأيام") }
    }
    private fun toggle(r: RenderCtx, rc: RectF, d: LocalDate = r.today) = r.hit(rc, HitAction.Cmd("habit", d.toEpochDay().toString()))

    /** flame, tinted by how long the streak is */
    fun flame(r: RenderCtx, cx: Float, cy: Float, s: Float, on: Boolean) {
        val p = Path().apply {
            moveTo(cx, cy - s)
            cubicTo(cx + s * 0.25f, cy - s * 0.55f, cx + s * 0.75f, cy - s * 0.3f, cx + s * 0.62f, cy + s * 0.25f)
            cubicTo(cx + s * 0.55f, cy + s * 0.75f, cx + s * 0.2f, cy + s, cx, cy + s)
            cubicTo(cx - s * 0.2f, cy + s, cx - s * 0.6f, cy + s * 0.75f, cx - s * 0.62f, cy + s * 0.25f)
            cubicTo(cx - s * 0.7f, cy - s * 0.2f, cx - s * 0.3f, cy - s * 0.35f, cx, cy - s)
            close()
        }
        val a = if (on) 255 else 70
        r.canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, cy - s, 0f, cy + s, Color.argb(a, 255, 214, 74), Color.argb(a, 255, 84, 36), Shader.TileMode.CLAMP) })
        val inner = Path().apply {
            moveTo(cx, cy - s * 0.15f)
            cubicTo(cx + s * 0.35f, cy + s * 0.2f, cx + s * 0.3f, cy + s * 0.85f, cx, cy + s * 0.85f)
            cubicTo(cx - s * 0.3f, cy + s * 0.85f, cx - s * 0.35f, cy + s * 0.2f, cx, cy - s * 0.15f)
            close()
        }
        r.canvas.drawPath(inner, r.fillPaint(Color.argb(a * 3 / 4, 255, 240, 180)))
    }

    private fun check(r: RenderCtx, cx: Float, cy: Float, rad: Float, on: Boolean) {
        r.canvas.drawCircle(cx, cy, rad, r.fillPaint(if (on) r.accent else withAlpha(r.c1, 26)))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = rad * 0.22f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; color = if (on) Color.WHITE else withAlpha(r.c1, 120) }
        r.canvas.drawPath(Path().apply { moveTo(cx - rad * 0.42f, cy); lineTo(cx - rad * 0.1f, cy + rad * 0.32f); lineTo(cx + rad * 0.45f, cy - rad * 0.3f) }, p)
    }

    fun small(r: RenderCtx) {
        val n = streak(r); val on = done(r, r.today); val cx = r.w / 2
        r.text(title(r), cx, r.pad + 8 * r.u, 10 * r.u * r.s2, r.c2, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * r.pad)
        flame(r, cx, r.h * 0.45f, r.h * 0.2f, on)
        r.textTight(r.n(n), cx, r.h * 0.5f, r.h * 0.16f * r.s1, Color.WHITE, r.sansBold)
        val lbl = if (on) r.t("Done today ✓", "خلّصت النهارده ✓") else r.t("Tap when done", "اضغط لما تخلّص")
        r.text(lbl, cx, r.h - r.pad - 6 * r.u, 9 * r.u * r.s2, if (on) r.accent else r.c2, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * r.pad)
        toggle(r, RectF(0f, 0f, r.w, r.h))
    }

    fun week(r: RenderCtx) {
        val p = r.pad; val n = streak(r)
        val fx = sx(r, p + 18 * r.u, r.w - p - 18 * r.u)
        flame(r, fx, r.h * 0.3f, 17 * r.u, done(r, r.today))
        val tx = if (r.ar) fx - 26 * r.u else fx + 26 * r.u
        r.text(r.n(n) + " " + r.t(if (n == 1) "day" else "days", "يوم"), tx, r.h * 0.24f, 18 * r.u * r.s1, r.c1, r.sansBold, al(r))
        r.text(title(r) + " · " + r.t("best ", "أحسن ") + r.n(best(r)), tx, r.h * 0.4f, 9 * r.u * r.s2, r.c2, r.sansBold, al(r), maxW = r.w * 0.6f)
        val cw = (r.w - 2 * p) / 7; val cy = r.h * 0.74f; val rad = min(cw * 0.36f, r.h * 0.13f)
        for (i in 0..6) {
            val d = r.today.minusDays((6 - i).toLong())
            val k = if (r.ar) 6 - i else i
            val cx = p + cw * (k + 0.5f)
            check(r, cx, cy, rad, done(r, d))
            r.text(Calendars.dayName(d, r.ar).take(if (r.ar) 3 else 2), cx, cy + rad + 9 * r.u, 8 * r.u, if (d == r.today) r.accent else r.c2, r.sansBold, Paint.Align.CENTER)
            toggle(r, RectF(cx - cw / 2, cy - rad - 4 * r.u, cx + cw / 2, r.h), d)
        }
        toggle(r, RectF(0f, 0f, r.w, cy - rad - 4 * r.u))
    }

    fun ring(r: RenderCtx) {
        val n = streak(r); val goal = r.cfg.goal.coerceAtLeast(1); val cx = r.w / 2; val cy = r.h * 0.48f; val rad = min(r.w, r.h) * 0.34f
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 9 * r.u; strokeCap = Paint.Cap.ROUND; color = withAlpha(r.c1, 30) }
        val o = RectF(cx - rad, cy - rad, cx + rad, cy + rad)
        r.canvas.drawArc(o, 0f, 360f, false, st)
        st.shader = SweepGradient(cx, cy, intArrayOf(0xFFFFB347.toInt(), 0xFFFF5A2E.toInt(), 0xFFFFB347.toInt()), null)
        r.canvas.drawArc(o, -90f, 360f * (n.toFloat() / goal).coerceAtMost(1f), false, st)
        r.textTight(r.n(n), cx, cy - 2 * r.u, rad * 0.62f * r.s1, r.c1, r.sansBold, maxW = rad * 1.4f)
        r.text(r.t("of ", "من ") + r.n(goal), cx, cy + rad * 0.45f, 8.5f * r.u * r.s2, r.c2, r.sansBold, Paint.Align.CENTER)
        flame(r, cx, cy - rad - 1 * r.u, 9 * r.u, done(r, r.today))
        r.text(title(r), cx, r.h - r.pad + 1 * r.u, 9 * r.u * r.s2, r.c2, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * r.pad)
        toggle(r, RectF(0f, 0f, r.w, r.h))
    }

    fun banner(r: RenderCtx) {
        val p = r.pad; val n = streak(r); val on = done(r, r.today)
        val fx = sx(r, p + 16 * r.u, r.w - p - 16 * r.u)
        flame(r, fx, r.h / 2, r.h * 0.3f, on)
        val tx = if (r.ar) fx - 26 * r.u else fx + 26 * r.u
        r.text(title(r), tx, r.h * 0.34f, 10 * r.u * r.s2, r.c2, r.sansBold, al(r), maxW = r.w * 0.5f)
        r.text(r.n(n) + " " + r.t("days in a row", "يوم ورا بعض"), tx, r.h * 0.66f, 14 * r.u * r.s1, r.c1, r.sansBold, al(r), maxW = r.w * 0.55f)
        val bx = sx(r, r.w - p - r.h * 0.3f, p + r.h * 0.3f)
        check(r, bx, r.h / 2, r.h * 0.28f, on)
        toggle(r, RectF(0f, 0f, r.w, r.h))
    }

    fun heat(r: RenderCtx) {
        val p = r.pad; val weeks = 16
        r.text(title(r), sx(r, p, r.w - p), p + 8 * r.u, 11 * r.u * r.s2, r.c1, r.sansBold, al(r), maxW = r.w * 0.5f)
        val n = streak(r)
        flame(r, sx(r, r.w - p - 44 * r.u, p + 44 * r.u), p + 8 * r.u, 8 * r.u, done(r, r.today))
        r.text(r.n(n), sx(r, r.w - p - 30 * r.u, p + 30 * r.u), p + 8 * r.u, 12 * r.u, r.c1, r.sansBold, al(r))
        val top = p + 26 * r.u; val bottom = r.h - p - 30 * r.u
        val cell = min((r.w - 2 * p) / weeks, (bottom - top) / 7); val gap = cell * 0.16f
        val startDay = r.today.minusDays((weeks * 7 - 1).toLong() - (6 - (r.today.dayOfWeek.value % 7)))
        val ox = (r.w - cell * weeks) / 2
        for (i in 0 until weeks * 7) {
            val d = startDay.plusDays(i.toLong()); if (d.isAfter(r.today)) break
            val col = i / 7; val row = i % 7
            val x = if (r.ar) ox + (weeks - 1 - col) * cell else ox + col * cell; val y = top + row * cell
            val on = done(r, d)
            r.canvas.drawRoundRect(RectF(x + gap / 2, y + gap / 2, x + cell - gap / 2, y + cell - gap / 2), cell * 0.25f, cell * 0.25f, r.fillPaint(if (on) r.accent else withAlpha(r.c1, 20)))
        }
        val total = r.cfg.days.size
        r.text(r.t("Total ", "المجموع ") + r.n(total) + "   ·   " + r.t("Best ", "أحسن سلسلة ") + r.n(best(r)), r.w / 2, r.h - p - 18 * r.u, 9.5f * r.u * r.s2, r.c2, r.sansBold, Paint.Align.CENTER)
        val on = done(r, r.today)
        pill(r, r.w / 2, r.h - p - 2 * r.u, if (on) r.t("Done today ✓", "خلّصت النهارده ✓") else r.t("Tap to mark today", "اضغط وعلّم النهارده"), 9 * r.u, if (on) Color.WHITE else r.c1, if (on) r.accent else withAlpha(r.c1, 26))
        toggle(r, RectF(0f, 0f, r.w, r.h))
    }

    fun month(r: RenderCtx) {
        val p = r.pad; val d0 = r.today.withDayOfMonth(1)
        val lead = d0.dayOfWeek.value % 7 // Sunday first
        val cols = 7; val rows = ((lead + d0.lengthOfMonth() + 6) / 7)
        val lw = r.w * 0.34f
        val lx = sx(r, p, r.w - p)
        r.text(title(r), lx, r.h * 0.22f, 11 * r.u * r.s2, r.c2, r.sansBold, al(r), maxW = lw)
        flame(r, sx(r, p + 12 * r.u, r.w - p - 12 * r.u), r.h * 0.52f, 13 * r.u, done(r, r.today))
        r.text(r.n(streak(r)), sx(r, p + 30 * r.u, r.w - p - 30 * r.u), r.h * 0.52f, 22 * r.u * r.s1, r.c1, r.sansBold, al(r))
        r.text(Calendars.monthName(r.today.monthValue, r.ar), lx, r.h * 0.82f, 9 * r.u, r.accent, r.sansBold, al(r))
        val gx0 = if (r.ar) p else p + lw; val gw = r.w - 2 * p - lw
        val cw = gw / cols; val ch = (r.h - 2 * p) / rows; val rad = min(cw, ch) * 0.36f
        for (day in 1..d0.lengthOfMonth()) {
            val i = lead + day - 1; val c = i % 7; val row = i / 7
            val k = if (r.ar) 6 - c else c
            val cx = gx0 + cw * (k + 0.5f); val cy = p + ch * (row + 0.5f)
            val d = d0.withDayOfMonth(day); val on = done(r, d); val future = d.isAfter(r.today)
            r.canvas.drawCircle(cx, cy, rad, r.fillPaint(if (on) r.accent else withAlpha(r.c1, if (future) 8 else 22)))
            r.text(r.n(day), cx, cy, rad * 0.9f, if (on) Color.WHITE else if (d == r.today) r.accent else withAlpha(r.c1, if (future) 90 else 200), r.sansBold, Paint.Align.CENTER)
            if (!future) toggle(r, RectF(cx - cw / 2, cy - ch / 2, cx + cw / 2, cy + ch / 2), d)
        }
    }

    fun tall(r: RenderCtx) {
        val p = r.pad; val n = streak(r); val cx = r.w / 2
        r.text(title(r), cx, p + 10 * r.u, 11 * r.u * r.s2, r.c2, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * p)
        flame(r, cx, r.h * 0.28f, r.w * 0.24f, done(r, r.today))
        r.textTight(r.n(n), cx, r.h * 0.31f, r.w * 0.2f * r.s1, Color.WHITE, r.sansBold)
        val top = r.h * 0.5f; val rowH = (r.h - top - p - 20 * r.u) / 7
        for (i in 0..6) {
            val d = r.today.minusDays(i.toLong()); val cy = top + rowH * (i + 0.5f)
            r.text(if (i == 0) r.t("Today", "النهارده") else Calendars.dayName(d, r.ar), sx(r, p, r.w - p), cy, 9.5f * r.u, if (i == 0) r.accent else r.c2, r.sansBold, al(r))
            check(r, sx(r, r.w - p - rowH * 0.36f, p + rowH * 0.36f), cy, rowH * 0.34f, done(r, d))
            toggle(r, RectF(0f, cy - rowH / 2, r.w, cy + rowH / 2), d)
        }
        r.text(r.t("Best ", "أحسن ") + r.n(best(r)), cx, r.h - p - 4 * r.u, 9 * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
    }
}

// ================================================================================================ FOOTBALL
object MatchR {
    fun data(r: RenderCtx): MatchRepo.Data {
        val t = MatchRepo.teamOf(r.cfg)
        // the gallery (no team picked yet): Barcelona with Real Madrid beside it
        if (r.preview && r.cfg.text.isBlank()) return MatchRepo.sample(MatchRepo.favourite)
        if (!r.preview && MatchRepo.stale(t)) MatchRepo.kick(r.context)
        return MatchRepo.data(t)
    }

    fun crest(r: RenderCtx, s: MatchRepo.Side, cx: Float, cy: Float, rad: Float) {
        // the club's own badge (downloaded once, then kept on the phone), drawn as it is
        val known = if (s.name.isBlank()) null else MatchRepo.teams.firstOrNull { s.name.equals(it.en, true) || s.name.contains(it.en, true) || it.en.contains(s.name, true) }
        val b = MatchRepo.logo(r.context, s.logo) ?: known?.let { MatchRepo.logo(r.context, it.badge) }
        if (b == null && s.logo.isNotBlank()) MatchRepo.want(r.context, s.logo)
        if (b != null) {
            val k = rad * 1.05f
            val sc = min(2 * k / b.width, 2 * k / b.height)
            val w = b.width * sc; val h = b.height * sc
            r.canvas.drawBitmap(b, null, RectF(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            return
        }
        val team = MatchRepo.teams.firstOrNull { s.name.contains(it.en, true) || it.en.contains(s.name, true) }
        val col = team?.color ?: (0xFF000000.toInt() or (s.name.hashCode() and 0x7F7F7F) + 0x303030)
        r.canvas.drawCircle(cx, cy, rad, r.fillPaint(col))
        val lum = Color.red(col) * 0.3 + Color.green(col) * 0.59 + Color.blue(col) * 0.11
        val ini = s.name.split(' ').filter { it.isNotBlank() && it.first().isLetter() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
        r.text(ini, cx, cy, rad * 0.78f, if (lum > 150) Color.BLACK else Color.WHITE, F.SANS_BOLD, Paint.Align.CENTER)
    }

    fun nm(r: RenderCtx, s: MatchRepo.Side) = MatchRepo.name(s.name, r.ar)
    fun kickoff(r: RenderCtx, m: MatchRepo.Match): String {
        val z = Instant.ofEpochMilli(m.time).atZone(ZoneId.systemDefault())
        val d = ChronoUnit.DAYS.between(r.today, z.toLocalDate())
        val day = when (d) { 0L -> r.t("Today", "النهارده"); 1L -> r.t("Tomorrow", "بكرة"); else -> Calendars.dayName(z.toLocalDate(), r.ar) + " " + r.n(z.dayOfMonth) }
        val tm = java.text.SimpleDateFormat(if (r.cfg.hour24) "HH:mm" else "h:mm", java.util.Locale.US).format(java.util.Date(m.time))
        return "$day · ${r.n(tm)}"
    }
    private fun center(r: RenderCtx, m: MatchRepo.Match): Pair<String, String> = when {
        m.live -> "${r.n(m.home.score)} - ${r.n(m.away.score)}" to (r.t("LIVE ", "مباشر ") + r.n(m.clock))
        m.done -> "${r.n(m.home.score)} - ${r.n(m.away.score)}" to r.t("Full time", "انتهت")
        else -> r.n(java.text.SimpleDateFormat(if (r.cfg.hour24) "HH:mm" else "h:mm", java.util.Locale.US).format(java.util.Date(m.time))) to kickoff(r, m).substringBefore(" · ")
    }
    private fun liveDot(r: RenderCtx, x: Float, y: Float) = r.canvas.drawCircle(x, y, 3.5f * r.u, r.fillPaint(0xFFFF3B30.toInt()))
    private fun empty(r: RenderCtx) { r.text(r.t("No matches yet", "مفيش ماتشات لسه"), r.w / 2, r.h / 2, 11 * r.u, r.c2, r.sansBold, Paint.Align.CENTER) }

    private fun ordered(r: RenderCtx, m: MatchRepo.Match) = if (r.ar) m.away to m.home else m.home to m.away

    fun wide(r: RenderCtx) {
        val m = data(r).focus ?: return empty(r)
        val p = r.pad; val rad = r.h * 0.2f; val cy = r.h * 0.42f
        val (a, b) = ordered(r, m)
        crest(r, a, p + rad + 10 * r.u, cy, rad); crest(r, b, r.w - p - rad - 10 * r.u, cy, rad)
        val nw = r.w * 0.3f
        r.text(nm(r, a), p + rad + 10 * r.u, cy + rad + 12 * r.u, 9.5f * r.u * r.s2, r.c1, r.sansBold, Paint.Align.CENTER, maxW = nw)
        r.text(nm(r, b), r.w - p - rad - 10 * r.u, cy + rad + 12 * r.u, 9.5f * r.u * r.s2, r.c1, r.sansBold, Paint.Align.CENTER, maxW = nw)
        val (big, small) = center(r, m)
        r.textTight(big, r.w / 2, cy, r.h * 0.22f * r.s1, r.c1, r.sansBold, maxW = r.w * 0.34f)
        if (m.live) liveDot(r, r.w / 2 - r.measure(small, 9 * r.u, r.sansBold) / 2 - 6 * r.u, cy + r.h * 0.2f)
        r.text(small, r.w / 2, cy + r.h * 0.2f, 9 * r.u * r.s2, if (m.live) 0xFFFF3B30.toInt() else r.accent, r.sansBold, Paint.Align.CENTER, maxW = r.w * 0.34f)
        if (m.comp.isNotBlank()) r.text(MatchRepo.compLabel(m.comp, r.ar), r.w / 2, p + 6 * r.u, 8.5f * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
    }

    fun small(r: RenderCtx) {
        val m = data(r).focus ?: return empty(r)
        val rad = min(r.w, r.h) * 0.16f; val (a, b) = ordered(r, m)
        crest(r, a, r.w * 0.3f, r.h * 0.32f, rad); crest(r, b, r.w * 0.7f, r.h * 0.32f, rad)
        val (big, small) = center(r, m)
        r.textTight(big, r.w / 2, r.h * 0.64f, r.h * 0.17f * r.s1, r.c1, r.sansBold, maxW = r.w - 2 * r.pad)
        r.text(small, r.w / 2, r.h * 0.84f, 9 * r.u * r.s2, if (m.live) 0xFFFF3B30.toInt() else r.accent, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * r.pad)
    }

    fun banner(r: RenderCtx) {
        val m = data(r).focus ?: return empty(r)
        val rad = r.h * 0.26f; val cy = r.h / 2; val p = r.pad; val (a, b) = ordered(r, m)
        crest(r, a, p + rad, cy, rad); crest(r, b, r.w - p - rad, cy, rad)
        r.text(nm(r, a), p + rad * 2 + 8 * r.u, cy, 10 * r.u * r.s2, r.c1, r.sansBold, Paint.Align.LEFT, maxW = r.w * 0.24f)
        r.text(nm(r, b), r.w - p - rad * 2 - 8 * r.u, cy, 10 * r.u * r.s2, r.c1, r.sansBold, Paint.Align.RIGHT, maxW = r.w * 0.24f)
        val (big, small) = center(r, m)
        r.text(big, r.w / 2, cy - r.h * 0.1f, 15 * r.u * r.s1, r.c1, r.sansBold, Paint.Align.CENTER)
        r.text(small, r.w / 2, cy + r.h * 0.24f, 8.5f * r.u, if (m.live) 0xFFFF3B30.toInt() else r.accent, r.sansBold, Paint.Align.CENTER, maxW = r.w * 0.26f)
    }

    private fun resultRow(r: RenderCtx, m: MatchRepo.Match, y: Float, t: MatchRepo.Team) {
        val p = r.pad; val rad = 9 * r.u; val (a, b) = ordered(r, m)
        crest(r, a, p + rad, y, rad); crest(r, b, r.w - p - rad, y, rad)
        r.text(nm(r, a), p + rad * 2 + 6 * r.u, y, 9.5f * r.u, r.c1, r.sansBold, Paint.Align.LEFT, maxW = r.w * 0.3f)
        r.text(nm(r, b), r.w - p - rad * 2 - 6 * r.u, y, 9.5f * r.u, r.c1, r.sansBold, Paint.Align.RIGHT, maxW = r.w * 0.3f)
        val mine = if (m.home.name.contains(t.en, true)) m.home else m.away
        val other = if (mine === m.home) m.away else m.home
        val res = (mine.score.toIntOrNull() ?: 0) - (other.score.toIntOrNull() ?: 0)
        val col = when { m.live -> 0xFFFF3B30.toInt(); res > 0 -> 0xFF34C759.toInt(); res < 0 -> 0xFFE5484D.toInt(); else -> 0xFF8E8E93.toInt() }
        pill(r, r.w / 2, y, if (m.done || m.live) "${r.n(m.home.score)} - ${r.n(m.away.score)}" else kickoff(r, m), 9.5f * r.u, Color.WHITE, if (m.done || m.live) col else withAlpha(r.c1, 40))
    }

    fun large(r: RenderCtx) {
        val d = data(r); val p = r.pad
        val head = r.h * 0.52f
        val m = d.next ?: d.focus
        if (m != null) {
            val rad = head * 0.22f; val cy = p + head * 0.42f; val (a, b) = ordered(r, m)
            crest(r, a, r.w * 0.2f, cy, rad); crest(r, b, r.w * 0.8f, cy, rad)
            r.text(nm(r, a), r.w * 0.2f, cy + rad + 11 * r.u, 10 * r.u, r.c1, r.sansBold, Paint.Align.CENTER, maxW = r.w * 0.34f)
            r.text(nm(r, b), r.w * 0.8f, cy + rad + 11 * r.u, 10 * r.u, r.c1, r.sansBold, Paint.Align.CENTER, maxW = r.w * 0.34f)
            val (big, small) = center(r, m)
            r.textTight(big, r.w / 2, cy, head * 0.2f * r.s1, r.c1, r.sansBold, maxW = r.w * 0.3f)
            r.text(small, r.w / 2, cy + head * 0.22f, 9 * r.u, if (m.live) 0xFFFF3B30.toInt() else r.accent, r.sansBold, Paint.Align.CENTER, maxW = r.w * 0.3f)
        }
        r.canvas.drawRect(p, p + head, r.w - p, p + head + 1 * r.u, r.fillPaint(withAlpha(r.c1, 30)))
        r.text(r.t("Latest results", "آخر النتايج"), sx(r, p, r.w - p), p + head + 12 * r.u, 9 * r.u, r.c2, r.sansBold, al(r))
        val rows = d.last.filter { it.done }.take(3); val rh = (r.h - p - (p + head + 22 * r.u)) / 3
        rows.forEachIndexed { i, mm -> resultRow(r, mm, p + head + 22 * r.u + rh * (i + 0.5f), d.team) }
    }

    fun countdown(r: RenderCtx) {
        val d = data(r); val m = d.next ?: return wide(r)
        val p = r.pad; val left = (m.time - System.currentTimeMillis()).coerceAtLeast(0)
        val dd = left / 86400_000; val hh = left / 3600_000 % 24; val mm = left / 60_000 % 60
        r.text(r.t("Next match", "الماتش الجاي") + " · " + kickoff(r, m), sx(r, p, r.w - p), p + 8 * r.u, 9.5f * r.u, r.accent, r.sansBold, al(r), maxW = r.w - 2 * p)
        val cells = listOf(dd to r.t("days", "يوم"), hh to r.t("hours", "ساعة"), mm to r.t("min", "دقيقة")).let { if (r.ar) it.reversed() else it }
        val cw = (r.w - 2 * p) / 3
        cells.forEachIndexed { i, (v, l) ->
            val cx = p + cw * (i + 0.5f)
            r.textTight(r.n(v.toString().padStart(2, '0')), cx, r.h * 0.46f, r.h * 0.28f * r.s1, r.c1, r.sansBold, maxW = cw - 8 * r.u)
            r.text(l, cx, r.h * 0.68f, 9 * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
        }
        val (a, b) = ordered(r, m)
        crest(r, a, p + 9 * r.u, r.h - p - 6 * r.u, 9 * r.u); crest(r, b, r.w - p - 9 * r.u, r.h - p - 6 * r.u, 9 * r.u)
        r.text(nm(r, a) + "  " + r.t("vs", "ضد") + "  " + nm(r, b), r.w / 2, r.h - p - 6 * r.u, 10 * r.u * r.s2, r.c1, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * p - 50 * r.u)
    }

    fun form(r: RenderCtx) {
        val d = data(r); val p = r.pad; val t = d.team
        crest(r, MatchRepo.Side(t.en, t.badge, "", true), sx(r, p + 14 * r.u, r.w - p - 14 * r.u), r.h * 0.26f, 14 * r.u)
        r.text(t.name(r.ar), sx(r, p + 34 * r.u, r.w - p - 34 * r.u), r.h * 0.26f, 14 * r.u * r.s1, r.c1, r.sansBold, al(r), maxW = r.w * 0.6f)
        val last5 = d.last.filter { it.done }.take(5).reversed()
        val pw = 22 * r.u; val gap = 5 * r.u; val total = last5.size * pw + (last5.size - 1).coerceAtLeast(0) * gap
        var x = (r.w - total) / 2
        val list = if (r.ar) last5.reversed() else last5
        for (m in list) {
            val mine = if (m.home.name.contains(t.en, true)) m.home else m.away; val other = if (mine === m.home) m.away else m.home
            val res = (mine.score.toIntOrNull() ?: 0) - (other.score.toIntOrNull() ?: 0)
            val (ch, col) = when { res > 0 -> r.t("W", "ف") to 0xFF34C759.toInt(); res < 0 -> r.t("L", "خ") to 0xFFE5484D.toInt(); else -> r.t("D", "ت") to 0xFF8E8E93.toInt() }
            r.canvas.drawRoundRect(RectF(x, r.h * 0.48f, x + pw, r.h * 0.48f + pw), 6 * r.u, 6 * r.u, r.fillPaint(col))
            r.text(ch, x + pw / 2, r.h * 0.48f + pw / 2, 11 * r.u, Color.WHITE, r.sansBold, Paint.Align.CENTER)
            x += pw + gap
        }
        d.next?.let { m ->
            val opp = if (m.home.name.contains(t.en, true)) m.away else m.home
            r.text(r.t("Next: ", "الجاي: ") + nm(r, opp) + " · " + kickoff(r, m), r.w / 2, r.h - p - 4 * r.u, 9.5f * r.u * r.s2, r.accent, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * p)
        }
    }

    fun tall(r: RenderCtx) {
        val m = data(r).focus ?: return empty(r)
        val rad = r.w * 0.2f; val (a, b) = if (r.ar) m.home to m.away else m.home to m.away
        crest(r, a, r.w / 2, r.h * 0.17f, rad)
        r.text(nm(r, a), r.w / 2, r.h * 0.17f + rad + 11 * r.u, 10 * r.u, r.c1, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * r.pad)
        val (big, small) = center(r, m)
        r.textTight(big, r.w / 2, r.h * 0.5f, r.w * 0.2f * r.s1, r.c1, r.sansBold, maxW = r.w - 2 * r.pad)
        r.text(small, r.w / 2, r.h * 0.5f + r.w * 0.16f, 9 * r.u, if (m.live) 0xFFFF3B30.toInt() else r.accent, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * r.pad)
        crest(r, b, r.w / 2, r.h * 0.8f, rad)
        r.text(nm(r, b), r.w / 2, r.h * 0.8f + rad + 11 * r.u, 10 * r.u, r.c1, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * r.pad)
    }

    fun score(r: RenderCtx) {
        val m = data(r).focus ?: return empty(r)
        val (a, b) = ordered(r, m); val p = r.pad
        val c = r.canvas
        val ca = MatchRepo.teams.firstOrNull { a.name.contains(it.en, true) }?.color ?: withAlpha(r.c1, 60)
        val cb = MatchRepo.teams.firstOrNull { b.name.contains(it.en, true) }?.color ?: withAlpha(r.accent, 120)
        c.save(); c.clipRect(0f, 0f, r.w / 2, r.h); c.drawRect(0f, 0f, r.w, r.h, Paint().apply { shader = LinearGradient(0f, 0f, r.w / 2, 0f, withAlpha(ca, 120), withAlpha(ca, 0), Shader.TileMode.CLAMP) }); c.restore()
        c.save(); c.clipRect(r.w / 2, 0f, r.w, r.h); c.drawRect(0f, 0f, r.w, r.h, Paint().apply { shader = LinearGradient(r.w, 0f, r.w / 2, 0f, withAlpha(cb, 120), withAlpha(cb, 0), Shader.TileMode.CLAMP) }); c.restore()
        val sa = if (m.done || m.live) r.n(a.score) else "-"; val sb = if (m.done || m.live) r.n(b.score) else "-"
        r.textTight(sa, r.w * 0.28f, r.h * 0.40f, r.h * 0.36f * r.s1, r.c1, r.sansBold, maxW = r.w * 0.3f)
        r.textTight(sb, r.w * 0.72f, r.h * 0.40f, r.h * 0.36f * r.s1, r.c1, r.sansBold, maxW = r.w * 0.3f)
        r.text(":", r.w / 2, r.h * 0.38f, r.h * 0.2f, r.c2, r.sansBold, Paint.Align.CENTER)
        // the two badges, small, above each name
        val cr = min(r.h * 0.11f, r.w * 0.06f)
        crest(r, a, r.w * 0.28f, r.h - p - 18 * r.u - cr, cr); crest(r, b, r.w * 0.72f, r.h - p - 18 * r.u - cr, cr)
        r.text(nm(r, a), r.w * 0.28f, r.h - p - 4 * r.u, 10 * r.u * r.s2, r.c1, r.sansBold, Paint.Align.CENTER, maxW = r.w * 0.42f)
        r.text(nm(r, b), r.w * 0.72f, r.h - p - 4 * r.u, 10 * r.u * r.s2, r.c1, r.sansBold, Paint.Align.CENTER, maxW = r.w * 0.42f)
        val (_, small) = center(r, m)
        r.text(if (m.done || m.live) small else kickoff(r, m), r.w / 2, p + 6 * r.u, 9 * r.u, if (m.live) 0xFFFF3B30.toInt() else r.accent, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * p)
    }
}

// ================================================================================================ LIVING DHIKR
object DhikrLiveR {
    data class D(val ar: String, val en: String, val why: String, val whyEn: String, val goal: Int)

    private val morning = listOf(
        D("أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ", "We have entered the morning, and all dominion belongs to Allah", "أذكار الصباح", "Morning remembrance", 1),
        D("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "Glory be to Allah and praise Him", "أذكار الصباح", "Morning remembrance", 100),
        D("لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ", "None has the right to be worshipped but Allah alone", "أذكار الصباح", "Morning remembrance", 10),
    )
    private val evening = listOf(
        D("أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ", "We have entered the evening, and all dominion belongs to Allah", "أذكار المساء", "Evening remembrance", 1),
        D("أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ", "I seek refuge in the perfect words of Allah", "أذكار المساء", "Evening remembrance", 3),
        D("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "Glory be to Allah and praise Him", "أذكار المساء", "Evening remembrance", 100),
    )
    private val afterPrayer = D("أَسْتَغْفِرُ اللَّهَ", "I seek Allah's forgiveness", "بعد الصلاة", "After the prayer", 33)
    private val friday = D("اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّد", "O Allah, send blessings upon our Prophet Muhammad", "يوم الجمعة", "Friday", 100)
    private val night = listOf(
        D("سُبْحَانَ اللَّهِ", "Glory be to Allah", "قبل النوم", "Before sleep", 33),
        D("الْحَمْدُ لِلَّهِ", "All praise is due to Allah", "قبل النوم", "Before sleep", 33),
        D("اللَّهُ أَكْبَرُ", "Allah is the Greatest", "قبل النوم", "Before sleep", 34),
    )
    private val day = listOf(
        D("لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "There is no power nor strength except by Allah", "ذكر الآن", "Dhikr now", 100),
        D("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ سُبْحَانَ اللَّهِ الْعَظِيمِ", "Glory be to Allah and His praise, glory be to Allah the Great", "ذكر الآن", "Dhikr now", 100),
        D("لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ", "There is no god but You; glory be to You", "ذكر الآن", "Dhikr now", 100),
    )

    /** The dhikr that fits this moment: right after a prayer, morning, evening, night, Friday… */
    fun now(r: RenderCtx): D {
        val nowMs = r.now.toInstant().toEpochMilli()
        val pd = runCatching { PrayerRepo.today(nowMs) }.getOrNull()
        val h = r.now.hour
        val prayed = pd?.five?.any { nowMs - it.time in 0..25 * 60_000L } == true
        val slot = (r.now.minute / 20)
        return when {
            prayed -> afterPrayer
            r.today.dayOfWeek == java.time.DayOfWeek.FRIDAY && h in 9..18 -> friday
            h in 4..10 -> morning[slot % morning.size]
            h in 15..19 -> evening[slot % evening.size]
            h >= 22 || h < 4 -> night[slot % night.size]
            else -> day[(h + slot) % day.size]
        }
    }
    private fun count(r: RenderCtx) = r.cfg.counter
    /** How far into the current round: 1…goal, a finished round reads "33 / 33" until the next tap. */
    fun inRound(c: Int, goal: Int): Int { val g = goal.coerceAtLeast(1); return if (c <= 0) 0 else (c - 1) % g + 1 }
    private fun tap(r: RenderCtx) = r.hit(RectF(0f, 0f, r.w, r.h), HitAction.Cmd("tasbeeh", "inc"))

    /** the words + why + count, laid in the given box */
    fun card(r: RenderCtx, box: RectF, center: Boolean = true) {
        val d = now(r)
        val x = if (center) box.centerX() else sx(r, box.left, box.right)
        val al = if (center) Paint.Align.CENTER else al(r)
        r.text(r.t(d.whyEn, d.why), x, box.top + box.height() * 0.1f, 9.5f * r.u * r.s2, r.accent, r.sansBold, al, maxW = box.width())
        r.textTight(if (r.ar) d.ar else d.en, box.centerX().let { if (center) it else if (r.ar) box.right - box.width() / 2 else box.left + box.width() / 2 },
            box.top + box.height() * 0.5f, box.height() * 0.28f * r.s1, r.c1, if (r.ar) F.AMIRI else F.PLAYFAIR, maxW = box.width(), maxH = box.height() * 0.5f)
        val c = count(r); val g = d.goal
        val line = if (c == 0) r.t("Tap to count", "اضغط وسبّح") else r.n(inRound(c, g)) + " / " + r.n(g) + "   ·   " + r.t("total ", "الكل ") + r.n(c)
        r.text(line, x, box.top + box.height() * 0.9f, 9 * r.u * r.s2, r.c2, r.sansBold, al, maxW = box.width())
        tap(r)
    }
    private fun box(r: RenderCtx, k: Float = 1f): RectF = RectF(r.pad + 4 * r.u, r.pad, r.w - r.pad - 4 * r.u, r.h - r.pad).let { if (k == 1f) it else RectF(it.left, it.top, it.left + it.width() * k, it.bottom) }
    fun full(r: RenderCtx) = card(r, box(r))
    fun side(r: RenderCtx) {
        val b = box(r); val half = b.width() * 0.58f
        card(r, if (r.ar) RectF(b.right - half, b.top, b.right, b.bottom) else RectF(b.left, b.top, b.left + half, b.bottom), center = false)
    }
    fun under(r: RenderCtx) = card(r, RectF(r.pad + 4 * r.u, r.h * 0.42f, r.w - r.pad - 4 * r.u, r.h - r.pad))

    /** progress ring of this round, for the fx layer */
    fun ringFx(r: RenderCtx, t: Float, z: RectF) {
        val d = now(r); val g = d.goal.coerceAtLeast(1); val f = inRound(count(r), g) / g.toFloat()
        val rad = min(z.width(), z.height()) * 0.42f
        val o = RectF(z.centerX() - rad, z.centerY() - rad, z.centerX() + rad, z.centerY() + rad)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4 * r.u; strokeCap = Paint.Cap.ROUND; color = withAlpha(r.c1, 26) }
        r.canvas.drawArc(o, 0f, 360f, false, p)
        p.color = r.accent; r.canvas.drawArc(o, -90f, 360f * f, false, p)
        // a bead travelling round the ring
        val ang = (-90 + 360 * t) * PI.toFloat() / 180f
        r.canvas.drawCircle(z.centerX() + cos(ang) * rad, z.centerY() + sin(ang) * rad, 4.5f * r.u, r.fillPaint(r.cfg.accent2))
    }
}

// ================================================================================================ LIVING WEATHER 2
object Weather3R {
    private fun w(r: RenderCtx) = Kit.weather(r)
    private fun tmp(r: RenderCtx, v: Double) = r.n(v.roundToInt()) + "°"
    private fun cond(r: RenderCtx) = com.smrh.zujaj.data.WeatherRepo.condName(w(r).cond, r.ar)
    private fun city(r: RenderCtx) = w(r).city.ifBlank { Kit.city(r) }

    /** giant temperature, condition and city */
    fun hero(r: RenderCtx) {
        val p = r.pad; val x = sx(r, p + 4 * r.u, r.w - p - 4 * r.u)
        r.text(city(r), x, p + 10 * r.u, 11 * r.u * r.s2, r.c1, r.sansBold, al(r), maxW = r.w * 0.6f)
        r.text(tmp(r, w(r).temp), x, r.h * 0.5f, r.h * 0.34f * r.s1, r.c1, F.SANS, al(r))
        r.text(cond(r) + "  ·  " + r.t("H ", "ع ") + tmp(r, w(r).hi) + "  " + r.t("L ", "ص ") + tmp(r, w(r).lo), x, r.h - p - 6 * r.u, 9.5f * r.u * r.s2, r.c2, r.sansBold, al(r), maxW = r.w * 0.7f)
    }

    /** small / tall: the sky on top, temperature and condition underneath */
    fun bubble(r: RenderCtx) {
        val z = LiveR.zone(r); val top = z.bottom
        val rest = r.h - r.pad - top
        r.textTight(tmp(r, w(r).temp), r.w / 2, top + rest * 0.4f, min(rest * 0.5f, r.w * 0.32f) * r.s1, r.c1, r.sansBold, maxW = r.w - 2 * r.pad)
        r.text(cond(r) + " · " + city(r), r.w / 2, top + rest * 0.86f, 9 * r.u * r.s2, r.c2, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * r.pad)
    }

    /** next hours as a glowing strip along the bottom */
    fun hours(r: RenderCtx) {
        val p = r.pad; val hs = w(r).hours.take(6)
        val x = sx(r, p + 4 * r.u, r.w - p - 4 * r.u)
        r.text(tmp(r, w(r).temp), x, r.h * 0.26f, r.h * 0.2f * r.s1, r.c1, r.sansBold, al(r))
        r.text(city(r) + " · " + cond(r), x, r.h * 0.44f, 9.5f * r.u * r.s2, r.c2, r.sansBold, al(r), maxW = r.w * 0.7f)
        if (hs.isEmpty()) return
        val top = r.h * 0.58f; val bh = r.h - p - top
        r.canvas.drawRoundRect(RectF(p, top, r.w - p, r.h - p), 14 * r.u, 14 * r.u, r.fillPaint(withAlpha(Color.BLACK, 70)))
        val cw = (r.w - 2 * p) / hs.size
        hs.forEachIndexed { i, hf ->
            val k = if (r.ar) hs.size - 1 - i else i; val cx = p + cw * (k + 0.5f)
            val hh = java.text.SimpleDateFormat(if (r.cfg.hour24) "HH" else "h a", java.util.Locale.US).format(java.util.Date(hf.time))
            r.text(r.n(hh), cx, top + bh * 0.2f, 8 * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
            Glyphs.weather(r.canvas, hf.cond, hf.symbol.endsWith("_night"), cx, top + bh * 0.5f, 7 * r.u)
            r.text(tmp(r, hf.temp), cx, top + bh * 0.82f, 9.5f * r.u, r.c1, r.sansBold, Paint.Align.CENTER)
        }
    }

    /** week ahead, big */
    fun week(r: RenderCtx) {
        val p = r.pad; val ds = w(r).days.take(5)
        val x = sx(r, p + 4 * r.u, r.w - p - 4 * r.u)
        r.text(tmp(r, w(r).temp), x, r.h * 0.2f, 26 * r.u * r.s1, r.c1, r.sansBold, al(r))
        r.text(city(r), x, r.h * 0.36f, 9.5f * r.u * r.s2, r.c2, r.sansBold, al(r), maxW = r.w * 0.28f)
        r.text(cond(r), x, r.h * 0.44f, 9 * r.u * r.s2, r.c2, r.sans, al(r), maxW = r.w * 0.28f)
        if (ds.isEmpty()) return
        val top = r.h * 0.62f; val bh = r.h - p - top
        r.canvas.drawRoundRect(RectF(p, top - 8 * r.u, r.w - p, r.h - p), 14 * r.u, 14 * r.u, r.fillPaint(withAlpha(Color.BLACK, 70)))
        val cw = (r.w - 2 * p) / ds.size
        ds.forEachIndexed { i, d ->
            val k = if (r.ar) ds.size - 1 - i else i; val cx = p + cw * (k + 0.5f)
            val day = LocalDate.ofEpochDay(d.epochDay)
            r.text(if (i == 0) r.t("Today", "النهارده") else Calendars.dayName(day, r.ar).take(if (r.ar) 6 else 3), cx, top + bh * 0.08f, 8.5f * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
            Glyphs.weather(r.canvas, d.cond, false, cx, top + bh * 0.42f, 8 * r.u)
            r.text(tmp(r, d.hi) + " " + tmp(r, d.lo), cx, top + bh * 0.78f, 8.5f * r.u, r.c1, r.sansBold, Paint.Align.CENTER, maxW = cw)
        }
    }

    /** "feels" card: humidity and wind with the temperature */
    fun feel(r: RenderCtx) {
        val p = r.pad; val x = sx(r, p + 4 * r.u, r.w - p - 4 * r.u)
        r.text(city(r), x, p + 10 * r.u, 11 * r.u * r.s2, r.c1, r.sansBold, al(r), maxW = r.w * 0.55f)
        r.text(tmp(r, w(r).temp), x, r.h * 0.46f, r.h * 0.3f * r.s1, r.c1, F.SANS, al(r))
        val hum = w(r).humidity.roundToInt(); val wind = w(r).wind.roundToInt()
        r.text(r.t("Humidity ", "الرطوبة ") + r.n(hum) + "%   ·   " + r.t("Wind ", "الرياح ") + r.n(wind) + r.t(" km/h", " كم/س"), x, r.h - p - 6 * r.u, 9.5f * r.u * r.s2, r.c2, r.sansBold, al(r), maxW = r.w * 0.58f)
    }

    /** extra drawing on top of the moving sky: lightning for storms, heat shimmer for hot days */
    fun extraFx(r: RenderCtx, t: Float) {
        val wt = w(r)
        if (wt.cond == com.smrh.zujaj.data.Cond.STORM && (t * 10).toInt() % 7 == 0) {
            r.canvas.drawRect(0f, 0f, r.w, r.h, r.fillPaint(withAlpha(Color.WHITE, 70)))
            val x = r.w * (0.3f + 0.4f * ((t * 37) % 1f))
            val path = Path().apply { moveTo(x, 0f); lineTo(x - 10 * r.u, r.h * 0.3f); lineTo(x + 4 * r.u, r.h * 0.3f); lineTo(x - 8 * r.u, r.h * 0.62f) }
            r.canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f * r.u; color = Color.WHITE })
        }
        if (wt.temp >= 32) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f * r.u; color = withAlpha(0xFFFFD58A.toInt(), 50) }
            for (k in 0..4) {
                val y = r.h * (0.6f + k * 0.08f)
                val path = Path(); path.moveTo(0f, y)
                var x = 0f
                while (x < r.w) { path.quadTo(x + 10 * r.u, y + sin((x / r.w + t) * 2 * PI).toFloat() * 3 * r.u, x + 20 * r.u, y); x += 20 * r.u }
                r.canvas.drawPath(path, p)
            }
        }
    }
}

// ================================================================================================ SEASONS
/**
 * Automatic season dress: in Ramadan, on the Eids, the Prophet's birthday and on Fridays every widget
 * gets a small touch of the occasion (a crescent and lantern, a garland, stars, a golden edge). Off in Settings.
 */
object Seasons {
    enum class S { RAMADAN, EID, MAWLID, FRIDAY }

    fun now(d: LocalDate = LocalDate.now()): S? {
        if (com.smrh.zujaj.data.Prefs.getString("auto_season", "1") != "1") return null
        val h = com.smrh.zujaj.data.Calendars.hijri(d)
        return when {
            h.month == 9 -> S.RAMADAN
            (h.month == 10 && h.day in 1..3) || (h.month == 12 && h.day in 10..13) -> S.EID
            h.month == 3 && h.day == 12 -> S.MAWLID
            d.dayOfWeek == java.time.DayOfWeek.FRIDAY -> S.FRIDAY
            else -> null
        }
    }

    fun decorate(r: RenderCtx) {
        if (!r.cfg.bg || r.style.id in Renderer.PHOTO_BG || r.style.id.startsWith("couple_")) return
        val s = now(r.today) ?: return
        val c = r.canvas; val gold = 0xFFE7C27A.toInt()
        val corner = if (r.ar) r.pad * 0.6f + 12 * r.u else r.w - r.pad * 0.6f - 12 * r.u
        when (s) {
            S.RAMADAN -> {
                // a little crescent and a hanging lantern in the top corner
                val cx = corner; val cy = 11 * r.u; val rad = 6 * r.u
                c.drawCircle(cx, cy, rad, r.fillPaint(gold))
                c.drawCircle(cx + rad * 0.45f * (if (r.ar) 1 else -1), cy - rad * 0.2f, rad * 0.86f, r.fillPaint(r.cfg.bgColor))
                val lx = cx + (if (r.ar) 14 else -14) * r.u
                c.drawLine(lx, 0f, lx, 8 * r.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(gold, 180); strokeWidth = 1 * r.u })
                val body = Path().apply { moveTo(lx, 8 * r.u); lineTo(lx + 4 * r.u, 12 * r.u); lineTo(lx + 3 * r.u, 19 * r.u); lineTo(lx - 3 * r.u, 19 * r.u); lineTo(lx - 4 * r.u, 12 * r.u); close() }
                c.drawPath(body, r.fillPaint(gold))
                c.drawCircle(lx, 14.5f * r.u, 1.8f * r.u, r.fillPaint(0xFFFFF4D0.toInt()))
            }
            S.EID -> {
                // a garland of coloured dots along the top edge
                val cols = intArrayOf(0xFFFF6B9A.toInt(), 0xFFFFD166.toInt(), 0xFF3DDC97.toInt(), 0xFF5BC0EB.toInt(), 0xFFB18CFF.toInt())
                val n = (r.w / (14 * r.u)).toInt().coerceAtLeast(6)
                val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 0.8f * r.u; color = withAlpha(Color.WHITE, 90) }
                val path = Path(); path.moveTo(0f, 3 * r.u)
                for (i in 0..n) { val x = r.w * i / n; path.quadTo(x - r.w / n / 2, 9 * r.u, x, 3 * r.u) }
                c.drawPath(path, line)
                for (i in 0 until n) { val x = r.w * (i + 0.5f) / n; c.drawCircle(x, 7.2f * r.u, 2.2f * r.u, r.fillPaint(cols[i % cols.size])) }
            }
            S.MAWLID -> for (i in 0..5) {
                val x = corner + (if (r.ar) 1 else -1) * (i % 3) * 9 * r.u; val y = (6 + (i / 3) * 8 + (i % 2) * 3) * r.u
                Glyphs.sparkle(c, x, y, (2.5f + (i % 3)) * r.u, withAlpha(gold, 220))
            }
            S.FRIDAY -> {
                val rad = Renderer.cornerPx(r)
                c.drawRoundRect(RectF(0.8f * r.u, 0.8f * r.u, r.w - 0.8f * r.u, r.h - 0.8f * r.u), rad, rad,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.4f * r.u; shader = LinearGradient(0f, 0f, r.w, r.h, withAlpha(gold, 200), withAlpha(gold, 30), Shader.TileMode.CLAMP) })
            }
        }
    }
}
