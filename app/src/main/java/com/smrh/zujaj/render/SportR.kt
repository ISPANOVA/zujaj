package com.smrh.zujaj.render

import android.graphics.*
import com.smrh.zujaj.data.LeagueRepo
import com.smrh.zujaj.data.MatchRepo
import com.smrh.zujaj.render.RenderCtx.Companion.withAlpha
import kotlin.math.min

/**
 * Sport widgets: the table, top scorers, this round, goals & cards, my team, and the big match card.
 * Club badges and player photos are downloaded once and kept on the phone.
 */
object SportR {
    private fun team(r: RenderCtx) = MatchRepo.teamOf(r.cfg)
    private fun league(r: RenderCtx) = MatchRepo.leagueOf(r.cfg)
    private fun hi(r: RenderCtx) = MatchRepo.highlightOf(r.cfg)
    private fun live(r: RenderCtx) = !r.preview
    private fun kick(r: RenderCtx) { if (!r.preview) LeagueRepo.kick(r.context) }
    private fun leagueName(r: RenderCtx): String {
        val l = MatchRepo.leagues.firstOrNull { it.slug == league(r) } ?: return ""
        return if (r.ar) l.ar else l.en
    }
    private fun al(r: RenderCtx) = if (r.ar) Paint.Align.RIGHT else Paint.Align.LEFT
    private fun ral(r: RenderCtx) = if (r.ar) Paint.Align.LEFT else Paint.Align.RIGHT
    private fun sx(r: RenderCtx, l: Float, rt: Float) = if (r.ar) rt else l
    /** x measured from the start side (left in English, right in Arabic) */
    private fun fromStart(r: RenderCtx, d: Float) = if (r.ar) r.w - d else d
    private fun line(r: RenderCtx, y: Float) = r.canvas.drawRect(r.pad, y, r.w - r.pad, y + 0.8f * r.u, r.fillPaint(withAlpha(r.c1, 26)))
    private fun mine(r: RenderCtx, name: String): Boolean { val t = hi(r) ?: return false; return name.equals(t.en, true) || name.contains(t.en, true) || t.en.contains(name, true) }
    private fun empty(r: RenderCtx, en: String, ar: String) { r.text(r.t(en, ar), r.w / 2, r.h / 2, 10.5f * r.u, r.c2, r.sansBold, Paint.Align.CENTER, maxW = r.w - 2 * r.pad) }

    private fun photo(r: RenderCtx, url: String, cx: Float, cy: Float, rad: Float, fallback: String) {
        r.canvas.drawCircle(cx, cy, rad, r.fillPaint(withAlpha(r.c1, 30)))
        val b = MatchRepo.logo(r.context, url, fetch = false)
        if (b == null && url.isNotBlank()) MatchRepo.want(r.context, url, fallback)
        if (b != null) {
            r.canvas.save(); r.canvas.clipPath(Path().apply { addCircle(cx, cy, rad, Path.Direction.CW) })
            val sc = (2 * rad) / min(b.width, b.height).toFloat()
            val w = b.width * sc; val h = b.height * sc
            r.canvas.drawBitmap(b, null, RectF(cx - w / 2, cy - rad, cx + w / 2, cy - rad + h), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            r.canvas.restore()
        } else r.text(fallback.take(1).uppercase(), cx, cy, rad, r.c1, r.sansBold, Paint.Align.CENTER)
    }

    private fun header(r: RenderCtx, title: String, cols: List<String>, colX: List<Float>, y: Float) {
        r.text(title, sx(r, r.pad, r.w - r.pad), y, 11.5f * r.u * r.s2, r.c1, r.sansBold, al(r), maxW = r.w * 0.5f)
        cols.forEachIndexed { i, c -> r.text(c, colX[i], y, 9 * r.u, r.c2, r.sansBold, Paint.Align.CENTER) }
    }

    // ============================================================================================ table
    fun table(r: RenderCtx) {
        kick(r)
        val all = LeagueRepo.standings(league(r), false)
        if (all.isEmpty()) return empty(r, "The table shows after the first update", "الجدول هيظهر بعد أول تحديث")
        // cups in groups: the group of the picked club; one table (league phase / knockouts): the whole of it
        val groups = all.groupBy { it.group }
        val gp = if (groups.size > 1) (all.firstOrNull { mine(r, it.team) }?.group ?: groups.keys.first()) else ""
        val rows = if (groups.size > 1) groups[gp].orEmpty() else all
        val cup = league(r) in MatchRepo.cups
        val p = r.pad
        val headH = 22 * r.u
        val n = ((r.h - 2 * p - headH) / (24 * r.u)).toInt().coerceIn(3, 12)
        // show the user's team in view: around its rank when it's lower down
        val myIdx = rows.indexOfFirst { mine(r, it.team) }
        val start = if (myIdx >= n) (myIdx - n / 2).coerceIn(0, rows.size - n) else 0
        val shown = rows.drop(start).take(n)
        val cP = fromStart(r, r.w - p - 92 * r.u); val cG = fromStart(r, r.w - p - 58 * r.u); val cS = fromStart(r, r.w - p - 20 * r.u)
        header(r, leagueName(r).ifBlank { r.t("Standings", "الترتيب") } + if (gp.isNotBlank()) " · " + gp.replace("Group", r.t("Group", "مجموعة")) else "", listOf(r.t("P", "لعب"), r.t("GD", "فارق"), r.t("PTS", "نقاط")), listOf(cP, cG, cS), p + 9 * r.u)
        val rowH = (r.h - 2 * p - headH) / n
        shown.forEachIndexed { i, row ->
            val cy = p + headH + rowH * (i + 0.5f)
            if (i > 0) line(r, cy - rowH / 2)
            val me = mine(r, row.team)
            if (me) {
                val rr = RectF(p - 4 * r.u, cy - rowH / 2 + 1, r.w - p + 4 * r.u, cy + rowH / 2 - 1)
                r.canvas.drawRoundRect(rr, 8 * r.u, 8 * r.u, r.fillPaint(withAlpha(r.accent, 56)))
                r.canvas.drawRoundRect(rr, 8 * r.u, 8 * r.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f * r.u; color = withAlpha(r.accent, 170) })
            }
            val zone = when {
                cup && groups.size > 1 -> if (row.rank <= 2) 0xFF34C759.toInt() else if (row.rank == 3) 0xFF3FA9F5.toInt() else 0
                cup -> if (row.rank <= 8) 0xFF34C759.toInt() else if (row.rank <= 24) 0xFF3FA9F5.toInt() else 0xFFE5484D.toInt()
                row.rank <= 4 -> 0xFF34C759.toInt(); row.rank <= 6 -> 0xFF3FA9F5.toInt(); row.rank > rows.size - 3 -> 0xFFE5484D.toInt(); else -> 0 }
            if (zone != 0) r.canvas.drawRoundRect(RectF(fromStart(r, p) - 1.5f * r.u, cy - rowH * 0.3f, fromStart(r, p) + 1.5f * r.u, cy + rowH * 0.3f), 2 * r.u, 2 * r.u, r.fillPaint(zone))
            r.text(r.n(row.rank), fromStart(r, p + 12 * r.u), cy, 10 * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
            MatchR.crest(r, MatchRepo.Side(row.team, row.logo, "", true), fromStart(r, p + 32 * r.u), cy, rowH * 0.32f)
            r.text(MatchRepo.name(row.team, r.ar), fromStart(r, p + 46 * r.u), cy, 10.5f * r.u * r.s1, if (me) r.accent else r.c1, r.sansBold, al(r), maxW = r.w - p * 2 - 150 * r.u)
            r.text(r.n(row.played), cP, cy, 10 * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
            r.text(r.n(row.gd), cG, cy, 10 * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
            r.text(r.n(row.pts), cS, cy, 10.5f * r.u, r.c1, r.sansBold, Paint.Align.CENTER)
        }
    }

    // ============================================================================================ scorers
    fun scorers(r: RenderCtx) {
        kick(r)
        val list = LeagueRepo.scorers(league(r), false)
        if (list.isEmpty()) return empty(r, if (LeagueRepo.espn(league(r))) "Top scorers show after the first update" else "Top scorers aren't available for this league",
            if (LeagueRepo.espn(league(r))) "الهدافين هيظهروا بعد أول تحديث" else "الهدافين مش متاحين للدوري ده")
        val p = r.pad; val headH = 22 * r.u
        val n = ((r.h - 2 * p - headH) / (26 * r.u)).toInt().coerceIn(2, 10)
        val cA = fromStart(r, r.w - p - 52 * r.u); val cG = fromStart(r, r.w - p - 18 * r.u)
        header(r, r.t("Top scorers", "الهدافين"), listOf(r.t("A", "صنع"), r.t("G", "أهداف")), listOf(cA, cG), p + 9 * r.u)
        val rowH = (r.h - 2 * p - headH) / n
        list.take(n).forEachIndexed { i, s ->
            val cy = p + headH + rowH * (i + 0.5f)
            if (i > 0) line(r, cy - rowH / 2)
            r.text(r.n(i + 1), fromStart(r, p + 8 * r.u), cy, 10 * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
            photo(r, s.photo, fromStart(r, p + 30 * r.u), cy, rowH * 0.36f, s.name)
            r.text(s.name, fromStart(r, p + 46 * r.u), cy, 10.5f * r.u * r.s1, r.c1, r.sansBold, al(r), maxW = r.w - p * 2 - 120 * r.u)
            r.text(r.n(s.assists), cA, cy, 10 * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
            r.text(r.n(s.goals), cG, cy, 11 * r.u, r.c1, r.sansBold, Paint.Align.CENTER)
        }
    }

    // ============================================================================================ this round
    fun round(r: RenderCtx) {
        kick(r)
        val ms = LeagueRepo.round(league(r), false)
        if (ms.isEmpty()) return empty(r, "This round shows after the first update", "ماتشات الجولة هتظهر بعد أول تحديث")
        val p = r.pad; val headH = 20 * r.u
        r.text(leagueName(r), r.w / 2, p + 8 * r.u, 10.5f * r.u * r.s2, r.c2, r.sansBold, Paint.Align.CENTER)
        val n = ((r.h - 2 * p - headH) / (34 * r.u)).toInt().coerceIn(2, 10)
        val rowH = (r.h - 2 * p - headH) / n
        ms.take(n).forEachIndexed { i, m ->
            val cy = p + headH + rowH * (i + 0.5f)
            if (i > 0) line(r, cy - rowH / 2)
            val (a, b) = if (r.ar) m.away to m.home else m.home to m.away
            val rad = min(rowH * 0.3f, 13 * r.u)
            MatchR.crest(r, a, p + rad, cy, rad); MatchR.crest(r, b, r.w - p - rad, cy, rad)
            r.text(MatchRepo.name(a.name, r.ar), p + rad * 2 + 6 * r.u, cy, 10 * r.u * r.s1, if (mine(r, a.name)) r.accent else r.c1, r.sansBold, Paint.Align.LEFT, maxW = r.w * 0.3f)
            r.text(MatchRepo.name(b.name, r.ar), r.w - p - rad * 2 - 6 * r.u, cy, 10 * r.u * r.s1, if (mine(r, b.name)) r.accent else r.c1, r.sansBold, Paint.Align.RIGHT, maxW = r.w * 0.3f)
            if (m.done || m.live) {
                r.text("${r.n(a.score)} - ${r.n(b.score)}", r.w / 2, cy - (if (m.live) 4 * r.u else 0f), 12 * r.u, r.c1, r.sansBold, Paint.Align.CENTER)
                if (m.live) r.text(r.n(m.clock), r.w / 2, cy + 9 * r.u, 8 * r.u, 0xFFFF3B30.toInt(), r.sansBold, Paint.Align.CENTER)
            } else {
                val k = MatchR.kickoff(r, m)
                r.text(k.substringAfter(" · "), r.w / 2, cy - 4 * r.u, 11 * r.u, r.c1, r.sansBold, Paint.Align.CENTER)
                r.text(k.substringBefore(" · "), r.w / 2, cy + 9 * r.u, 8 * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
            }
        }
    }

    // ============================================================================================ goals & cards
    private fun lastOrLive(r: RenderCtx): MatchRepo.Match? = MatchR.data(r).let { d -> d.last.firstOrNull { it.live } ?: d.last.firstOrNull() }

    private fun eventIcon(r: RenderCtx, kind: String, cx: Float, cy: Float, s: Float) {
        when (kind) {
            "goal" -> {
                r.canvas.drawCircle(cx, cy, s, r.fillPaint(Color.WHITE))
                r.canvas.drawCircle(cx, cy, s * 0.42f, r.fillPaint(Color.BLACK))
                r.canvas.drawCircle(cx, cy, s, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * 0.14f; color = Color.BLACK })
            }
            "red" -> r.canvas.drawRoundRect(RectF(cx - s * 0.62f, cy - s, cx + s * 0.62f, cy + s), s * 0.2f, s * 0.2f, r.fillPaint(0xFFE5484D.toInt()))
            else -> r.canvas.drawRoundRect(RectF(cx - s * 0.62f, cy - s, cx + s * 0.62f, cy + s), s * 0.2f, s * 0.2f, r.fillPaint(0xFFFFD60A.toInt()))
        }
    }

    private fun scoreLine(r: RenderCtx, m: MatchRepo.Match, cy: Float) {
        val (a, b) = if (r.ar) m.away to m.home else m.home to m.away
        val rad = 11 * r.u
        val score = if (m.done || m.live) "${r.n(a.score)} - ${r.n(b.score)}" else MatchR.kickoff(r, m).substringAfter(" · ")
        val sw = r.measure(score, 13 * r.u, r.sansBold)
        r.text(score, r.w / 2, cy, 13 * r.u, r.c1, r.sansBold, Paint.Align.CENTER)
        val ab = a.name.take(3).uppercase(); val bb = b.name.take(3).uppercase()
        r.text(ab, r.w / 2 - sw / 2 - 10 * r.u, cy, 11 * r.u, r.c1, r.sansBold, Paint.Align.RIGHT)
        r.text(bb, r.w / 2 + sw / 2 + 10 * r.u, cy, 11 * r.u, r.c1, r.sansBold, Paint.Align.LEFT)
        MatchR.crest(r, a, r.w / 2 - sw / 2 - 10 * r.u - r.measure(ab, 11 * r.u, r.sansBold) - rad - 6 * r.u, cy, rad)
        MatchR.crest(r, b, r.w / 2 + sw / 2 + 10 * r.u + r.measure(bb, 11 * r.u, r.sansBold) + rad + 6 * r.u, cy, rad)
        if (m.live) { r.canvas.drawCircle(r.w / 2 - 10 * r.u, cy + 13 * r.u, 3 * r.u, r.fillPaint(0xFFFF3B30.toInt())); r.text(r.n(m.clock), r.w / 2 + 2 * r.u, cy + 13 * r.u, 8.5f * r.u, r.c2, r.sansBold, Paint.Align.CENTER) }
    }

    private fun eventRows(r: RenderCtx, list: List<LeagueRepo.Event>, top: Float, bottom: Float) {
        val p = r.pad
        // as many as fit: rows shrink down to ~17 units before any is left out
        val n = minOf(list.size, ((bottom - top) / (17 * r.u)).toInt()).coerceAtLeast(1)
        val rowH = (bottom - top) / maxOf(n, ((bottom - top) / (30 * r.u)).toInt().coerceAtLeast(1))
        val k = (rowH / (26 * r.u)).coerceIn(0.7f, 1.15f)
        list.take(n).forEachIndexed { i, e ->
            val cy = top + rowH * (i + 0.5f)
            line(r, cy - rowH / 2)
            r.text(r.n(e.minute), fromStart(r, p + 10 * r.u), cy, 9.5f * r.u * k, r.c2, r.sansBold, Paint.Align.CENTER, maxW = 24 * r.u)
            photo(r, e.photo, fromStart(r, p + 34 * r.u), cy, rowH * 0.36f, e.player)
            r.text(e.player, fromStart(r, p + 50 * r.u), cy, 10.5f * r.u * r.s1 * k, r.c1, r.sansBold, al(r), maxW = r.w - p * 2 - 120 * r.u)
            r.text(e.team, fromStart(r, r.w - p - 34 * r.u), cy, 9.5f * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
            eventIcon(r, e.kind, fromStart(r, r.w - p - 8 * r.u), cy, 6 * r.u)
        }
    }

    fun events(r: RenderCtx) {
        kick(r)
        val m = lastOrLive(r) ?: return empty(r, "No match yet", "مفيش ماتش لسه")
        val list = LeagueRepo.events(MatchRepo.slugOf(m.comp, team(r).league), m.id, false)
        val p = r.pad
        scoreLine(r, m, p + 12 * r.u)
        if (list.isEmpty()) { r.text(r.t("Goals and cards show here", "الأهداف والكروت هتظهر هنا"), r.w / 2, r.h * 0.62f, 9.5f * r.u, r.c2, r.sansBold, Paint.Align.CENTER); return }
        eventRows(r, list, p + 30 * r.u, r.h - p)
    }

    // ============================================================================================ my team
    fun myTeam(r: RenderCtx) {
        kick(r)
        val d = MatchR.data(r); val t = d.team; val p = r.pad
        val rows = LeagueRepo.standings(t.league, false); val me = rows.firstOrNull { mine(r, it.team) }
        val headH = min(r.h * 0.34f, 64 * r.u)
        MatchR.crest(r, MatchRepo.Side(t.en, t.badge, "", true), fromStart(r, p + headH * 0.42f), p + headH * 0.48f, headH * 0.38f)
        r.text(t.name(r.ar), fromStart(r, p + headH * 0.95f), p + headH * 0.34f, 13 * r.u * r.s1, r.c1, r.sansBold, al(r), maxW = r.w * 0.45f)
        if (me != null) r.text("#${r.n(me.rank)} · ${r.n(me.pts)} ${r.t("pts", "نقطة")}", fromStart(r, p + headH * 0.95f), p + headH * 0.66f, 10 * r.u, r.c2, r.sansBold, al(r))
        // form: last five, oldest first
        val form = d.last.filter { it.done }.take(5).reversed()
        val pw = 11 * r.u; val gap = 3.5f * r.u
        form.forEachIndexed { i, m ->
            val my = if (mine(r, m.home.name)) m.home else m.away; val ot = if (my === m.home) m.away else m.home
            val res = (my.score.toIntOrNull() ?: 0) - (ot.score.toIntOrNull() ?: 0)
            val col = when { res > 0 -> 0xFF34C759.toInt(); res < 0 -> 0xFFE5484D.toInt(); else -> 0xFFD6A419.toInt() }
            val x = fromStart(r, r.w - p - (form.size - i) * (pw + gap))
            r.canvas.drawRoundRect(RectF(x, p + headH * 0.48f - pw * 0.6f, x + pw, p + headH * 0.48f + pw * 0.6f), 3 * r.u, 3 * r.u, r.fillPaint(col))
        }
        val list = (listOfNotNull(d.next) + d.last.filter { it.done }).take(((r.h - p - headH - p) / (24 * r.u)).toInt().coerceIn(1, 7))
        val top = p + headH; val rowH = (r.h - p - top) / list.size.coerceAtLeast(1)
        list.forEachIndexed { i, m ->
            val cy = top + rowH * (i + 0.5f)
            line(r, cy - rowH / 2)
            val home = mine(r, m.home.name); val opp = if (home) m.away else m.home
            MatchR.crest(r, opp, fromStart(r, p + 10 * r.u), cy, min(rowH * 0.3f, 10 * r.u))
            r.text(MatchRepo.name(opp.name, r.ar), fromStart(r, p + 26 * r.u), cy, 10.5f * r.u * r.s1, r.c1, r.sansBold, al(r), maxW = r.w * 0.42f)
            r.text(if (home) r.t("H", "أرض") else r.t("A", "خارج"), fromStart(r, r.w * 0.56f), cy, 9 * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
            if (m.done) {
                val my = if (home) m.home else m.away
                val res = (my.score.toIntOrNull() ?: 0) - (opp.score.toIntOrNull() ?: 0)
                val (ch, col) = when { res > 0 -> r.t("W", "ف") to 0xFF34C759.toInt(); res < 0 -> r.t("L", "خ") to 0xFFE5484D.toInt(); else -> r.t("D", "ت") to 0xFFD6A419.toInt() }
                val bx = fromStart(r, r.w - p - 10 * r.u)
                r.canvas.drawRoundRect(RectF(bx - 10 * r.u, cy - 8 * r.u, bx + 10 * r.u, cy + 8 * r.u), 5 * r.u, 5 * r.u, r.fillPaint(col))
                r.text(ch, bx, cy, 10 * r.u, Color.WHITE, r.sansBold, Paint.Align.CENTER)
                r.text("${r.n(m.home.score)} - ${r.n(m.away.score)}", fromStart(r, r.w - p - 46 * r.u), cy, 10.5f * r.u, r.c1, r.sansBold, Paint.Align.CENTER)
            } else r.text(MatchR.kickoff(r, m), fromStart(r, r.w - p), cy, 9.5f * r.u, r.c1, r.sansBold, ral(r), maxW = r.w * 0.4f)
        }
    }

    // ============================================================================================ the big card
    fun card(r: RenderCtx) {
        kick(r)
        val d = MatchR.data(r); val m = d.focus ?: return empty(r, "No match yet", "مفيش ماتش لسه")
        val p = r.pad
        val topH = r.h * 0.52f
        r.text(leagueName(r), r.w / 2, p + 8 * r.u, 11 * r.u * r.s2, r.c1, r.sansBold, Paint.Align.CENTER)
        val (a, b) = if (r.ar) m.away to m.home else m.home to m.away
        val rad = topH * 0.2f; val cy = p + topH * 0.48f
        MatchR.crest(r, a, r.w * 0.22f, cy, rad); MatchR.crest(r, b, r.w * 0.78f, cy, rad)
        r.text(MatchR.nm(r, a), r.w * 0.22f, cy + rad + 12 * r.u, 10.5f * r.u, r.c1, r.sansBold, Paint.Align.CENTER, maxW = r.w * 0.36f)
        r.text(MatchR.nm(r, b), r.w * 0.78f, cy + rad + 12 * r.u, 10.5f * r.u, r.c1, r.sansBold, Paint.Align.CENTER, maxW = r.w * 0.36f)
        if (m.done || m.live) {
            r.textTight("${r.n(a.score)} - ${r.n(b.score)}", r.w / 2, cy, topH * 0.22f * r.s1, r.c1, r.sansBold, maxW = r.w * 0.3f)
            if (m.live) { r.canvas.drawCircle(r.w / 2 - 12 * r.u, cy + topH * 0.2f, 3.5f * r.u, r.fillPaint(0xFFFF3B30.toInt())); r.text(r.n(m.clock), r.w / 2 + 2 * r.u, cy + topH * 0.2f, 9.5f * r.u, r.c2, r.sansBold, Paint.Align.CENTER) }
            else r.text(r.t("Full time", "انتهت"), r.w / 2, cy + topH * 0.2f, 9.5f * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
        } else {
            val k = MatchR.kickoff(r, m)
            r.textTight(k.substringAfter(" · "), r.w / 2, cy, topH * 0.2f * r.s1, r.c1, r.sansBold, maxW = r.w * 0.3f)
            r.text(k.substringBefore(" · "), r.w / 2, cy + topH * 0.2f, 9.5f * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
        }
        // bottom: the table around my team, or the match's goals
        val rows = LeagueRepo.standings(league(r), false)
        val top = p + topH + 6 * r.u
        line(r, top)
        if (rows.isNotEmpty()) {
            val n = ((r.h - p - top) / (22 * r.u)).toInt().coerceIn(2, 5)
            val myIdx = rows.indexOfFirst { mine(r, it.team) }.coerceAtLeast(0)
            val start = (myIdx - n / 2).coerceIn(0, (rows.size - n).coerceAtLeast(0))
            val rowH = (r.h - p - top) / n
            rows.drop(start).take(n).forEachIndexed { i, row ->
                val cy2 = top + rowH * (i + 0.5f); val me = mine(r, row.team)
                r.text(r.n(row.rank), fromStart(r, p + 10 * r.u), cy2, 10 * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
                MatchR.crest(r, MatchRepo.Side(row.team, row.logo, "", true), fromStart(r, p + 30 * r.u), cy2, min(rowH * 0.32f, 10 * r.u))
                r.text(MatchRepo.name(row.team, r.ar), fromStart(r, p + 46 * r.u), cy2, 10.5f * r.u, if (me) r.accent else r.c1, r.sansBold, al(r), maxW = r.w * 0.5f)
                r.text(r.n(row.pts), fromStart(r, r.w - p - 12 * r.u), cy2, 10.5f * r.u, r.c1, r.sansBold, Paint.Align.CENTER)
            }
        } else {
            val ev = LeagueRepo.events(MatchRepo.slugOf(m.comp, team(r).league), m.id, false)
            if (ev.isNotEmpty()) eventRows(r, ev, top, r.h - p)
            else r.text(r.t("The table shows after the first update", "الجدول هيظهر بعد أول تحديث"), r.w / 2, (top + r.h) / 2, 9.5f * r.u, r.c2, r.sansBold, Paint.Align.CENTER)
        }
    }

    // ============================================================================================ my matches
    /** The next match and the last two, in any competition (league, cup, Europe), each with its competition. */
    fun fixtures(r: RenderCtx) {
        kick(r)
        val d = MatchR.data(r); val t = d.team; val p = r.pad
        val list = listOfNotNull(d.next?.let { it to true }) + d.last.filter { it.done || it.live }.take(2).map { it to false }
        if (list.isEmpty()) return empty(r, "No matches yet", "مفيش ماتشات لسه")
        val headH = 20 * r.u
        MatchR.crest(r, MatchRepo.Side(t.en, t.badge, "", true), fromStart(r, p + 8 * r.u), p + 8 * r.u, 8 * r.u)
        r.text(t.name(r.ar), fromStart(r, p + 22 * r.u), p + 8 * r.u, 11 * r.u * r.s2, r.c1, r.sansBold, al(r), maxW = r.w * 0.6f)
        val rowH = (r.h - p - headH - p) / list.size
        list.forEachIndexed { i, (m, isNext) ->
            val top = p + headH + rowH * i; val cy = top + rowH * 0.5f
            val card = RectF(p - 3 * r.u, top + 2 * r.u, r.w - p + 3 * r.u, top + rowH - 2 * r.u)
            r.canvas.drawRoundRect(card, 10 * r.u, 10 * r.u, r.fillPaint(withAlpha(if (isNext) r.accent else r.c1, if (isNext) 34 else 14)))
            val home = mine(r, m.home.name) || m.home.name.contains(t.en, true); val opp = if (home) m.away else m.home
            val rad = min(rowH * 0.27f, 13 * r.u)
            MatchR.crest(r, opp, fromStart(r, p + 6 * r.u + rad), cy, rad)
            val nx = fromStart(r, p + 14 * r.u + rad * 2)
            val comp = MatchRepo.compLabel(m.comp, r.ar)
            val label = (if (isNext) r.t("Next", "الجاي") else r.t("Result", "نتيجة")) + (if (comp.isNotBlank()) " · $comp" else "")
            r.text(MatchRepo.name(opp.name, r.ar), nx, cy - 5 * r.u, 11 * r.u * r.s1, r.c1, r.sansBold, al(r), maxW = r.w * 0.44f)
            r.text(label + " · " + (if (home) r.t("Home", "أرض") else r.t("Away", "خارج")), nx, cy + 8 * r.u, 8.5f * r.u, if (isNext) r.accent else r.c2, r.sansBold, al(r), maxW = r.w * 0.5f)
            if (isNext && !m.live) {
                val k = MatchR.kickoff(r, m)
                r.text(k.substringAfter(" · "), fromStart(r, r.w - p - 2 * r.u), cy - 5 * r.u, 12 * r.u, r.c1, r.sansBold, ral(r))
                r.text(k.substringBefore(" · "), fromStart(r, r.w - p - 2 * r.u), cy + 8 * r.u, 8.5f * r.u, r.c2, r.sansBold, ral(r))
            } else {
                val my = if (home) m.home else m.away
                val res = (my.score.toIntOrNull() ?: 0) - (opp.score.toIntOrNull() ?: 0)
                val (ch, col) = when { m.live -> r.t("LIVE", "مباشر") to 0xFFFF3B30.toInt(); res > 0 -> r.t("W", "ف") to 0xFF34C759.toInt(); res < 0 -> r.t("L", "خ") to 0xFFE5484D.toInt(); else -> r.t("D", "ت") to 0xFFD6A419.toInt() }
                val bw = if (m.live) 30 * r.u else 20 * r.u
                val bx = fromStart(r, r.w - p - 2 * r.u - bw / 2)
                r.canvas.drawRoundRect(RectF(bx - bw / 2, cy - 9 * r.u, bx + bw / 2, cy + 9 * r.u), 6 * r.u, 6 * r.u, r.fillPaint(col))
                r.text(ch, bx, cy, (if (m.live) 8.5f else 10.5f) * r.u, Color.WHITE, r.sansBold, Paint.Align.CENTER)
                r.text("${r.n(my.score)} - ${r.n(opp.score)}", fromStart(r, r.w - p - bw - 30 * r.u), cy, 13 * r.u, r.c1, r.sansBold, Paint.Align.CENTER)
            }
        }
    }
}
