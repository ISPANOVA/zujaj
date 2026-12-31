package check

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.ui.IosApp
import com.smrh.zujaj.ui.IosRoot
import kotlinx.coroutines.Dispatchers
import java.io.File

/** Touches the app and keeps pictures of what moves: the dock's drop of glass, and picking a saved card up and putting it down. */
fun main(a: Array<String>) {
    val out = File(a[0]).apply { mkdirs() }
    zcompat.assetRoot = File("../../zassets"); zcompat.Storage.root = "/tmp/zstore"; zcompat.Host.testing = true
    zcompat.Host.density = 2f; zcompat.Host.widthPx = 786; zcompat.Host.heightPx = 1704
    com.smrh.zujaj.billing.StoreLink.trialBuild = true
    Prefs.init(zcompat.Host.context); Prefs.appLanguage = "ar"
    listOf("onboarded", "loc_asked", "starter_done", "merged_seen").forEach { Prefs.setString(it, "1") }
    Prefs.favorites = setOf("clock_neon", "prayer_hub", "calli_lawn", "event_ring", "w_today_tomorrow", "sig_beads"); Prefs.setString("fav_order", "")
    val ui = { f: () -> Unit -> javax.swing.SwingUtilities.invokeAndWait { f() } }
    com.smrh.zujaj.ui.homeStartTab = 4
    ui { IosApp.start(); IosApp.nav.reset(com.smrh.zujaj.ui.Screen.Home) }
    lateinit var s: ImageComposeScene; var t = 0L
    ui { s = ImageComposeScene(786, 1704, Density(2f), Dispatchers.Main) { CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides MOwner) { IosRoot() } } }
    fun run(ms: Int) { repeat(ms / 16) { ui { s.render(t).close() }; t += 16_000_000L; Thread.sleep(16) } }
    fun shot(n: String) = ui { System.gc(); println(n + " MB " + File("/proc/self/status").readLines().first { it.startsWith("VmRSS") }.filter { it.isDigit() }.toInt() / 1024); File(out, "$n.jpg").writeBytes(s.render(t).encodeToData(org.jetbrains.skia.EncodedImageFormat.JPEG, 88)!!.bytes) }
    fun ev(k: PointerEventType, x: Float, y: Float) = ui { s.sendPointerEvent(k, Offset(x, y), timeMillis = t / 1_000_000, type = androidx.compose.ui.input.pointer.PointerType.Touch) }
    fun tap(x: Float, y: Float) { ev(PointerEventType.Press, x, y); run(48); ev(PointerEventType.Release, x, y) }
    run(2500); shot("a0_settings")
    // dock: saved is the middle one
    ev(PointerEventType.Press, 393f, 1618f); run(48); ev(PointerEventType.Release, 393f, 1618f); run(64); shot("a1_dock_moving"); run(1800); shot("a2_saved")
    println("before: " + Prefs.getString("fav_order"))
    tap(80f, 120f); run(500); shot("b0_arrange")
    ev(PointerEventType.Press, 590f, 380f); run(1100); ev(PointerEventType.Move, 560f, 420f); run(100); ev(PointerEventType.Move, 480f, 560f); run(100); ev(PointerEventType.Move, 330f, 700f); run(120); shot("b1_dragging")
    ev(PointerEventType.Move, 200f, 800f); run(600); shot("b2_over"); ev(PointerEventType.Release, 200f, 800f); run(600); shot("b3_dropped")
    println("after: " + Prefs.getString("fav_order"))
    // home: a kind card jumps to its own tab
    tap(80f, 120f); run(300); ev(PointerEventType.Press, 640f, 1618f); run(48); ev(PointerEventType.Release, 640f, 1618f); run(6000); shot("c00"); tap(393f, 980f); run(1500); shot("c01"); tap(393f, 1242f); run(1500); shot("c0_home")
    ui { s.sendPointerEvent(PointerEventType.Scroll, Offset(390f, 900f), scrollDelta = Offset(0f, 5f)) }; run(1500); shot("c1_scrolled")
    tap(400f, a.getOrNull(1)?.toFloat() ?: 700f); run(3500); shot("c2_kind")
    // × wipes a card away
    Prefs.setString("merged_seen", ""); ui { IosApp.nav.reset(com.smrh.zujaj.ui.Screen.Home) }; com.smrh.zujaj.ui.homeStartTab = 0; ui { IosApp.nav.tab = 0 }; run(2500)
    ui { s.sendPointerEvent(PointerEventType.Scroll, Offset(390f, 900f), scrollDelta = Offset(0f, 5f)) }; run(1200); shot("d0")
    val y = a.getOrNull(2)?.toFloat() ?: 1200f
    tap(110f, y); run(150); shot("d1"); run(140); shot("d2"); run(700); shot("d3")
    // the language changes where you are
    ui { IosApp.nav.tab = 4 }; run(900); IosApp.nav.clock = { System.nanoTime() / 1000 }; ui { IosApp.nav.go(com.smrh.zujaj.ui.Screen.SettingsGroup("look")) }; run(1200); shot("e0")
    com.smrh.zujaj.ui.LangSwitch.to("en"); run(110); shot("e1"); run(330); shot("e2"); run(1200); shot("e3")
    ui { IosApp.nav.back() }; run(1000); shot("e4"); println("tab " + IosApp.nav.tab)
    kotlin.system.exitProcess(0)
}
private object MOwner : androidx.lifecycle.LifecycleOwner { private val r = androidx.lifecycle.LifecycleRegistry.createUnsafe(this).apply { currentState = androidx.lifecycle.Lifecycle.State.RESUMED }; override val lifecycle: androidx.lifecycle.Lifecycle get() = r }
