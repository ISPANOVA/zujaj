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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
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
import androidx.compose.runtime.mutableIntStateOf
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
        tr("Choose the ", "اختار ") + (shape?.let { iosSize(it) } ?: "") + tr(" and tap Add: this design shows by itself", " واضغط إضافة: التصميم ده هيظهر لوحده"),
        tr("For another design: hold the widget → Edit Widget → Design", "عايز تصميم تاني؟ دوس مطوّل على الويدجت ← تعديل الويدجت ← التصميم"),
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

/**
 * See-through widgets: iOS paints every widget on a solid sheet, so a transparent design shows the user's own
 * wallpaper from a screenshot of an empty Home Screen page, cut at the widget's place (Edit Widget → See-through at).
 */
@Composable
fun GlassRow() {
    var show by remember { mutableStateOf(false) }
    var ver by remember { mutableIntStateOf(0) }
    val f = java.io.File("/zujaj/files/ios_wall.jpg")
    val has = remember(ver) { f.exists() }
    RowBase(tr("See-through widgets", "ويدجت شفافة"), sub = if (has) tr("Ready ✓", "جاهزة ✓") else tr("Shows your wallpaper behind the design", "بتبيّن خلفيتك ورا التصميم"),
        onClick = { show = true }, icon = Icons.Rounded.BlurOn, iconColor = Color(0xFF4DB5FF)) {}
    if (!show) return
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { u ->
        u?.path?.let { p -> runCatching { java.io.File(p).copyTo(f, overwrite = true) }; ver++; com.smrh.zujaj.widget.WidgetUpdater.updateAll(Host.context) }
    }
    ZDialog(Icons.Rounded.BlurOn, tr("See-through widgets", "ويدجت شفافة"),
        tr("1. Hold the Home Screen, swipe to the last empty page and take a screenshot.\n2. Choose it here.\n3. Hold the widget → Edit Widget → “See-through at”, and pick its place.\nUse a design with no background or a glass one.",
            "١. دوس مطوّل على الشاشة، روح لآخر صفحة فاضية وخد سكرين شوت.\n٢. اختارها من هنا.\n٣. دوس مطوّل على الويدجت ← تعديل الويدجت ← «شفافة في مكان»، واختار مكانها.\nاستخدم تصميم من غير خلفية أو زجاجي."), onDismiss = { show = false }) {
        PrimaryButton(if (has) tr("Choose another screenshot", "اختار سكرين شوت تانية") else tr("Choose the screenshot", "اختار السكرين شوت"), Modifier.fillMaxWidth()) { pick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        if (has) {
            for ((k, l) in listOf("ios_dx" to tr("Move sideways", "حرّكها يمين وشمال"), "ios_dy" to tr("Move up or down", "حرّكها فوق وتحت"))) {
                var v by remember { mutableIntStateOf(Prefs.getString(k).toIntOrNull() ?: 0) }
                StepperRow(l, v, -40..40, 1) { v = it; Prefs.setString(k, it.toString()); com.smrh.zujaj.widget.WidgetUpdater.updateAll(Host.context) }
            }
            TextButton(onClick = { f.delete(); ver++; com.smrh.zujaj.widget.WidgetUpdater.updateAll(Host.context) }, modifier = Modifier.fillMaxWidth()) { Text(tr("Turn off", "إيقاف"), color = Z.sub) }
        }
    }
}

/** "My widgets": what each size shows on the Home Screen, changed from here. */
@Composable
fun WidgetPanel(m: Modifier = Modifier) {
    val ver by Prefs.version.collectAsState()
    var open by remember { mutableIntStateOf(-1) }
    val names = listOf(iosSize(Shape.SMALL), iosSize(Shape.WIDE), iosSize(Shape.LARGE))
    Column(m.fillMaxWidth().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!zcompat.Storage.shared && !Host.testing) Text(tr("This copy was installed without the folder the app shares with its widgets, so your designs and colours can't reach them. The ready-made designs still work: hold a widget → Edit Widget.", "النسخة دي اتسطبت من غير المجلد المشترك بين التطبيق والويدجت، فتصميماتك وألوانك مش هتوصلها. التصميمات الجاهزة شغالة: دوس مطوّل على الويدجت ← تعديل الويدجت."),
            fontSize = 13.sp, color = Color(0xFFFFC266), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0x22FFB03A)).padding(12.dp))
        Text(tr("On your screen now", "اللي على شاشتك دلوقتي"), fontSize = 13.sp, color = Z.sub, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (f in 0..2) {
                val st = remember(ver) { com.smrh.zujaj.widget.WidgetUpdater.shown(f)?.let { Prefs.widgetConfig(it) }?.let { Catalog.byId(it.styleId) } }
                Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Z.surface).border(1.dp, Z.line, RoundedCornerShape(16.dp)).clickable { open = f }.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(names[f], fontSize = 12.sp, color = Z.sub, maxLines = 1)
                    Text(st?.name(Prefs.isArabicUi) ?: tr("Ready-made", "تصميم جاهز"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Z.text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(tr("Change", "غيّر"), fontSize = 13.sp, color = LocalAccent.current, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    if (open < 0) return
    val f = open
    val mine = remember(ver) { com.smrh.zujaj.widget.WidgetUpdater.mine(Host.context).reversed().mapNotNull { id -> Prefs.widgetConfig(id)?.let { c -> Catalog.byId(c.styleId)?.let { Triple(id, c, it) } } } }
    ZDialog(Icons.Rounded.BlurOn, names[f], tr("Tap the design this size shows. Any design fits any size.", "اضغط على التصميم اللي الحجم ده يعرضه. أي تصميم بينفع لأي حجم."), onDismiss = { open = -1 }) {
        if (mine.isEmpty()) Text(tr("Save a design first: open any widget and tap Apply.", "احفظ تصميم الأول: افتح أي ويدجت واضغط إضافة للشاشة."), color = Z.sub, fontSize = 14.sp)
        else androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(mine.size, key = { mine[it].first }) { i ->
                val (id, cfg, st) = mine[i]; val on = com.smrh.zujaj.widget.WidgetUpdater.shown(f) == id
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (on) LocalAccent.current.copy(alpha = 0.16f) else Z.surface).clickable { com.smrh.zujaj.widget.WidgetUpdater.pin(f, id); open = -1 }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(84.dp, 60.dp), contentAlignment = Alignment.Center) { WidgetPreview(cfg, Modifier.width(if (st.shape == Shape.SMALL) 56.dp else 84.dp), density = 1.6f) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(st.name(Prefs.isArabicUi), color = Z.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1); Text(iosSize(st.shape), color = Z.sub, fontSize = 12.sp) }
                }
            }
        }
    }
}

/** A copy installed outside the App Store can't sell anything: this switch shows the app as a Pro user sees it. */
@Composable
fun TrialRow() {
    if (!com.smrh.zujaj.billing.StoreLink.trialBuild) return
    val ver by Prefs.version.collectAsState()
    SwitchRow(tr("Try Pro (test copy)", "جرّب برو (نسخة تجربة)"), remember(ver) { Prefs.purchasedPro }, sub = tr("Not a subscription. Only in copies installed from a computer.", "ده مش اشتراك. موجود بس في النسخة اللي بتتسطب من الكمبيوتر."), icon = Icons.Rounded.BlurOn, iconColor = Color(0xFFE7B75F)) { com.smrh.zujaj.billing.Billing.tryPro(it) }
    Divider()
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
    LangStage { key(ver.coerceAtMost(0), Prefs.uiLang) {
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
    } }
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
