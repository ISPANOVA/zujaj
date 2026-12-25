package com.smrh.zujaj.widget

import android.content.Context
import zcompat.*
import android.content.Intent
import android.net.Uri
import com.smrh.zujaj.catalog.Catalog
import com.smrh.zujaj.catalog.Shape
import com.smrh.zujaj.catalog.Upd
import com.smrh.zujaj.catalog.WidgetStyle
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.data.WeatherRepo
import com.smrh.zujaj.model.ContactAction
import com.smrh.zujaj.model.ContactRef
import com.smrh.zujaj.model.WidgetConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import zcompat.Host

/**
 * On an iPhone an app can't place a widget itself: it keeps the designs the user made ("my widgets"), and every
 * widget on the Home Screen shows one of them (chosen with a long press → Edit Widget; the newest of its size by default).
 */
object WidgetUpdater {
    private const val KEY = "ios_ids"
    fun allIds(ctx: Context): List<Int> = Prefs.getString(KEY).split(',').mapNotNull { it.toIntOrNull() }
    fun add(cfg: WidgetConfig): Int {
        val ids = allIds(Host.context); val id = (ids.maxOrNull() ?: 0) + 1
        Prefs.saveWidgetConfig(id, cfg); Prefs.setString(KEY, (ids + id).joinToString(",")); Host.reloadWidgets(); return id
    }
    fun remove(id: Int) { Prefs.setString(KEY, allIds(Host.context).filter { it != id }.joinToString(",")); Prefs.deleteWidgetConfig(id); Host.reloadWidgets() }
    fun shapeOf(ctx: Context, id: Int): Shape = Prefs.widgetConfig(id)?.let { Catalog.byId(it.styleId)?.shape } ?: Shape.SMALL
    fun configFor(ctx: Context, id: Int): WidgetConfig = Prefs.widgetConfig(id) ?: Catalog.all.first().defaultConfig()

    private var pending = false
    /** WidgetKit redraws everything at once; several calls in a row become one. */
    fun updateAll(ctx: Context) {
        if (pending) return
        pending = true
        CoroutineScope(Dispatchers.Default).launch { kotlinx.coroutines.delay(300); pending = false; Host.reloadWidgets() }
    }
    fun update(ctx: Context, id: Int) = updateAll(ctx)
    fun updateWhere(ctx: Context, pred: (WidgetStyle) -> Boolean) { if (allIds(ctx).any { id -> Prefs.widgetConfig(id)?.let { Catalog.byId(it.styleId) }?.let(pred) == true }) updateAll(ctx) }
    fun updateCategory(ctx: Context, what: String) {
        val u = when (what) { "media" -> Upd.MEDIA; "weather" -> Upd.WEATHER; "prayer" -> Upd.PRAYER; "system" -> Upd.SYSTEM; else -> Upd.DAILY }
        updateWhere(ctx) { it.upd.contains(u) }
    }
    fun bakes(ctx: Context, id: Int, cfg: WidgetConfig) = false

    fun contactUrl(c: ContactRef): String {
        val digits = c.phone.filter { it.isDigit() || it == '+' }
        return when (c.action) { ContactAction.CALL, ContactAction.OPEN -> "tel:$digits"; ContactAction.SMS -> "sms:$digits"; ContactAction.WHATSAPP -> "https://wa.me/" + digits.removePrefix("+") }
    }
    fun shareIntent(ctx: Context): Intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Zujaj – glass widgets\nhttps://zujaj.pages.dev")
}

object ClockService { fun ensure(ctx: Context) {} }

object Scheduler {
    var drawnMinute = -1L
    fun exactAllowed(ctx: Context) = true
    fun askExact(ctx: Context) {}
    fun minuteTick(ctx: Context) {}
    fun liveTick(ctx: Context, fromWorker: Boolean = false) {}
    fun ensure(ctx: Context) { com.smrh.zujaj.data.Reminders.schedule() }
    fun scheduleAlarms(ctx: Context) { com.smrh.zujaj.data.Reminders.schedule() }
    fun refreshNow(ctx: Context) { CoroutineScope(Dispatchers.IO).launch { refresh(ctx) } }
    /** Weather, matches, tables: everything the saved widgets show. Blocking; used by the app and by the widgets themselves. */
    suspend fun refresh(ctx: Context, redraw: Boolean = true) {
        runCatching { com.smrh.zujaj.data.LocationRepo.refreshQuietly(ctx) }
        runCatching { refreshWeatherIfNeeded(ctx) }
        runCatching { com.smrh.zujaj.data.MatchRepo.refreshPlaced(ctx) }
        runCatching { com.smrh.zujaj.data.LeagueRepo.refreshPlaced(ctx) }
        runCatching { com.smrh.zujaj.data.LiveScores.poll(ctx) }
        if (redraw) WidgetUpdater.updateAll(ctx)
    }
    fun refreshWeatherIfNeeded(ctx: Context, force: Boolean = false) {
        val main = WeatherRepo.main()
        if (force || main == null || System.currentTimeMillis() - main.updated > 25 * 60_000L) WeatherRepo.fetch(Prefs.cityName, Prefs.lat, Prefs.lng)
        WidgetUpdater.allIds(ctx).mapNotNull { Prefs.widgetConfig(it) }.flatMap { it.cities }.distinctBy { "${it.lat},${it.lng}" }.filter { it.lat != 0.0 || it.lng != 0.0 }.forEach { c ->
            val w = WeatherRepo.cached(c.lat, c.lng)
            if (force || w == null || System.currentTimeMillis() - w.updated > 25 * 60_000L) WeatherRepo.fetch(c.name, c.lat, c.lng)
        }
    }
}
object WidgetEvents {
    var listening = false
    val added = kotlinx.coroutines.flow.MutableStateFlow<Pair<Int, String>?>(null)
    val queue = mutableListOf<String>()
}
object Oem { val brand = "Apple"; fun autoStartIntent(ctx: Context): Intent? = null; fun openAutoStart(ctx: Context) = false }

/** Button presses inside widgets (the same rules as on Android). Returns true when a small buzz is due. */
object WidgetActions {
    fun run(id: Int, cmd: String, arg: String): Boolean {
        val today = java.time.LocalDate.now().toEpochDay()
        if (cmd == "pray") return arg.toIntOrNull()?.let { com.smrh.zujaj.render.PrayerTrack.toggle(it) } ?: false
        val cfg = Prefs.widgetConfig(id) ?: return false
        var buzz = false
        val next = when (cmd) {
            "quran" -> { buzz = true; com.smrh.zujaj.render.Quran.tap(cfg).first }
            "leaf" -> cfg.copy(counter = cfg.counter + 1)
            "athkar" -> com.smrh.zujaj.render.Athkar.tap(cfg).let { (n, done) -> buzz = done; n }
            "counter", "tasbeeh" -> when (arg) { "inc" -> cfg.copy(counter = cfg.counter + 1); "dec" -> cfg.copy(counter = (cfg.counter - 1).coerceAtLeast(0)); "reset" -> cfg.copy(counter = 0); else -> cfg }
                .let { c -> if (cmd == "tasbeeh" && arg == "inc" && today !in c.days) c.copy(days = (c.days + today).takeLast(400)) else c }
                .also { buzz = cmd == "tasbeeh" && arg == "inc" && (it.goal > 0 && it.counter % it.goal == 0 || it.styleId == "sig_beads" && it.counter % 33 == 0) }
            "habit" -> { val day = arg.toLongOrNull() ?: return false; if (day > today) return false; cfg.copy(days = if (cfg.days.contains(day)) cfg.days - day else (cfg.days + day).takeLast(400)) }
            "focus" -> if (arg == "start") cfg.copy(targetMillis = System.currentTimeMillis() + cfg.goal.coerceIn(1, 180) * 60_000L) else cfg.copy(targetMillis = 0L)
            else -> return false
        }
        Prefs.saveWidgetConfig(id, next)
        return buzz
    }
    val handled = setOf("pray", "quran", "leaf", "athkar", "counter", "tasbeeh", "habit", "focus")
}
