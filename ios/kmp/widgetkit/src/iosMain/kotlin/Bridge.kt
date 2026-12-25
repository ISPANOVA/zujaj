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
class DesignInfo(val id: Int, val name: String, val size: String)
/** A button on the picture, in points. [url] opens something; otherwise [cmd] runs inside the widget. */
class HitInfo(val x: Double, val y: Double, val w: Double, val h: Double, val url: String?, val cmd: String, val arg: String)
class ShotInfo(val at: Double, val file: String)
class PlanInfo(val shots: List<ShotInfo>, val hits: List<HitInfo>, val tapUrl: String, val reloadAt: Double, val name: String, val back: String?)

object ZujajDrawing {
    private var up = false
    private val ctx get() = Host.context
    private fun start(scale: Double) {
        Host.density = scale.toFloat(); if (up) return; up = true
        val base = used()
        ZujajMain.basics(); ZujajMain.screen(); Host.density = scale.toFloat(); Host.pictureCache = 2 * 1024 * 1024; Prefs.init(ctx); com.smrh.zujaj.ads.AdUnlock.init(ctx); Flags.cached(); Host.testing = Prefs.getString("ios_test") == "1"; note("start, $base before")
    }
    /** family: 0 small, 1 medium, 2 large, 3 the wide lock-screen one, 4 the round lock-screen one */
    private fun fits(s: Shape, family: Int) = when (family) { 0, 4 -> s == Shape.SMALL; 1, 3 -> s == Shape.WIDE || s == Shape.BANNER; else -> s == Shape.LARGE || s == Shape.XL || s == Shape.TALL }
    fun designs(): List<DesignInfo> {
        start(3.0); val ar = Prefs.isArabicUi
        return WidgetUpdater.allIds(ctx).reversed().mapNotNull { id -> Prefs.widgetConfig(id)?.let { c -> Catalog.byId(c.styleId) }?.let { DesignInfo(id, it.name(ar), com.smrh.zujaj.ui.iosSize(it.shape)) } }
    }
    /** The design to show: the chosen one, else the newest that fits this size, else the newest of all. */
    private fun pick(id: Int, family: Int): Pair<Int, WidgetConfig>? {
        fun ok(i: Int) = Prefs.widgetConfig(i)?.takeIf { Catalog.byId(it.styleId) != null }?.let { i to it }
        if (id > 0) ok(id)?.let { return it }
        val all = WidgetUpdater.allIds(ctx).reversed()
        return all.firstNotNullOfOrNull { i -> ok(i)?.takeIf { fits(Catalog.byId(it.second.styleId)!!.shape, family) } } ?: all.firstNotNullOfOrNull { ok(it) }
    }
    /**
     * Fresh weather and scores for this widget. Blocking, a few seconds at most, and only when the design shows any and the
     * last look is a while ago: a press on the beads must answer at once.
     */
    fun refresh(id: Int, family: Int) {
        start(3.0)
        val st = pick(id, family)?.let { Catalog.byId(it.second.styleId) } ?: return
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
    fun chooser(): Boolean { start(3.0); return WidgetUpdater.allIds(ctx).isEmpty() }
    fun arabic(): Boolean { start(3.0); return Prefs.isArabicUi }

    /** Draws the coming hour (one picture a minute for clocks, one for the rest) into files the widget shows. */
    fun plan(id: Int, family: Int, w: Double, h: Double, scale: Double, slot: String, only: Boolean, spot: Int): PlanInfo? {
        start(scale)
        val (wid, own) = pick(id, family) ?: return null
        val st = Catalog.byId(own.styleId)!!; val ar = Prefs.isArabicUi
        // the lock screen shows the content without its card; on the Home Screen the card gets the corners iOS cuts
        val u = minOf(w / st.shape.dw, h / st.shape.dh)
        val cfg = if (family >= 3) own.copy(bg = false, color1 = -1, color2 = 0xCCFFFFFF.toInt()) else own.copy(corner = (24 / u).toInt().coerceIn(12, 40).coerceAtMost(maxOf(own.corner, 20)))
        val dir = File("/zujaj/cache/w_$slot").also { it.mkdirs() }
        val stamp = System.currentTimeMillis()
        // the last drawing never finished: iOS stopped it for memory, so draw smaller this time
        val busy = File(dir, "busy"); val lv = File(dir, "level"); var level = runCatching { lv.readText().trim().toInt() }.getOrDefault(0)
        if (busy.exists() && stamp - busy.lastModified() > 5_000) { level = (level + 1).coerceAtMost(3); lv.writeText(level.toString()) }
        busy.writeText("1")
        val old = dir.listFiles()?.filter { stamp - it.lastModified() > 3 * 3600_000L }
        old?.forEach { it.delete() }
        val locked = Flags.locked(st)
        val moves = !locked && !only && moving(st, cfg)
        val shots = ArrayList<ShotInfo>(); var hits: List<HitInfo> = emptyList()
        val n = if (only) 1 else if (moves) (if (family == 2) 40 else 60) / (1 + level) else 1
        val dens = scale.toFloat().coerceAtMost(if (family == 2) (if (moves) 2f else 2.4f) else if (moves) 2.5f else 3f) * floatArrayOf(1f, 0.8f, 0.6f, 0.45f)[level]
        val begun = monotonic()
        // a slow phone gets a shorter timeline rather than a late one
        for (i in 0 until n) if (i < 2 || monotonic() - begun < 9_000_000_000L) kotlinx.cinterop.autoreleasepool {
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
        note("${shots.size} shots in ${(monotonic() - begun) / 1_000_000} ms"); note("done")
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
    fun press(cmd: String, arg: String) { start(3.0); val (id, a) = arg.split('|', limit = 2); if (cmd == "media") { Music.command(a); return }; WidgetActions.run(id.toInt(), cmd, a) }
}
