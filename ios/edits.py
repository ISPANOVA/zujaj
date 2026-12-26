"""The edits sync.py makes to the Android sources for iOS. Each stops the build when its text is gone."""
import re, sys
P = "com/smrh/zujaj/"

def rep(a, b, n=-1):
    def f(s):
        if a not in s: sys.exit(f"edits.py: can't find {a[:90]!r}")
        return s.replace(a, b, n)
    return f
def cut(a, b, new=""):
    def f(s):
        i = s.find(a); j = len(s) if b is None else s.find(b, i + len(a))
        if i < 0 or j < 0: sys.exit(f"edits.py: can't find {a[:60]!r} … {(b or '')[:60]!r}")
        return s[:i] + new + s[j:]
    return f
def sub(rx, b, flags=re.S):
    def f(s):
        s, n = re.subn(rx, b, s, flags=flags)
        if not n: sys.exit(f"edits.py: can't match {rx[:90]!r}")
        return s
    return f
def only(a, b, head):
    """keeps just one piece of a file, under a header of its own"""
    def f(s):
        i = s.find(a); j = s.find(b, i + len(a))
        if i < 0 or j < 0: sys.exit(f"edits.py: can't find {a[:60]!r}")
        return head[0] + s[i:j] + head[1]
    return f

def SAVED(s):
    """wallpapers go to Photos (an iPhone app can't set one)"""
    s = re.sub(r"val wm = WallpaperManager\.getInstance\(ctx\)\n.*?wm\.setBitmap\((\w+)\)\n", r"zcompat.savePhoto(\1)\n", s, flags=re.S)
    s = s.replace("import android.app.WallpaperManager\n", "")
    n = s.replace('tr("Wallpaper set ✓", "اتحطت الخلفية ✓")', "SAVED_TEXT").replace('tr("Your phone didn\'t allow changing the wallpaper", "تليفونك مسمحش بتغيير الخلفية")', 'tr("Allow Zujaj to add photos in Settings", "اسمح لزجاج يضيف صور من الإعدادات")')
    if "WallpaperManager" in n or n == s: sys.exit("edits.py: wallpaper code changed")
    return n

EDITS = {
    # the "Pro ended" picture, shared by the widgets of both apps
    "gen:" + P + "widget/WidgetParts.kt": (only("    /** The widget blurred behind a dark veil", "    internal fun build(ctx: Context", (
        "package com.smrh.zujaj.widget\n\nimport android.content.Context\nimport com.smrh.zujaj.data.Prefs\nimport com.smrh.zujaj.render.Glyphs\n\nobject WidgetParts {\n", "}\n")), P + "widget/WidgetUpdater.kt"),
    P + "data/PrayerRepo.kt": [
        rep("com.batoulapps.adhan.", "com.batoulapps.adhan2."), rep("m.parameters.also { it.madhab = if (Prefs.hanafi) Madhab.HANAFI else Madhab.SHAFI }", "m.parameters.copy(madhab = if (Prefs.hanafi) Madhab.HANAFI else Madhab.SHAFI)"),
        rep("val ds: List<Date> = listOf(", "val ds = listOf("), rep("d.time) }", "d.toEpochMilliseconds()) }"),
    ],

    P + "data/Nudges.kt": [
        cut("        if (Build.VERSION.SDK_INT >= 33 && ctx.check", "\n    }\n}", "        zcompat.Notes.now(id, title, body, open)"),
        sub(r"import android\.app\.[^\n]+\n", ""), sub(r"import androidx\.core\.app[^\n]+\n", ""), rep("import android.os.Build\n", ""),
    ],
    P + "remote/Flags.kt": [
        cut("            // App Check: once enforced", "            enabled = true"),
        rep("    fun init(ctx: Context) {\n", "    /** the last known list, for the widgets */\n    fun cached() { _flags.value = runCatching { json.decodeFromString<CatalogFlags>(Prefs.remoteFlags) }.getOrDefault(CatalogFlags()) }\n    fun init(ctx: Context) {\n"),
    ],
    # a widget has very little memory: Bridge.kt lets go of what was kept for the next picture
    P + "render/Fonts.kt": [rep("    private val cache = HashMap<F, Typeface>()", "    private val cache = HashMap<F, Typeface>()\n    fun drop() = cache.clear()")],
    P + "data/MatchRepo.kt": [rep("    fun warmUp(ctx: Context) {", "    fun drop() = mem.evictAll()\n    fun warmUp(ctx: Context) {"), rep("android.util.LruCache<String, Bitmap>(12 * 1024 * 1024)", "android.util.LruCache<String, Bitmap>(zcompat.Host.pictureCache)")],
    P + "render/DateR.kt": [rep("import android.provider.CalendarContract\n", ""), rep("Intent(Intent.ACTION_VIEW).setData(CalendarContract.CONTENT_URI.buildUpon().appendPath(\"time\").build())", "Intent(\"calendar\")")],
    P + "render/LiveR.kt": [cut("        val d = r.context.getDrawable(id)", "\n    }\n    fun spinRes", "        zcompat.drawVector(r.canvas, id, rect, color)")],
    P + "render/MediaR.kt": [cut("runCatching {\n        val pm = r.context.packageManager", "\n\n", "\"\"")],
    P + "render/MiscR.kt": [rep('"Android ${s.android} · API ${s.sdk}"', '"iOS ${s.android}"'), rep('String.format(java.util.Locale.US, "%.1f°C · %.1fV · %s · %s", s.tempC, s.voltage, s.tech, s.health)', 's.device')],
    # a widget can't read or change the ringer and the volume on iOS
    P + "render/Tools2R.kt": [],
    P + "ui/EditorScreen.kt": [
        cut("    val mgr = AppWidgetManager.getInstance(ctx)", "\n}\n\n@Suppress(\"unused\")", """    val id = WidgetUpdater.add(cfg)
    ReviewAsk.noteWidgetAdded()
    com.smrh.zujaj.remote.Stats.widgetAdded(cfg.styleId)
    WidgetEvents.added.value = id to cfg.styleId"""),
        sub(r"import android\.appwidget[^\n]+\n", ""), rep("import android.app.PendingIntent\n", ""), sub(r"import com\.smrh\.zujaj\.widget\.PinReceiver\n", "import com.smrh.zujaj.widget.WidgetEvents\n"),
        rep('if (s.configure) (ctx as? MainActivity)?.finishConfigure(s.widgetId)', 'if (s.configure) nav.back()'),
        rep('tr("Android 12+", "أندرويد ١٢ فأحدث")', 'tr("In the app; widgets move it every minute", "جوه التطبيق؛ الويدجت بتتحرك كل دقيقة")'),
    ],
    P + "ui/Gates.kt": [
        cut("private fun ignoringBattery(", "\n\n", "private fun ignoringBattery(ctx: android.content.Context) = true"),
        rep("val outdated = f.latestCode > BuildConfig.VERSION_CODE", "val outdated = false // the version in the control panel is the Android one"),
    ],
    P + "ui/MainActivity.kt": [
        cut("open class MainActivity : ComponentActivity() {", "/** Launcher icon colour"), 
        cut('    private val names = listOf("MainActivity"', "    val colours"), cut("    private fun cn(ctx", "\n}\n\n@OptIn", "    fun current(ctx: android.content.Context) = zcompat.Host.currentIcon()\n    fun set(ctx: android.content.Context, i: Int) = zcompat.Host.icon(i)"),
        sub(r"import (android\.appwidget|android\.os\.Bundle|androidx\.activity\.(ComponentActivity|SystemBarStyle|enableEdgeToEdge|compose\.setContent)|androidx\.core\.splash)[^\n]*\n", ""),
        rep("private fun CrashReportDialog", "fun CrashReportDialog"), rep("private fun LocationAsk", "fun LocationAsk"),
        cut("            (ctx.getSystemService(android.content.Context.CLIPBOARD", "\n", '            zcompat.Host.clipboardSet(r)'),
        rep('tr("Added to your home screen", "اتضافت على الشاشة ✓")', 'tr("Saved — now put it on your screen", "اتحفظت — فاضل تحطها على الشاشة")'),
        rep('        PrimaryButton(tr("Add another widget"', "        PlaceSteps(st?.shape)\n        PrimaryButton(tr(\"Add another widget\""),
    ],
    P + "ui/OtherScreens.kt": [
# the control panel: only in copies installed from a computer (Apple refuses hidden screens); a remembered phone is kept in the keychain
        cut("    private const val KS_ALIAS", "    /** Stores the unlocked session", ""),
        cut("        val c = javax.crypto.Cipher.getInstance", "    }\n\n    private fun trusted()", "        zcompat.Secret.set(\"adm_trust\", plain)\n"),
        cut("        val raw = Prefs.getString(\"adm_trust\")", "        org.json.JSONObject(String(", "        val raw = zcompat.Secret.get(\"adm_trust\") ?: return null\n"), rep("org.json.JSONObject(String(c.doFinal(b, 12, b.size - 12)))", "org.json.JSONObject(raw)"),
        rep('Prefs.setString("adm_trust", "")', 'zcompat.Secret.set("adm_trust", null)'),
        rep("if (taps >= 7) { taps = 0; showGate = true }", "if (taps >= 7) { taps = 0; showGate = com.smrh.zujaj.billing.StoreLink.trialBuild }"),
        rep("import androidx.compose.material.icons.rounded.Check\n", "import androidx.compose.material.icons.rounded.Check\nimport androidx.compose.material.icons.rounded.DeleteOutline\n"), rep("import android.location.Geocoder\n", ""), rep("import android.location.LocationManager\n", ""),
        # "my widgets": there is no list of placed widgets on iOS, so saved designs are listed and can be deleted
        rep('tr("${ids.size} on your home screen", "${ids.size} على شاشتك")', 'tr("${ids.size} ready to place", "${ids.size} جاهزة تتحط على الشاشة")'),
        rep("WidgetUpdater.allIds(ctx).filter { Prefs.widgetConfig(it)", "WidgetUpdater.mine(ctx).filter { Prefs.widgetConfig(it)"),
        rep("        if (ids.isEmpty()) {\n            EmptyState(Icons.Rounded.Dashboard", "        WidgetPanel(Modifier.padding(horizontal = gut))\n        if (ids.isEmpty()) {\n            EmptyState(Icons.Rounded.Dashboard"),
        rep('tr("Nothing on your home screen yet", "لسه مفيش ويدجت على شاشتك")', 'tr("No widgets yet", "لسه مفيش ويدجت")'),
        rep("val lock = remember(id) { WidgetUpdater.isKeyguard(ctx, id) }", "val lock = false"),
        rep('(if (lock) tr("On the lock screen", "على شاشة القفل") else tr("On the home screen", "على الرئيسية")) + " · " + sizeLabel(st.shape)', 'iosSize(st.shape)'),
        rep('                        TextButton(onClick = { nav.go(Screen.Editor(st.id, id)) }) {\n', '                        androidx.compose.material3.IconButton(onClick = { WidgetUpdater.remove(id); Haptics.tick(ctx) }) { Icon(Icons.Rounded.DeleteOutline, tr("Delete", "امسح"), tint = Z.sub, modifier = Modifier.size(20.dp)) }\n                        TextButton(onClick = { nav.go(Screen.Editor(st.id, id)) }) {\n'),
        # settings that only exist on Android
        cut("                val exact = com.smrh.zujaj.widget.Scheduler.exactAllowed(ctx).also", "                val media = MediaRepo", ""), rep("val media = MediaRepo.hasAccess(ctx)", "val media = MediaRepo.hasAccess(ctx).also { touch(ver) }"),
        cut('                RowBase(tr("Keep widgets up to date"', '                RowBase(tr("Music access"', ""),
        rep('tr("Music access", "الوصول للميديا"), sub = if', 'tr("Apple Music", "أبل ميوزك"), sub = if'),
        rep('                RowBase(tr("Refresh all widgets", "تحديث كل الويدجت")', '                TrialRow()\n                GlassRow()\n                Divider()\n                RowBase(tr("Refresh all widgets", "تحديث كل الويدجت")'),
        sub(r"\\n\\nADS\\n.*?(?=\\n\\nUSAGE)", ""), sub(r"\\n\\nالإعلانات\\n.*?(?=\\n\\nإحصائيات)", ""),
        rep("Purchases are handled by Google Play.", "Purchases are handled by the App Store."), rep("عن طريق جوجل بلاي.", "عن طريق الآب ستور."),
        rep('Uri.parse("https://play.google.com/store/account/subscriptions?package=${ctx.packageName}")', 'Uri.parse("https://apps.apple.com/account/subscriptions")'),
        rep('runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${ctx.packageName}"))) }', "zcompat.Host.review()"),
        rep("in Google Play", "in the App Store"), rep("من جوجل بلاي", "من الآب ستور"), rep("Opening Google Play…", "Opening the App Store…"), rep("بنفتح جوجل بلاي…", "بنفتح الآب ستور…"),
        rep('tr("Tap Apply", "اضغط إضافة") to tr("Your launcher asks where to place it — confirm and it appears on your home screen.", "سيسألك المشغل عن مكان الويدجت — أكّد وستظهر على شاشتك.")',
            'tr("Tap Apply", "اضغط إضافة") to tr("The design is saved in the Mine tab, ready for your screen.", "التصميم بيتحفظ في ويدجتاتي وجاهز لشاشتك.")'),
        cut('                tr("Or add from the launcher"', '                tr("Media widgets"', """                tr("Put it on the Home Screen", "حطها على الشاشة") to tr("Hold an empty spot on the Home Screen → Edit → Add Widget → Zujaj → choose the size. It shows the design you saved last in that size.", "دوس مطوّل على مكان فاضي في الشاشة ← تعديل ← إضافة ويدجت ← زجاج ← اختار الحجم. هتعرض آخر تصميم حفظته بالحجم ده."),
                tr("Choose another design", "اختار تصميم تاني") to tr("Hold the widget → Edit Widget → Design: all of yours and every ready-made one, plus background and colours. Or change it from the Mine tab.", "دوس مطوّل على الويدجت ← تعديل الويدجت ← التصميم، هتلاقي تصميماتك وكل التصميمات الجاهزة، ومعاهم الخلفية والألوان. أو غيّرها من تاب ويدجتاتي."),
                tr("Lock screen", "شاشة القفل") to tr("Hold the lock screen → Customise → tap under the clock → Zujaj: prayers, date, tasbih, weather, matches, events, year and battery.", "دوس مطوّل على شاشة القفل ← تخصيص ← اضغط تحت الساعة ← زجاج: الصلاة والتاريخ والتسبيح والطقس والماتشات والمناسبات والسنة والبطارية."),
"""),
        rep('tr("Allow music access once so widgets show what\'s playing in any app.", "اسمح بالوصول للميديا مرة واحدة عشان الويدجت تعرض اللي شغال في أي تطبيق.")', 'tr("They show what plays in Apple Music. iOS keeps other apps\' music to itself.", "بتعرض اللي شغال في أبل ميوزك. الآيفون مش بيسمح بقراءة أغاني التطبيقات التانية.")'),
        rep('tr("If your phone kills background apps, allow Zujaj in battery settings.", "لو موبايلك بيقفل التطبيقات في الخلفية، اسمح لزجاج من إعدادات البطارية.")', 'tr("Open Zujaj once in a while: iOS refreshes the widgets of apps you use more often.", "افتح زجاج كل فترة: الآيفون بيحدّث أكتر ويدجت التطبيقات اللي بتستخدمها.")'),
        rep('tr("Media widgets need permission to see what\'s playing.", "ويدجت الميديا محتاجة إذن عشان تعرف إيه اللي شغال.")', 'tr("Media widgets show what plays in Apple Music.", "ويدجت الميديا بتعرض اللي شغال في أبل ميوزك.")'),
        rep('PrimaryButton(tr("Open settings", "افتح الإعدادات")) {\n            runCatching { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }', 'PrimaryButton(tr("Allow", "اسمح")) {\n            zcompat.Music.ask { if (it) { WidgetUpdater.updateAll(ctx); nav.back() } }'),
    ],
    P + "ui/Pickers.kt": [
        cut("    val pm = ctx.packageManager\n    val list = pm.query", "\n}\n", "    zcompat.KnownApps.list.map { AppEntry(AppRef(it.scheme, \"\", it.name), it.icon(96)) }"),
        cut("class PickPhone", "\n}\n", "class PickPhone : ActivityResultContract<Unit, Uri?>() {\n    override fun run(i: Unit, done: (Uri?) -> Unit) = zcompat.Host.pickContact { c -> last = c; done(c?.let { Uri.parse(\"contact:\") }) }\n    companion object { var last: Triple<String, String, String>? = null }"),
        cut("fun readPickedPhone(", "/** Copy picked", "fun readPickedPhone(ctx: Context, uri: Uri): ContactRef? = PickPhone.last?.let { ContactRef(it.first, it.second, it.third) }\n\n"),
        cut("fun importPhoto(", "\n@Suppress", """fun importPhoto(ctx: Context, uri: Uri): String? = runCatching {
    // the picker hands over an upright JPEG already
    val src = File(uri.path!!); val b = src.readBytes()
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeByteArray(b, 0, b.size, o)
    var sample = 1; while (o.outWidth / sample > 2400 || o.outHeight / sample > 2400) sample *= 2
    val f = File(ctx.filesDir, "photos/${UUID.randomUUID()}.jpg").also { it.parentFile?.mkdirs() }
    if (sample == 1) f.writeBytes(b) else BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = sample })!!.let { bmp -> f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) } }
    f.path
}.getOrNull()
"""),
        rep("import android.provider.ContactsContract\n", ""),
    ],
    P + "ui/Sets.kt": [SAVED, rep('tr("Android asks once for each widget — tap them in order.", "أندرويد بيسأل مرة لكل ويدجت — اضغطهم بالترتيب.")', 'tr("Tap each one to save it, then place them from the Home Screen.", "اضغط على كل واحدة عشان تتحفظ، وبعدين حطهم من الشاشة الرئيسية.")')],
    P + "ui/WallLibrary.kt": [SAVED,
        rep('tr("Every morning your wallpaper changes to the day\'s one", "كل يوم الصبح خلفيتك هتتغير لخلفية اليوم")', 'tr("Each day\'s wallpaper is saved to Photos when you open the app", "خلفية كل يوم هتتحفظ في الصور لما تفتح التطبيق")'), rep('tr("Set it every morning", "حطها كل يوم الصبح")', 'tr("Save it every day", "احفظها كل يوم")')],
    P + "ui/Themes.kt": [],
    P + "ui/WallMatch.kt": [cut("        val c = WallpaperManager.getInstance", "    }.getOrNull()", "        zcompat.wallColours()\n"), rep("import android.app.WallpaperManager\n", ""), rep("        if (android.os.Build.VERSION.SDK_INT < 27) return null\n", "")],
    P + "ui/WallpaperScreen.kt": [
        cut("    val values = ContentValues()", "\n}\n", "    zcompat.savePhoto(bmp)"), sub(r"import android\.content\.ContentValues\n", ""), rep("import com.smrh.zujaj.wall.WallService\n", ""),
        cut("    val wm = WallpaperManager.getInstance(ctx)\n    com.smrh", "\n}\n", """    return runCatching { zcompat.savePhoto(WallRender.compose(ctx, d, photo, mask, W, H)); SAVED_TEXT }.getOrElse { tr("Couldn't save", "مقدرتش أحفظ") }"""),
        rep("import android.app.WallpaperManager\n", ""),
        # an app can't change the wallpaper on iOS: one step instead of the target question, and no auto-change
        cut("private fun ApplyWallDialog(", "\n}\n", """private fun ApplyWallDialog(onDismiss: () -> Unit, onApply: (Int, Boolean) -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, containerColor = Z.surface,
        title = { Text(tr("Set as wallpaper", "تعيين كخلفية")) },
        text = { Text(tr("It is saved to Photos. Open it there, tap Share, then “Use as Wallpaper”. iPhones don't let apps change the wallpaper themselves, so the clock in it is a still picture.",
            "هتتحفظ في الصور. افتحها هناك واضغط مشاركة ← «استخدام كخلفية». الآيفون مش بيسمح للتطبيقات تغيّر الخلفية بنفسها، فالساعة اللي فيها صورة ثابتة."), color = Z.sub) },
        confirmButton = { TextButton(onClick = { onApply(2, false) }) { Text(tr("Save to Photos", "احفظها في الصور"), color = LocalAccent.current, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "إلغاء")) } })"""),
        rep("if (items.size >= 2) Text(if (rotMode)", "if (false) Text(if (rotMode)"),
        cut("                        runCatching {\n                            ctx.startActivity(Intent(WallpaperManager", '                        Toast.makeText(ctx, tr("Tap “Set wallpaper”', ""),
        rep('"https://play.google.com/store/apps/details?id=" + ctx.packageName', '"https://zujaj.pages.dev"'), rep("drawContext.canvas.nativeCanvas.drawText(", "drawContext.canvas.androidCanvas.drawText("), rep("import androidx.compose.ui.graphics.nativeCanvas\n", "import androidx.compose.ui.graphics.androidCanvas\n"),
        rep("Google Play isn't ready", "The App Store isn't ready"), rep("جوجل بلاي مش جاهز", "الآب ستور مش جاهز"), rep("in Google Play.", "in the App Store."), rep("من جوجل بلاي.", "من الآب ستور."),
    ],
    P + "remote/Stats.kt": [rep("if (fields.isEmpty()) return", "if (fields.isEmpty() || zcompat.Host.testing) return")],
}
