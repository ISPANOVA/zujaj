package com.smrh.zujaj.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Bundle
import android.widget.Toast
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.smrh.zujaj.data.MediaRepo
import com.smrh.zujaj.data.PrayerRepo
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.data.WeatherRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

open class BaseProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        Prefs.init(context)
        appWidgetIds.forEach { runCatching { WidgetUpdater.update(context, it) } }
        Scheduler.ensure(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        Prefs.init(context)
        runCatching { WidgetUpdater.update(context, appWidgetId) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        Prefs.init(context)
        appWidgetIds.forEach { Prefs.deleteWidgetConfig(it) }
    }

    override fun onEnabled(context: Context) {
        Prefs.init(context)
        Scheduler.ensure(context)
    }
}

class SmallProvider : BaseProvider()
class WideProvider : BaseProvider()
class BannerProvider : BaseProvider()
class LargeProvider : BaseProvider()
class TallProvider : BaseProvider()
class XlProvider : BaseProvider()

/** Receives the launcher callback after requestPinAppWidget succeeded. */
class PinReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Prefs.init(context)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        val token = intent.getStringExtra("token")
        if (id == -1) return
        Prefs.takePending(token)?.let { Prefs.saveWidgetConfig(id, it); com.smrh.zujaj.remote.Stats.widgetAdded(it.styleId); com.smrh.zujaj.ui.ReviewAsk.noteWidgetAdded() }
        runCatching { WidgetUpdater.update(context, id) }
        ClockService.ensure(context)
        Scheduler.liveTick(context)
        // the app shows its own "added" sheet when it is open; otherwise a short toast
        val style = Prefs.widgetConfig(id)?.styleId ?: ""
        if (WidgetEvents.listening) WidgetEvents.added.value = id to style
        else Toast.makeText(context, if (Prefs.isArabicUi) "تمت إضافة الويدجت ✓" else "Widget added ✓", Toast.LENGTH_SHORT).show()
    }
}

/** Button presses inside widgets. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Prefs.init(context)
        val id = intent.getIntExtra("id", -1)
        val cmd = intent.getStringExtra("cmd") ?: return
        val arg = intent.getStringExtra("arg") ?: ""
        when (cmd) {
            "media" -> {
                when (arg) {
                    "vol_up", "vol_down" -> {
                        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, if (arg == "vol_up") AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                    }
                    else -> {
                        if (!MediaRepo.hasAccess(context)) {
                            context.startActivity(WidgetUpdater.appMain(context, "media_access").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            return
                        }
                        MediaRepo.command(context, arg)
                    }
                }
                if (id != -1) runCatching { WidgetUpdater.update(context, id) }
            }
            "quran" -> {
                val cfg = Prefs.widgetConfig(id) ?: return
                val (next, khatma) = com.smrh.zujaj.render.Quran.tap(cfg)
                Prefs.saveWidgetConfig(id, next)
                vibrate(context)
                if (khatma) android.widget.Toast.makeText(context, if (Prefs.isArabicUi) "ختمة مباركة ✓" else "Khatma complete ✓", android.widget.Toast.LENGTH_LONG).show()
                WidgetUpdater.update(context, id)
            }
            "pray" -> {
                val i = arg.toIntOrNull() ?: return
                if (com.smrh.zujaj.render.PrayerTrack.toggle(i)) vibrate(context)
                // every tracker on the screen shows the same day
                WidgetUpdater.allIds(context).filter { Prefs.widgetConfig(it)?.styleId == "sig_tracker" }.forEach { WidgetUpdater.update(context, it) }
            }
            "leaf" -> {
                val cfg = Prefs.widgetConfig(id) ?: return
                Prefs.saveWidgetConfig(id, cfg.copy(counter = cfg.counter + 1))
                WidgetUpdater.update(context, id)
            }
            "athkar" -> {
                val cfg = Prefs.widgetConfig(id) ?: return
                val (next, finishedOne) = com.smrh.zujaj.render.Athkar.tap(cfg)
                Prefs.saveWidgetConfig(id, next)
                if (finishedOne) vibrate(context)
                WidgetUpdater.update(context, id)
            }
            "counter", "tasbeeh" -> {
                val cfg = Prefs.widgetConfig(id) ?: return
                val next = when (arg) {
                    "inc" -> cfg.copy(counter = cfg.counter + 1)
                    "dec" -> cfg.copy(counter = (cfg.counter - 1).coerceAtLeast(0))
                    "reset" -> cfg.copy(counter = 0)
                    else -> cfg
                }.let { c -> if (cmd == "tasbeeh" && arg == "inc") { val d = LocalDate.now().toEpochDay(); if (d in c.days) c else c.copy(days = (c.days + d).takeLast(400)) } else c }
                Prefs.saveWidgetConfig(id, next)
                if (cmd == "tasbeeh" && arg == "inc" && next.goal > 0 && next.counter % next.goal == 0) vibrate(context)
                // prayer beads: a short buzz at every 33
                else if (cmd == "tasbeeh" && arg == "inc" && next.styleId == "sig_beads" && next.counter % 33 == 0) vibrate(context)
                WidgetUpdater.update(context, id)
            }
            "habit" -> {
                val cfg = Prefs.widgetConfig(id) ?: return
                val day = arg.toLongOrNull() ?: return
                if (day > LocalDate.now().toEpochDay()) return
                val days = if (cfg.days.contains(day)) cfg.days - day else (cfg.days + day).takeLast(400)
                Prefs.saveWidgetConfig(id, cfg.copy(days = days))
                WidgetUpdater.update(context, id)
            }
            "torch" -> toggleTorch(context)
            "ringer" -> {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val target = when (arg) {
                    "silent" -> AudioManager.RINGER_MODE_SILENT
                    "vibrate" -> AudioManager.RINGER_MODE_VIBRATE
                    "normal" -> AudioManager.RINGER_MODE_NORMAL
                    else -> when (am.ringerMode) { AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE; AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT; else -> AudioManager.RINGER_MODE_NORMAL }
                }
                val ok = runCatching { am.ringerMode = target }.isSuccess && am.ringerMode == target
                if (!ok) {
                    // silent needs "Do not disturb" access on newer Android
                    runCatching { context.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    Toast.makeText(context, if (Prefs.isArabicUi) "اسمح لزجاج بالوصول لوضع عدم الإزعاج" else "Allow Zujaj Do Not Disturb access", Toast.LENGTH_LONG).show()
                }
                WidgetUpdater.updateAll(context)
            }
            "focus" -> {
                val cfg = Prefs.widgetConfig(id) ?: return
                val next = if (arg == "start") cfg.copy(targetMillis = System.currentTimeMillis() + cfg.goal.coerceIn(1, 180) * 60_000L) else cfg.copy(targetMillis = 0L)
                Prefs.saveWidgetConfig(id, next)
                WidgetUpdater.update(context, id)
            }
        }
    }

    private fun vibrate(ctx: Context) = runCatching {
        val v = if (android.os.Build.VERSION.SDK_INT >= 31)
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager).defaultVibrator
        else ctx.getSystemService(android.os.Vibrator::class.java)
        v.vibrate(android.os.VibrationEffect.createOneShot(120, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
    }

    companion object {
        @Volatile private var torchOn = false
        fun toggleTorch(ctx: Context) = runCatching {
            val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } ?: return@runCatching
            torchOn = !torchOn
            cm.setTorchMode(id, torchOn)
        }
    }
}

/** Refresh on system events and on our own alarms. */
class SystemEventsReceiver : BroadcastReceiver() {
    /** Runs network work off the main thread while Android keeps the app awake for this broadcast. */
    private fun async(work: () -> Unit) {
        val hold = goAsync()
        Thread { try { runCatching(work) } finally { runCatching { hold?.finish() } } }.start()
    }

    override fun onReceive(context: Context, intent: Intent) {
        Prefs.init(context)
        when (intent.action) {
            // a followed match is on (or about to start): read the score, redraw, look again in half a minute
            Scheduler.LIVE -> { async { com.smrh.zujaj.data.LiveScores.poll(context); Scheduler.liveTick(context) }; return }
            // every few minutes while the phone is in use, and at once when it wakes after a while
            Scheduler.FRESH -> { async { Scheduler.freshen(context) }; return }
            Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED -> WidgetUpdater.updateCategory(context, "system")
            Scheduler.MINUTE -> {
                // checked every 5 s; widgets whose time is drawn into the picture are redrawn as soon as
                // the minute changes, so even a late alarm is caught within seconds
                val minute = System.currentTimeMillis() / 60_000
                var any = false
                if (minute != Scheduler.drawnMinute) {
                    WidgetUpdater.allIds(context).forEach { id ->
                        val cfg = Prefs.widgetConfig(id) ?: return@forEach
                        if (WidgetUpdater.bakes(context, id, cfg)) { any = true; runCatching { WidgetUpdater.update(context, id) } }
                    }
                    Scheduler.drawnMinute = minute
                } else any = WidgetUpdater.allIds(context).any { id -> Prefs.widgetConfig(id)?.let { WidgetUpdater.bakes(context, id, it) } == true }
                if (any) { Scheduler.minuteTick(context); ClockService.ensure(context) }
                if (com.smrh.zujaj.data.LiveScores.due(context)) async { com.smrh.zujaj.data.LiveScores.poll(context); Scheduler.liveTick(context) }
                return
            }
            Scheduler.PRO_END -> { com.smrh.zujaj.billing.Billing.refreshPro(); WidgetUpdater.updateAll(context) }
            else -> WidgetUpdater.updateAll(context)
        }
        Scheduler.ensure(context)
        // after a restart / update: refresh location & weather right away instead of waiting for the next cycle
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) Scheduler.refreshNow(context)
    }
}

class RefreshWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        Prefs.init(applicationContext)
        Prefs.setString("last_refresh", System.currentTimeMillis().toString())
        // auto location: back after a restart, and follows the user when they travel
        if (runCatching { com.smrh.zujaj.data.LocationRepo.refreshQuietly(applicationContext) }.getOrDefault(false)) {
            Scheduler.scheduleAlarms(applicationContext); Scheduler.refreshWeatherIfNeeded(applicationContext, force = true)
        }
        Scheduler.refreshWeatherIfNeeded(applicationContext)
        runCatching { val a = com.smrh.zujaj.data.MatchRepo.refreshPlaced(applicationContext); val b = com.smrh.zujaj.data.LeagueRepo.refreshPlaced(applicationContext); if (a || b) WidgetUpdater.updateWhere(applicationContext) { it.id.startsWith("match_") || it.id.startsWith("sport_") } }
        runCatching { com.smrh.zujaj.data.Reminders.check(applicationContext) }
        runCatching { com.smrh.zujaj.data.Nudges.check(applicationContext) }
        runCatching { com.smrh.zujaj.data.Nudges.campaign(applicationContext) }
        // Pro: re-check the code and the Play subscription every few hours (without opening the app)
        val now = System.currentTimeMillis()
        if (now - Prefs.getString("pro_check").toLongOrNull().let { it ?: 0L } > 3 * 3600_000L) {
            Prefs.setString("pro_check", now.toString())
            runCatching { com.smrh.zujaj.remote.Codes.revalidate(applicationContext) }
            runCatching { com.smrh.zujaj.billing.Billing.recheck() }
        }
        com.smrh.zujaj.billing.Billing.refreshPro()
        runCatching { com.smrh.zujaj.ui.DailyWall.runIfDue(applicationContext) }
        runCatching { com.smrh.zujaj.ui.WallMatch.follow(applicationContext) }
        WidgetUpdater.updateAll(applicationContext)
        Scheduler.scheduleAlarms(applicationContext)
        Result.success()
    }
}

/** Backup of the live-score alarm, for phones that hold alarms back (or where exact alarms are not allowed). */
class LiveWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        Prefs.init(applicationContext)
        runCatching { com.smrh.zujaj.data.LiveScores.poll(applicationContext) }
        Scheduler.liveTick(applicationContext, fromWorker = true)
        Result.success()
    }
}

object Scheduler {
    const val LIVE = "com.smrh.zujaj.LIVE"
    const val FRESH = "com.smrh.zujaj.FRESH"

    private fun alarm(ctx: Context, code: Int, action: String) = PendingIntent.getBroadcast(ctx, code, Intent(ctx, SystemEventsReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Arms the next live-score check. Non-waking: with the screen off it waits, and fires as soon as the phone wakes. */
    fun liveTick(ctx: Context, fromWorker: Boolean = false) = runCatching {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarm(ctx, 10, LIVE)
        val t = com.smrh.zujaj.data.LiveScores.nextCheck(ctx)
        if (t == null) { am.cancel(pi); return@runCatching }
        if (exactAllowed(ctx)) am.setExact(AlarmManager.RTC, t, pi) else am.setWindow(AlarmManager.RTC, t, 10_000, pi)
        val wait = (t - System.currentTimeMillis() + 20_000).coerceAtLeast(45_000)
        WorkManager.getInstance(ctx).enqueueUniqueWork("zujaj_live", if (fromWorker) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<LiveWorker>().setInitialDelay(wait, TimeUnit.MILLISECONDS).build())
    }

    private const val FRESH_EVERY = 5 * 60_000L
    private fun freshTick(ctx: Context) = runCatching {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarm(ctx, 11, FRESH)
        if (WidgetUpdater.allIds(ctx).isEmpty()) { am.cancel(pi); return@runCatching }
        val t = System.currentTimeMillis() + FRESH_EVERY
        if (exactAllowed(ctx)) am.setExact(AlarmManager.RTC, t, pi) else am.set(AlarmManager.RTC, t, pi)
    }

    /**
     * Battery and storage widgets are redrawn; weather, matches and the rest are fetched when the 15-minute job
     * is late (phones postpone it while asleep), so the widgets are right soon after the phone is picked up.
     */
    fun freshen(ctx: Context) {
        WidgetUpdater.updateCategory(ctx, "system")
        val last = Prefs.getString("last_refresh").toLongOrNull() ?: 0L
        if (System.currentTimeMillis() - last > 14 * 60_000L) refreshNow(ctx)
        freshTick(ctx); liveTick(ctx)
    }

    private const val TICK = "com.smrh.zujaj.TICK"
    const val MINUTE = "com.smrh.zujaj.MINUTE"
    const val PRO_END = "com.smrh.zujaj.PRO_END"

    /** Minute last drawn into the gradient widgets (in this process). */
    @Volatile var drawnMinute = -1L

    /**
     * Next check: the next whole minute or 5 s from now, whichever comes first (non-waking: only
     * delivered while the phone is awake, e.g. on the lock screen). Checking every 5 s catches late alarms.
     */
    fun minuteTick(ctx: Context) = runCatching {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()
        // right on the minute (a few ms after, so the new minute is drawn), at most 5 s away
        val t = minOf(now - now % 60_000 + 60_000 + 40, now + 5_000)
        val pi = PendingIntent.getBroadcast(ctx, 8, Intent(ctx, SystemEventsReceiver::class.java).setAction(MINUTE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (exactAllowed(ctx)) am.setExact(AlarmManager.RTC, t, pi) else am.setWindow(AlarmManager.RTC, t, 1_000, pi)
    }

    /** "Alarms & reminders" access lets clock widgets change exactly on the minute. */
    fun exactAllowed(ctx: Context): Boolean = android.os.Build.VERSION.SDK_INT < 31 ||
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()

    fun askExact(ctx: Context) = runCatching {
        if (android.os.Build.VERSION.SDK_INT >= 31) ctx.startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            android.net.Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun ensure(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<RefreshWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("zujaj_refresh", ExistingPeriodicWorkPolicy.KEEP, req)
        scheduleAlarms(ctx)
        ClockService.ensure(ctx)
        // re-arm the minute tick if the chain broke (process killed by the phone)
        if (WidgetUpdater.allIds(ctx).any { id -> Prefs.widgetConfig(id)?.let { WidgetUpdater.bakes(ctx, id, it) } == true }) minuteTick(ctx)
    }

    fun refreshNow(ctx: Context) {
        WorkManager.getInstance(ctx).enqueueUniqueWork("zujaj_now", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<RefreshWorker>().build())
    }

    fun refreshWeatherIfNeeded(ctx: Context, force: Boolean = false) {
        val main = WeatherRepo.main()
        if (force || main == null || System.currentTimeMillis() - main.updated > 25 * 60_000L) {
            WeatherRepo.fetch(Prefs.cityName, Prefs.lat, Prefs.lng)
        }
        // secondary cities used by widgets
        WidgetUpdater.allIds(ctx).mapNotNull { Prefs.widgetConfig(it) }.flatMap { it.cities }.distinctBy { "${it.lat},${it.lng}" }
            .filter { it.lat != 0.0 || it.lng != 0.0 }
            .forEach { c ->
                val w = WeatherRepo.cached(c.lat, c.lng)
                if (force || w == null || System.currentTimeMillis() - w.updated > 25 * 60_000L) WeatherRepo.fetch(c.name, c.lat, c.lng)
            }
    }

    /** Wake at the next prayer time and at midnight to redraw. */
    fun scheduleAlarms(ctx: Context) = runCatching {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val next = PrayerRepo.today().next.time
        val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 5_000
        val t = minOf(next + 2_000, midnight)
        val pi = PendingIntent.getBroadcast(ctx, 7, Intent(ctx, SystemEventsReceiver::class.java).setAction(TICK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        // on the second when allowed: an inexact alarm can be many minutes late, leaving the old "next prayer"
        if (exactAllowed(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC, t, pi) else am.setAndAllowWhileIdle(AlarmManager.RTC, t, pi)
        Thread { freshTick(ctx); liveTick(ctx) }.start()
        // lock Pro widgets the moment a redeem code's time runs out
        val until = Prefs.codeProUntil
        val pe = PendingIntent.getBroadcast(ctx, 9, Intent(ctx, SystemEventsReceiver::class.java).setAction(PRO_END),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (until > System.currentTimeMillis() && until != Long.MAX_VALUE) am.setAndAllowWhileIdle(AlarmManager.RTC, until + 1_000, pe) else am.cancel(pe)
    }
}

/** Tells the open app that a widget was just placed on the home screen. */
object WidgetEvents {
    @Volatile var listening = false
    val added = kotlinx.coroutines.flow.MutableStateFlow<Pair<Int, String>?>(null)
    /** "Add all 3" from the starter card: the ones still to place, one at a time. */
    val queue = mutableListOf<String>()
}
