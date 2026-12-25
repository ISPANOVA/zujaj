package com.smrh.zujaj.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smrh.zujaj.catalog.Catalog
import com.smrh.zujaj.catalog.Shape
import com.smrh.zujaj.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import zcompat.DateAsk
import zcompat.Host

val SAVED_TEXT: String get() = tr("Saved to Photos ✓ Open it → Share → Use as Wallpaper", "اتحفظت في الصور ✓ افتحها ← مشاركة ← استخدام كخلفية")

/** The iPhone widget size a design belongs to. */
fun iosSize(s: Shape) = when (s) {
    Shape.SMALL -> tr("Small size", "الحجم الصغير")
    Shape.WIDE, Shape.BANNER -> tr("Medium size", "الحجم المتوسط")
    else -> tr("Large size", "الحجم الكبير")
}

/** How to put a saved design on the Home Screen: iOS lets only the user do it. */
@Composable
fun PlaceSteps(shape: Shape?) {
    val steps = listOf(
        tr("Go to the Home Screen and hold an empty spot", "روح للشاشة الرئيسية ودوس مطوّل على مكان فاضي"),
        tr("Edit → Add Widget → Zujaj", "تعديل ← إضافة ويدجت ← زجاج"),
        tr("Choose the ", "اختار ") + (shape?.let { iosSize(it) } ?: "") + tr(" and tap Add", " واضغط إضافة"),
    )
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        steps.forEachIndexed { i, s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(LocalAccent.current.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) { Text("${i + 1}", color = LocalAccent.current, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                Spacer(Modifier.width(10.dp)); Text(s, fontSize = 14.sp, color = Z.text)
            }
        }
    }
}

/** What MainActivity does on Android. */
object IosApp {
    val nav = Nav(Screen.Home)
    fun start() {
        val ctx = android.app.TheActivity
        com.smrh.zujaj.ZujajApp.start(ctx); appCtx = ctx
        Motion.reduced = Z.reducedMotion(ctx); Z.refresh(ctx)
        com.smrh.zujaj.remote.Stats.opened()
        CoroutineScope(Dispatchers.IO).launch {
            if (runCatching { com.smrh.zujaj.data.LocationRepo.refreshQuietly(ctx) }.getOrDefault(false)) { runCatching { com.smrh.zujaj.widget.Scheduler.refreshWeatherIfNeeded(ctx, force = true) }; com.smrh.zujaj.widget.WidgetUpdater.updateAll(ctx) }
        }
        CoroutineScope(Dispatchers.IO).launch { runCatching { com.smrh.zujaj.remote.RemoteSets.load() } }
        com.smrh.zujaj.data.MatchRepo.warmUp(ctx)
    }
    /** Every time the app comes to the front. */
    fun resume() {
        val ctx = android.app.TheActivity
        if (com.smrh.zujaj.data.StreakGift.visit()) { android.widget.Toast.makeText(ctx, tr("🔥 7 days in a row! Every Pro widget is yours for 24 hours", "🔥 ٧ أيام ورا بعض! كل ويدجت البرو مفتوحة ليك ٢٤ ساعة"), 1).show() }
        com.smrh.zujaj.widget.Scheduler.refreshNow(ctx)
        CoroutineScope(Dispatchers.IO).launch { runCatching { DailyWall.runIfDue(ctx) }; runCatching { WallMatch.follow(ctx) }; runCatching { com.smrh.zujaj.data.Nudges.campaign(ctx) } }
        CoroutineScope(Dispatchers.Main).launch { delay(5000); if (com.smrh.zujaj.widget.WidgetEvents.added.value == null && nav.top is Screen.Home) ReviewAsk.maybeAsk(android.app.TheActivity) }
    }
    /** zujaj://… from a widget, a notification or a shared design. True when the app itself shows something. */
    fun link(url: String): Boolean {
        val u = android.net.Uri.parse(url)
        if (u.host == "go") { u.getQueryParameter("u")?.let { Host.open(java.net.URLDecoder.decode(it, "UTF-8")) }; return true }
        if (u.host == "edit") { u.lastPathSegment?.toIntOrNull()?.let { id -> Prefs.widgetConfig(id)?.let { c -> if (Catalog.byId(c.styleId) != null) nav.go(Screen.Editor(c.styleId, id)) } }; return true }
        if (u.host == "open") { open(java.net.URLDecoder.decode(u.lastPathSegment.orEmpty(), "UTF-8")); return true }
        ShareDesign.codeFrom(url)?.let { code -> ShareDesign.decode(code)?.let { nav.go(Screen.Editor(it.styleId, shared = code)); return true } }
        return false
    }
    fun open(what: String) {
        when {
            what.startsWith("cat:") -> nav.go(Screen.Category(what.removePrefix("cat:")))
            what.startsWith("style:") -> Catalog.byId(what.removePrefix("style:"))?.let { nav.go(Screen.Editor(it.id)) }
            what == "week_share" -> runCatching { WeekShare.share(android.app.TheActivity) }
            what == "tutorial" -> nav.go(Screen.Tutorial); what == "media_access" -> nav.go(Screen.MediaAccess); what == "paywall" -> nav.go(Screen.Paywall); what == "settings" -> nav.go(Screen.Settings)
            what == "wallpapers" -> nav.go(Screen.Wallpapers); what == "sets" -> nav.go(Screen.Sets); what == "gallery" -> nav.go(Screen.Gallery); what == "about" -> nav.go(Screen.About)
        }
    }
}

@Composable
fun IosRoot() {
    val nav = IosApp.nav
    val ver by Prefs.version.collectAsState()
    key(ver.coerceAtMost(0), Prefs.uiLang) {
        ZujajTheme {
            Box(Modifier.fillMaxSize()) {
                Root(nav)
                CrashReportDialog()
                AppGates(nav); LocationAsk()
                OnboardingScreen()
                Dates()
                Toasts(Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun Toasts(m: Modifier) {
    val t by Host.toast.collectAsState()
    var shown by remember { mutableStateOf<String?>(null) }; var on by remember { mutableStateOf(false) }
    LaunchedEffect(t) { val s = t?.second ?: return@LaunchedEffect; shown = s; on = true; delay(1800L + s.length * 25L); on = false }
    AnimatedVisibility(on, m.navigationBarsPadding().padding(bottom = 96.dp, start = 24.dp, end = 24.dp), enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
        Text(shown.orEmpty(), color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium,
            modifier = Modifier.widthIn(max = 420.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xF22A2A33)).border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(22.dp)).padding(horizontal = 18.dp, vertical = 11.dp))
    }
}

/** The date and time dialogs. */
@Composable
private fun Dates() {
    val ask by Host.dialog.collectAsState()
    val a = ask ?: return
    fun close() { Host.dialog.value = null }
    key(a) {
        if (a.time) {
            val st = rememberTimePickerState(a.a, a.b, true)
            ZDialog(Icons.Rounded.Schedule, tr("Choose the time", "اختار الوقت"), null, onDismiss = { close() }) {
                TimeInput(st)
                PrimaryButton(tr("Done", "تمام"), Modifier.fillMaxWidth()) { close(); a.done(st.hour, st.minute, 0) }
            }
        } else {
            val st = rememberDatePickerState(java.time.LocalDate.of(a.a, a.b + 1, a.c).toEpochDay() * 86_400_000L, yearRange = 1900..2100)
            ZDialog(Icons.Rounded.Event, tr("Choose the date", "اختار التاريخ"), null, onDismiss = { close() }) {
                DatePicker(st, title = null, headline = null, showModeToggle = false, colors = DatePickerDefaults.colors(containerColor = Color.Transparent))
                PrimaryButton(tr("Done", "تمام"), Modifier.fillMaxWidth()) { val d = java.time.LocalDate.ofEpochDay((st.selectedDateMillis ?: 0L) / 86_400_000L); close(); a.done(d.year, d.monthValue - 1, d.dayOfMonth) }
            }
        }
    }
}
