package check

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.ui.IosApp
import com.smrh.zujaj.ui.IosRoot
import kotlinx.coroutines.Dispatchers
import java.io.File
import androidx.compose.foundation.background

/** Pictures of the app's screens without a phone. args: out folder, language, then what to open… */
fun main(a: Array<String>) {
    val out = File(a[0]).apply { mkdirs() }
    zcompat.assetRoot = File("../../zassets"); zcompat.Storage.root = "/tmp/zstore"; zcompat.Host.testing = true
    zcompat.Host.density = 2f; zcompat.Host.widthPx = 786; zcompat.Host.heightPx = 1704
    com.smrh.zujaj.billing.StoreLink.trialBuild = true
    Prefs.init(zcompat.Host.context); Prefs.appLanguage = a[1]
    listOf("onboarded", "loc_asked", "starter_done", "merged_seen").forEach { Prefs.setString(it, "1") }
    javax.swing.SwingUtilities.invokeAndWait { IosApp.start() }
    if ("mine" in a) listOf("clock_classic", "digital_neon", "prayer_hub", "sig_beads").forEach { i -> com.smrh.zujaj.catalog.Catalog.byId(i)?.let { com.smrh.zujaj.widget.WidgetUpdater.add(it.defaultConfig()) } }
    // the control panel without signing in: the admin's address comes from outside, never from this file
    System.getenv("ZADMIN")?.let { m -> com.smrh.zujaj.ui.AdminSession.unlock("", m, ""); com.google.firebase.auth.FirebaseAuth.take(org.json.JSONObject().put("email", m).put("idToken", ""), m) }
    for (arg in a.drop(2)) {
        // name@800 = the same screen scrolled down 800 px
        val w = arg.substringBefore('@'); val down = arg.substringAfter('@', "0").toFloat()
        com.smrh.zujaj.ui.homeStartTab = when (w) { "walls" -> 1; "saved" -> 2; "minetab" -> 3; "settingstab" -> 4; else -> 0 }
        com.smrh.zujaj.remote.Flags.flags.value.promoId.let { Prefs.setString("promo_seen", it.toString()) }
        if (w == "saved") Prefs.favorites = setOf("clock_neon", "prayer_hub", "calli_lawn", "event_ring", "w_today_tomorrow", "sig_beads")
        if (w.startsWith("onb")) { Prefs.setString("onboarded", ""); com.smrh.zujaj.ui.Onboarding.visible = true; com.smrh.zujaj.ui.Onboarding.page = w.last().digitToInt(); if (w == "onb2") { com.smrh.zujaj.ui.Onboarding.kind = "prayer"; com.smrh.zujaj.ui.Onboarding.pick = "prayer_journey" } } else Prefs.setString("onboarded", "1")
        javax.swing.SwingUtilities.invokeAndWait { IosApp.nav.reset(com.smrh.zujaj.ui.Screen.Home); if (w != "home") { IosApp.nav.clock = { System.nanoTime() / 1000 }; if (w.startsWith("admin")) IosApp.nav.go(com.smrh.zujaj.ui.Screen.Admin) else if (w == "pro") IosApp.nav.go(com.smrh.zujaj.ui.Screen.Paywall) else if (w.startsWith("sg:")) IosApp.nav.go(com.smrh.zujaj.ui.Screen.SettingsGroup(w.drop(3))) else if (w == "search") IosApp.nav.go(com.smrh.zujaj.ui.Screen.Search) else if (w == "gallery") IosApp.nav.go(com.smrh.zujaj.ui.Screen.Gallery) else if (w == "studio") IosApp.nav.go(com.smrh.zujaj.ui.Screen.Wallpapers) else if (w == "pick") IosApp.nav.go(com.smrh.zujaj.ui.Screen.Pick(com.smrh.zujaj.catalog.Shape.WIDE, 5)) else if (w.startsWith("set:")) IosApp.nav.go(com.smrh.zujaj.ui.Screen.SetDetail(w.drop(4))) else IosApp.open(w) } }
        var s: ImageComposeScene? = null
        javax.swing.SwingUtilities.invokeAndWait { s = ImageComposeScene(786, 1704, Density(2f), Dispatchers.Main) { CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides Owner) { if (w == "mine") com.smrh.zujaj.ui.ZujajTheme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.background(androidx.compose.ui.graphics.Color(0xFF0B0B12))) { com.smrh.zujaj.ui.MyWidgetsTab(IosApp.nav) } } else IosRoot() } } }
        var img: org.jetbrains.skia.Image? = null
        for (i in 0..60) {
            if (i == 20 && w.startsWith("admin:")) { val x = w.split(":")[1].toFloat(); javax.swing.SwingUtilities.invokeAndWait { val o = androidx.compose.ui.geometry.Offset(x, w.split(":")[2].toFloat()); s!!.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, o); s!!.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, o) } }
            if (down > 0 && i in 25..34) javax.swing.SwingUtilities.invokeAndWait { s!!.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Scroll, androidx.compose.ui.geometry.Offset(390f, 1200f), scrollDelta = androidx.compose.ui.geometry.Offset(0f, down / 10f / 128f)) }
            javax.swing.SwingUtilities.invokeAndWait { img = s!!.render(i * 100_000_000L) }; Thread.sleep(60) }
        File(out, "scr_${a[1]}_${arg.replace(':', '_')}.jpg").writeBytes(img!!.encodeToData(org.jetbrains.skia.EncodedImageFormat.JPEG, 85)!!.bytes)
        println(w); javax.swing.SwingUtilities.invokeAndWait { s!!.close() }
    }
    kotlin.system.exitProcess(0)
}

private object Owner : androidx.lifecycle.LifecycleOwner { private val r = androidx.lifecycle.LifecycleRegistry.createUnsafe(this).apply { currentState = androidx.lifecycle.Lifecycle.State.RESUMED }; override val lifecycle get() = r }
