@file:Suppress("unused")
package zdraw

import zcompat.*
import java.io.File

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.smrh.zujaj.catalog.Cat
import com.smrh.zujaj.catalog.Catalog
import com.smrh.zujaj.catalog.Shape
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.model.Tap
import com.smrh.zujaj.model.WidgetConfig
import com.smrh.zujaj.remote.Flags
import com.smrh.zujaj.render.Hands
import com.smrh.zujaj.render.HitAction
import com.smrh.zujaj.render.LiveAnalog
import com.smrh.zujaj.render.LiveChrono
import com.smrh.zujaj.render.LiveSpin
import com.smrh.zujaj.render.Renderer
import com.smrh.zujaj.widget.Scheduler
import com.smrh.zujaj.widget.WidgetActions
import com.smrh.zujaj.widget.WidgetParts
import com.smrh.zujaj.widget.WidgetUpdater
import com.smrh.zujaj.catalog.Upd
import kotlin.native.runtime.GC
import kotlinx.cinterop.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import platform.darwin.*
import kotlinx.coroutines.withTimeoutOrNull

/** What the WidgetKit extension asks for. */
class DesignInfo(val id: String, val name: String, val size: String, val section: String, val style: String)
/** A button on the picture, in points. [url] opens something; otherwise [cmd] runs inside the widget. */
class HitInfo(val x: Double, val y: Double, val w: Double, val h: Double, val url: String?, val cmd: String, val arg: String)
class ShotInfo(val at: Double, val file: String)
class PlanInfo(val shots: List<ShotInfo>, val hits: List<HitInfo>, val tapUrl: String, val reloadAt: Double, val name: String, val back: String?)

object ZujajDrawing {
    private var up = false
    private val ctx get() = Host.context
    private fun start(scale: Double) {
        Host.density = scale.toFloat(); if (up) return; up = true; GC.autotune = false; GC.targetHeapBytes = 6L * 1024 * 1024
        val base = used()
        ZujajMain.basics(); ZujajMain.screen(); Host.density = scale.toFloat(); Host.pictureCache = 2 * 1024 * 1024; Prefs.init(ctx); com.smrh.zujaj.ads.AdUnlock.init(ctx); Flags.cached(); Host.testing = Prefs.getString("ios_test") == "1"; note("start, $base before")
    }
    /** The kinds in the widget gallery, by number: which designs each offers. 0 = all of them. */
    private val groups: List<Set<Cat>?> = listOf(null, setOf(Cat.CLOCK, Cat.DIGITAL, Cat.LIVE), setOf(Cat.DATE, Cat.CALLI, Cat.COUNTERS), setOf(Cat.PRAYER, Cat.ISLAMIC), setOf(Cat.WEATHER), setOf(Cat.SPORT),
        setOf(Cat.PHOTO, Cat.QUOTES, Cat.PEOPLE), setOf(Cat.SYSTEM, Cat.TOOLS, Cat.MEDIA, Cat.HABITS, Cat.NOTES, Cat.FOCUS, Cat.SEARCH, Cat.APPS))
    /** Every design a widget can show: "s…" = saved by the user, "c…" = ready-made. */
    fun designs(group: Int): List<DesignInfo> {
        start(3.0); val ar = Prefs.isArabicUi; val g = groups[group]
        val mine = WidgetUpdater.mine(ctx).reversed().mapNotNull { id -> Prefs.widgetConfig(id)?.let { c -> Catalog.byId(c.styleId) }?.takeIf { g == null || it.cat in g }?.let { DesignInfo("s$id", it.name(ar), size(it), if (ar) "تصميماتي" else "My designs", it.id) } }
        return mine + Cat.entries.filter { g == null || it in g }.flatMap { c -> Flags.visible().filter { it.cat == c }.map { DesignInfo("c${it.id}", it.name(ar), size(it), if (ar) c.ar else c.en, it.id) } }
    }
    private fun size(st: com.smrh.zujaj.catalog.WidgetStyle) = com.smrh.zujaj.ui.iosSize(st.shape) + if (Flags.locked(st)) " · Pro" else ""
    fun find(ids: List<String>): List<DesignInfo> { val all = designs(0).associateBy { it.id }; return ids.mapNotNull { all[it] } }

    /** The design to show: the chosen one, else the one the app says for this size, else a ready-made one. */
    private fun pick(id: String, group: Int, family: Int): Pair<Int, WidgetConfig> {
        fun ready(style: String) = WidgetUpdater.readyId(style).let { it to (Prefs.widgetConfig(it) ?: Catalog.byId(style)!!.defaultConfig()) }
        if (id.startsWith("s")) id.drop(1).toIntOrNull()?.let { i -> Prefs.widgetConfig(i)?.takeIf { Catalog.byId(it.styleId) != null }?.let { return i to it } }
        if (id.startsWith("c") && Catalog.byId(id.drop(1)) != null) return ready(id.drop(1))
        val g = groups[group]
        WidgetUpdater.shown(family, g)?.let { i -> return i to Prefs.widgetConfig(i)!! }
        val fit = Flags.visible().filter { (g == null || it.cat in g) && WidgetUpdater.familyOf(it.shape) == family }.ifEmpty { Catalog.all.filter { g == null || it.cat in g } }
        return ready((fit.filter { !Flags.locked(it) }.ifEmpty { fit }).let { l -> first.firstNotNullOfOrNull { f -> l.firstOrNull { it.id == f } } ?: l.firstOrNull { it.popular } ?: l.first() }.id)
    }
    /** what a new widget shows before anything is chosen */
    private val first = listOf("clock_classic", "digital_clock", "prayer_hub", "bubble_clock", "date_calendar", "days_elegant", "date_calendar_wide", "rose_next", "prayer_pair", "weather_small", "weather_big", "sticky_note", "quotes_custom", "battery_ring")
    private val backs = intArrayOf(0, 0, 0xFF0B0B0F.toInt(), 0xFFF6F6F8.toInt(), 0xFF2A2A33.toInt(), 0xFF12244A.toInt(), 0xFF3B1F6B.toInt(), 0xFF0F3D2E.toInt(), 0xFF4A1020.toInt(), 0xFFE7B75F.toInt(), 0)
    private val inks = intArrayOf(0, 0xFFFFFFFF.toInt(), 0xFF111116.toInt(), 0xFFE7B75F.toInt(), 0xFFFF5A5F.toInt(), 0xFF4DB5FF.toInt(), 0xFF4CD98A.toInt(), 0xFFA78BFF.toInt(), 0xFFFF7AB6.toInt(), 0xFFFF9F43.toInt())
    /** The background and colours chosen in "Edit Widget". 0 = as the design has them. */
    private fun look(c0: WidgetConfig, back: Int, ink0: Int, accent: Int): WidgetConfig {
        var c = c0
        val pale = back == 3 || back == 9; val ink = if (ink0 == 0 && pale) 2 else ink0
        c = when (back) { 0 -> c; 1 -> c.copy(bg = false); 10 -> c.copy(bg = true, fill = com.smrh.zujaj.model.Fill.GLASS); else -> c.copy(bg = true, fill = com.smrh.zujaj.model.Fill.SOLID, bgColor = backs[back], bgAlpha = 100, dayTint = false) }
        if (ink > 0) { val a = inks[ink]; val soft = (a and 0xFFFFFF) or 0xB8000000.toInt(); c = c.copy(color1 = a, color2 = soft, timeColor = a, dayColor = a, hijriColor = a, nameColor = soft, minGrad = false, hourGrad = false, dayGrad = false, gradTime = false) }
        if (accent > 0) { val a = inks[accent]; c = c.copy(accent = a, accent2 = a, nextColor = a) }
        return c
    }
    /**
     * Fresh weather and scores for this widget. Blocking, a few seconds at most, and only when the design shows any and the
     * last look is a while ago: a press on the beads must answer at once.
     */
    fun refresh(id: String, group: Int, family: Int) {
        start(3.0)
        val (wid, cfg0) = pick(id, group, family); val st = Catalog.byId(cfg0.styleId) ?: return
        if (wid < 0) WidgetUpdater.useReady(st.id)
        val match = st.id.startsWith("match_") || st.id.startsWith("sport_"); val sky = Upd.WEATHER in st.upd
        val stamp = "ios_ref_" + if (match) "m" else "w"; val now = System.currentTimeMillis()
        if (!match && !sky || now - (Prefs.getString(stamp).toLongOrNull() ?: 0L) < (if (match) 4 else 20) * 60_000L) return
        Prefs.setString(stamp, now.toString())
        runBlocking { withTimeoutOrNull(9_000) { withContext(Dispatchers.IO) {
            if (sky) runCatching { Scheduler.refreshWeatherIfNeeded(ctx) }
            if (match) { runCatching { com.smrh.zujaj.data.LiveScores.poll(ctx) }; if (free() > 14) runCatching { com.smrh.zujaj.data.MatchRepo.refreshPlaced(ctx) }; GC.collect(); if (free() > 14) runCatching { com.smrh.zujaj.data.LeagueRepo.refreshPlaced(ctx) } }
        } } }
        GC.collect(); note("refresh")
    }
    /** iOS stops a widget that uses more than about 30 MB: megabytes in use, and still free (a lot on the simulator) */
    private fun <T> memory(b: (task_vm_info_data_t) -> T): T = memScoped { val i = alloc<task_vm_info_data_t>(); val c = alloc<UIntVar>(); c.value = (sizeOf<task_vm_info_data_t>() / 4).toUInt(); task_info(mach_task_self_, TASK_VM_INFO.toUInt(), i.ptr.reinterpret(), c.ptr); b(i) }
    private fun used(): Long = memory { it.phys_footprint.toLong() shr 20 }
    private fun free(): Long = memory { it.limit_bytes_remaining.toLong() shr 20 }.let { if (it <= 0L) 999 else it }
    /** Lets go of everything kept for a next picture, and gives the freed pages back to iOS. */
    private fun tidy() {
        android.graphics.forgetText(); com.smrh.zujaj.render.Fonts.drop(); com.smrh.zujaj.data.MatchRepo.drop(); GC.collect(); GC.collect()
        org.jetbrains.skia.Graphics.purgeAllCaches()
    }
    private fun note(what: String) { if (Host.testing) platform.Foundation.NSLog("ZUJAJ $what: ${used()} MB used, ${free()} free") }

    private fun moving(st: com.smrh.zujaj.catalog.WidgetStyle, cfg: WidgetConfig): Boolean {
        // drawn once now and once a minute later: a design that differs carries the time
        fun hash(a: Long): Int { Clock.ahead = a; val r = Renderer.renderFitted(ctx, cfg, st.shape.dw, st.shape.dh, 0.6f, bake = true); bakeLives(r, st.shape.dw); val px = IntArray(r.bitmap.width * r.bitmap.height); r.bitmap.getPixels(px, 0, r.bitmap.width, 0, 0, r.bitmap.width, r.bitmap.height); r.bitmap.recycle(); Clock.ahead = 0; return px.contentHashCode() }
        return try { val left = 60_000 - System.currentTimeMillis() % 60_000; hash(left + 500) != hash(left + 60_500) } finally { Clock.ahead = 0 }
    }
    /** Hands and spinning shapes are drawn by the phone on Android; here they go into the picture. */
    private fun bakeLives(r: com.smrh.zujaj.render.RenderResult, wDp: Float) {
        val c = Canvas(r.bitmap)
        for (l in r.lives) when (l) {
            is LiveAnalog -> { val z = java.time.ZonedDateTime.now().let { n -> l.zone?.takeIf { it.isNotBlank() }?.let { n.withZoneSameInstant(java.time.ZoneId.of(it)) } ?: n }; Hands.drawAt(c, l.rect, l.hands.copy(seconds = false), z.hour, z.minute, 0) }
            else -> {}
        }
    }
    fun arabic(): Boolean { start(3.0); return Prefs.isArabicUi }

    /** Draws the coming hour (one picture a minute for clocks, one for the rest) into files the widget shows. */
    fun plan(id: String, group: Int, family: Int, w: Double, h: Double, scale: Double, slot: String, only: Boolean, spot: Int, back: Int, ink: Int, accent: Int): PlanInfo? {
        start(scale)
        val (wid, saved) = pick(id, group, family); val own = look(saved, back, ink, accent)
        val st = Catalog.byId(own.styleId)!!; val ar = Prefs.isArabicUi
        // the card gets the corners iOS cuts
        val u = minOf(w / st.shape.dw, h / st.shape.dh)
        val cfg = own.copy(corner = (24 / u).toInt().coerceIn(12, 40).coerceAtMost(maxOf(own.corner, 20)))
        val dir = File("/zujaj/cache/w_$slot").also { it.mkdirs() }
        val stamp = System.currentTimeMillis()
        // the last drawing never finished: iOS stopped it for memory, so draw smaller this time
        val busy = File(dir, "busy"); val lv = File(dir, "level"); var level = runCatching { lv.readText().trim().toInt() }.getOrDefault(0)
        if (busy.exists() && stamp - busy.lastModified() > 5_000) { level = (level + 1).coerceAtMost(3); lv.writeText(level.toString()) }
        busy.writeText("1")
        // a widget that shows nothing yet (just added or changed) gets its first minutes quickly, the full hour comes at the next turn
        val fresh = !only && dir.listFiles()?.none { it.name.endsWith("_1.png") && stamp - it.lastModified() < 3 * 3600_000L } != false
        val old = dir.listFiles()?.filter { stamp - it.lastModified() > 3 * 3600_000L }
        old?.forEach { it.delete() }
        val locked = Flags.locked(st)
        val moves = !locked && !only && moving(st, cfg)
        val shots = ArrayList<ShotInfo>(); var hits: List<HitInfo> = emptyList()
        val n = if (only) 1 else if (moves) (if (family == 2) 40 else 60) / (1 + level) else 1
        val dens = scale.toFloat().coerceAtMost(if (family == 2) (if (moves) 2f else 2.4f) else if (moves) 2.5f else 3f) * floatArrayOf(1f, 0.8f, 0.6f, 0.45f)[level]
        val begun = monotonic()
        // a slow phone gets a shorter timeline rather than a late one
        for (i in 0 until n) if (i < 3 || monotonic() - begun < (if (fresh) 1_500_000_000L else 9_000_000_000L)) kotlinx.cinterop.autoreleasepool {
            val at = if (i == 0) stamp else (stamp / 60_000 + i) * 60_000 + 20
            Clock.ahead = at - stamp + if (i == 0) 0 else 30
            try {
                var r = Renderer.renderFitted(ctx, cfg, w.toFloat(), h.toFloat(), dens, bake = true)
                bakeLives(r, w.toFloat())
                val pic = if (locked) WidgetParts.lockedPicture(ctx, r.bitmap) else r.bitmap
                val f = File(dir, "${stamp}_$i.png"); f.writeBytes(pic.encode(Bitmap.CompressFormat.PNG, 100)!!)
                shots += ShotInfo(at / 1000.0, f.real)
                if (i == 0 && !locked) hits = r.hits.map { hit -> val b = hit.rect; val k = r.scale; info(b.left / k, b.top / k, b.width() / k, b.height() / k, hit.action, wid) }
                if (pic !== r.bitmap) pic.recycle(); r.bitmap.recycle(); r.fx?.recycle()
            } finally { Clock.ahead = 0 }
            if (i % 4 == 0) GC.collect(); if (i % 20 == 0) note("shot $i of $n ${cfg.styleId}")
        }
        busy.delete(); GC.collect(); if (shots.size > 9 && level > 0) { val ok = File(dir, "ok"); val c = (runCatching { ok.readText().trim().toInt() }.getOrDefault(0) + 1) % 20; ok.writeText("$c"); if (c == 0) lv.writeText("${level - 1}") }
        note("${shots.size} shots in ${(monotonic() - begun) / 1_000_000} ms"); tidy(); note("done")
        // redraw: at the end of the drawn minutes; for the rest when their data gets old or a prayer begins
        val next = runCatching { com.smrh.zujaj.data.PrayerRepo.today().next.time + 1000 }.getOrDefault(Long.MAX_VALUE)
        val midnight = java.time.LocalDate.now().plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() + 1000
        val live = cfg.styleId.startsWith("match_") || cfg.styleId.startsWith("sport_")
        val hot = live && runCatching { com.smrh.zujaj.data.LiveScores.nextCheck(ctx) }.getOrNull()?.let { it - stamp < 60_000 } == true
        val every = when { hot -> 5; live -> 30; Upd.SYSTEM in st.upd -> 20; Upd.WEATHER in st.upd -> 40; else -> 120 } * 60_000L
        val re = if (moves) minOf(stamp + (shots.size - 2).coerceAtLeast(1) * 60_000L, stamp + maxOf(every, 30 * 60_000L)) else minOf(stamp + every, next, midnight)
        return PlanInfo(shots, hits, if (locked) "zujaj://open/paywall" else tap(cfg, st, wid), re / 1000.0, st.name(ar), if (spot > 0 && family < 3) behind(spot, family, w, h, dir, stamp) else null)
    }

    /** Where a widget sits on this iPhone's Home Screen: the first row's top and the step between rows, in points, by screen height in pixels. */
    private val rows = mapOf(2556 to (90.0 to 196.0), 2532 to (77.0 to 196.0), 2796 to (84.0 to 212.0), 2778 to (82.0 to 212.0), 2688 to (76.0 to 210.0), 1792 to (79.5 to 210.0), 2436 to (71.0 to 190.0))
    /** The piece of the user's screenshot behind the widget. spot: 1…6 = the six small places, row by row. */
    private fun behind(spot: Int, family: Int, w: Double, h: Double, dir: File, stamp: Long): String? = runCatching {
        val b = Bitmap.fromEncoded(File("/zujaj/files/ios_wall.jpg").takeIf { it.exists() }?.readBytes() ?: return null) ?: return null
        val k = b.width / (Host.widthPx / Host.density).toDouble().let { if (it > 200) it else 393.0 }
        val wide = b.width / k; val row = (spot - 1) / 2; val right = spot % 2 == 0
        val small = if (family == 0) w else (w - 22) / 2; val left = (wide - (small * 2 + 22)) / 2
        val (top, step) = rows[Host.heightPx] ?: (b.height / k * 0.105 to small + 40)
        val x = (if (family == 0 && right) wide - left - w else left) + (Prefs.getString("ios_dx").toIntOrNull() ?: 0)
        val y = top + step * (if (family == 2) minOf(row, 1) else row) + (Prefs.getString("ios_dy").toIntOrNull() ?: 0)
        val out = Bitmap.createBitmap((w * 3).toInt(), (h * 3).toInt(), Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(b, android.graphics.Rect((x * k).toInt(), (y * k).toInt(), ((x + w) * k).toInt(), ((y + h) * k).toInt()), RectF(0f, 0f, out.width.toFloat(), out.height.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        b.recycle(); val f = File(dir, "${stamp}_back.jpg"); f.writeBytes(out.encode(Bitmap.CompressFormat.JPEG, 90)!!); out.recycle(); f.real
    }.getOrNull()
    private fun go(u: String) = "zujaj://go?u=" + java.net.URLEncoder.encode(u, "UTF-8")
    private fun tap(cfg: WidgetConfig, st: com.smrh.zujaj.catalog.WidgetStyle, id: Int): String = when (cfg.tap) {
        Tap.OPEN_APP -> cfg.tapApp?.let { go(it.pkg) } ?: "zujaj://edit/$id"
        Tap.EDIT, Tap.NONE -> "zujaj://edit/$id"
        Tap.DEFAULT -> when (st.cat) { Cat.CLOCK, Cat.DIGITAL -> go("clock-alarm://"); Cat.DATE -> go("calshow://"); Cat.MEDIA -> go("music://"); Cat.WEATHER, Cat.PRAYER, Cat.ISLAMIC -> "zujaj://open/settings"; else -> "zujaj://edit/$id" }
    }
    private fun info(x: Float, y: Float, w: Float, h: Float, a: HitAction, id: Int): HitInfo {
        var url: String? = null; var cmd = ""; var arg = ""
        when (a) {
            is HitAction.App -> url = go(a.app.pkg)
            is HitAction.Contact -> url = go(WidgetUpdater.contactUrl(a.contact))
            is HitAction.Launch -> url = a.intent.url()?.let { go(it) } ?: "zujaj://edit/$id"
            is HitAction.Cmd -> if (a.cmd in WidgetActions.handled || a.cmd == "media" && a.arg != "open" && !a.arg.startsWith("vol")) { cmd = a.cmd; arg = a.arg } else url = when (a.cmd) { "tutorial" -> "zujaj://open/tutorial"; "media" -> if (Music.allowed()) go("music://") else "zujaj://open/media_access"; "torch" -> "zujaj://torch"; else -> "zujaj://edit/$id" }
        }
        return HitInfo(x.toDouble(), y.toDouble(), w.toDouble(), h.toDouble(), url, cmd, if (cmd.isEmpty()) "" else "$id|$arg")
    }
    /** A button inside the widget was pressed. */
    fun press(cmd: String, arg: String) { start(3.0); val (id, a) = arg.split('|', limit = 2); if (cmd == "lockbead") { Prefs.setString("lock_beads", if (a == "0") "0" else "${beads() + 1}"); return }; if (cmd == "media") { Music.command(a); return }; WidgetActions.run(id.toInt(), cmd, a) }

    // ------------------------------------------------------------------------------------------------ the lock screen
    private fun beads() = Prefs.getString("lock_beads").toIntOrNull() ?: 0
    private fun clock(t: Long, ar: Boolean): String { val z = java.time.Instant.ofEpochMilli(t).atZone(java.time.ZoneId.systemDefault()); val m = z.minute.toString().padStart(2, '0'); return if (Host.is24h) "${z.hour}:$m" else "${(z.hour + 11) % 12 + 1}:$m " + if (ar) (if (z.hour < 12) "ص" else "م") else if (z.hour < 12) "AM" else "PM" }
    fun clubs(): List<ClubInfo> { start(3.0); val ar = Prefs.isArabicUi; return com.smrh.zujaj.data.MatchRepo.teams.mapIndexed { i, t -> ClubInfo(i, t.name(ar)) } }
    private fun badge(url: String, n: String): String? = runCatching {
        val b = com.smrh.zujaj.data.MatchRepo.logo(ctx, url, fetch = true) ?: return null; val s = Bitmap.createScaledBitmap(b, 96, 96, true)
        val f = File("/zujaj/cache/lock_$n.png"); f.writeBytes(s.encode(Bitmap.CompressFormat.PNG, 100)!!); f.real }.getOrNull()

    /** The words and numbers of a lock-screen widget at the moment [at] (seconds); Swift lays them out with the system's own type. kind: see Lock.swift. opt: the event or club. */
    fun lock(kind: Int, opt: Int, at: Double): LockInfo {
        start(3.0); val ar = Prefs.isArabicUi; val t = { en: String, a: String -> if (ar) a else en }
        val real = System.currentTimeMillis(); val now = maxOf(real, (at * 1000).toLong()); Clock.ahead = now - real
        val zone = java.time.ZoneId.systemDefault(); val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        fun start(d: java.time.LocalDate) = d.atStartOfDay(zone).toInstant().toEpochMilli()
        val midnight = start(today.plusDays(1)) + 1000
        try {
            return when (kind) {
                0, 1 -> {
                    val d = com.smrh.zujaj.data.PrayerRepo.today(now); val n = d.next
                    val rows = d.five.map { LockRow(if (ar) it.ar else it.en, clock(it.time, ar).removeSuffix(" ص").removeSuffix(" م").removeSuffix(" AM").removeSuffix(" PM"), it.key == n.key && it.time >= now) }
                    LockInfo(if (ar) n.ar else n.en, clock(n.time, ar), Prefs.cityName, "", d.progress.toDouble(), d.prev.time / 1000.0, n.time / 1000.0, "moon.stars.fill", rows, null, null, n.time / 1000.0 + 1, "zujaj://open/cat:PRAYER", ar)
                }
                2 -> { val h = com.smrh.zujaj.data.Calendars.hijri(today); val c = com.smrh.zujaj.data.Calendars
                    LockInfo(c.dayName(today, ar), "${today.dayOfMonth}", c.monthName(today.monthValue, ar), "${h.day} ${c.hijriMonth(h.month, ar)} ${h.year}", 0.0, 0.0, 0.0, "calendar", emptyList(), null, null, midnight / 1000.0, "zujaj://open/cat:DATE", ar) }
                3 -> { val b = beads(); val names = listOf(t("Subhan Allah", "سبحان الله"), t("Alhamdulillah", "الحمد لله"), t("Allahu Akbar", "الله أكبر"))
                    LockInfo(names[(b / 33) % 3], "${b % 33}", t("Total $b", "المجموع $b"), "", (b % 33) / 33.0, 0.0, 0.0, "circle.hexagonpath", emptyList(), null, null, 0.0, "zujaj://open/cat:ISLAMIC", ar) }
                4 -> {
                    var w = com.smrh.zujaj.data.WeatherRepo.main()
                    if (w == null || real - w.updated > 25 * 60_000L) { runBlocking { withTimeoutOrNull(9_000) { withContext(Dispatchers.IO) { runCatching { Scheduler.refreshWeatherIfNeeded(ctx) } } } }; w = com.smrh.zujaj.data.WeatherRepo.main() }
                    val f = { x: Double -> com.smrh.zujaj.data.WeatherRepo.fmt(x) }
                    if (w == null) LockInfo(Prefs.cityName, "–", t("No connection", "مفيش نت"), "", 0.0, 0.0, 0.0, "cloud.fill", emptyList(), null, null, now / 1000.0 + 600, "zujaj://open/cat:WEATHER", ar)
                    else LockInfo(w.city.ifBlank { Prefs.cityName }, f(w.temp), com.smrh.zujaj.data.WeatherRepo.condName(w.cond, ar), "↑${f(w.hi)}  ↓${f(w.lo)}", ((w.temp - w.lo) / (w.hi - w.lo).coerceAtLeast(1.0)).coerceIn(0.0, 1.0), 0.0, 0.0,
                        when (w.cond) { com.smrh.zujaj.data.Cond.CLEAR -> if (w.night) "moon.stars.fill" else "sun.max.fill"; com.smrh.zujaj.data.Cond.PARTLY -> if (w.night) "cloud.moon.fill" else "cloud.sun.fill"; com.smrh.zujaj.data.Cond.RAIN -> "cloud.rain.fill"; com.smrh.zujaj.data.Cond.SNOW -> "cloud.snow.fill"; com.smrh.zujaj.data.Cond.STORM -> "cloud.bolt.rain.fill"; com.smrh.zujaj.data.Cond.FOG -> "cloud.fog.fill"; else -> "cloud.fill" },
                        emptyList(), null, null, now / 1000.0 + 40 * 60, "zujaj://open/cat:WEATHER", ar)
                }
                5 -> {
                    val repo = com.smrh.zujaj.data.MatchRepo
                    val team = if (opt >= 0) repo.team(opt) else WidgetUpdater.allIds(ctx).reversed().mapNotNull { Prefs.widgetConfig(it) }.firstOrNull { it.styleId.startsWith("match_") }?.let { repo.teamOf(it) } ?: repo.teams.firstOrNull { it.en == "Barcelona" } ?: repo.team(0)
                    if (repo.stale(team)) runBlocking { withTimeoutOrNull(12_000) { withContext(Dispatchers.IO) { runCatching { repo.refresh(ctx, team) } } } }
                    val m = repo.cached(team)?.focus
                    if (m == null) LockInfo(team.name(ar), "–", t("No match yet", "مفيش ماتش لسه"), "", 0.0, 0.0, 0.0, "soccerball", emptyList(), badge(team.badge, "h"), null, now / 1000.0 + 1800, "zujaj://open/cat:SPORT", ar)
                    else {
                        val d = java.time.Instant.ofEpochMilli(m.time).atZone(zone).toLocalDate(); val left = java.time.temporal.ChronoUnit.DAYS.between(today, d)
                        val day = when { m.live -> m.clock.ifBlank { t("Live", "مباشر") }; m.done -> t("Full time", "انتهت"); left == 0L -> t("Today", "النهارده"); left == 1L -> t("Tomorrow", "بكرة"); else -> com.smrh.zujaj.data.Calendars.dayName(d, ar) + " ${d.dayOfMonth}" }
                        val score = m.live || m.done
                        val next = when { m.live -> now + 5 * 60_000L; !m.done && m.time > now -> minOf(m.time + 60_000L, now + 3600_000L); else -> now + 30 * 60_000L }
                        LockInfo(repo.name(m.home.name, ar), if (score) "${m.home.score} - ${m.away.score}" else clock(m.time, ar), repo.name(m.away.name, ar), day, if (score) 1.0 else 0.0, 0.0, if (!score) m.time / 1000.0 else 0.0, "soccerball", emptyList(), badge(m.home.logo, "h"), badge(m.away.logo, "a"), next / 1000.0, "zujaj://open/cat:SPORT", ar)
                    }
                }
                6 -> { val len = if (today.isLeapYear()) 366 else 365; val p = today.dayOfYear.toDouble() / len
                    LockInfo("${today.year}", "${(p * 100).toInt()}%", t("${len - today.dayOfYear} days left", "فاضل ${len - today.dayOfYear} يوم"), "", p, 0.0, 0.0, "hourglass", emptyList(), null, null, midnight / 1000.0, "zujaj://open/cat:DATE", ar) }
                7 -> { val c = com.smrh.zujaj.data.Calendars
                    fun hijri(m: Int, day: Int): java.time.LocalDate { var d = today; repeat(400) { val h = c.hijri(d); if (h.month == m && h.day == day) return d; d = d.plusDays(1) }; return today }
                    val (name, d) = when (opt) { 1 -> t("Eid al-Fitr", "عيد الفطر") to hijri(10, 1); 2 -> t("Eid al-Adha", "عيد الأضحى") to hijri(12, 10); 3 -> t("New Year", "السنة الجديدة") to java.time.LocalDate.of(today.year + 1, 1, 1); else -> t("Ramadan", "رمضان") to hijri(9, 1) }
                    val left = java.time.temporal.ChronoUnit.DAYS.between(today, d)
                    LockInfo(name, "$left", t("days left", "يوم فاضل"), "${c.dayName(d, ar)} ${d.dayOfMonth} ${c.monthName(d.monthValue, ar)}", 1 - (left / 355.0).coerceIn(0.0, 1.0), 0.0, 0.0, if (opt == 3) "sparkles" else "moon.stars.fill", emptyList(), null, null, midnight / 1000.0, "zujaj://open/cat:COUNTERS", ar) }
                else -> { val b = zcompat.device()
                    LockInfo(t("Battery", "البطارية"), if (b.battery in 0..100) "${b.battery}%" else "–", if (b.charging) t("Charging", "بيشحن") else "", "", (b.battery / 100.0).coerceIn(0.0, 1.0), 0.0, 0.0, if (b.charging) "battery.100.bolt" else if (b.battery > 60) "battery.75" else if (b.battery > 30) "battery.50" else "battery.25", emptyList(), null, null, now / 1000.0 + 900, "zujaj://open/cat:SYSTEM", ar) }
            }
        } finally { Clock.ahead = 0; tidy(); note("lock $kind") }
    }
}

class ClubInfo(val id: Int, val name: String)
class LockRow(val name: String, val value: String, val on: Boolean)
class LockInfo(val title: String, val big: String, val sub: String, val foot: String, val value: Double, val from: Double, val to: Double, val icon: String, val rows: List<LockRow>, val img1: String?, val img2: String?, val reloadAt: Double, val tap: String, val arabic: Boolean)
