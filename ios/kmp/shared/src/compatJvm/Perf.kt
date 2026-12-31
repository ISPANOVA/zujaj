@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)
package check

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.scene.CanvasLayersComposeScene
import androidx.compose.ui.scene.ComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.ui.IosApp
import com.smrh.zujaj.ui.IosRoot
import com.smrh.zujaj.ui.Screen
import kotlinx.coroutines.Dispatchers

/** How long the app itself works for each frame (no drawing on a screen): scrolling home, opening a widget, coming back, resting. */
fun main(a: Array<String>) {
    zcompat.assetRoot = java.io.File("../../zassets"); zcompat.Storage.root = "/tmp/zstore"; zcompat.Host.testing = true
    zcompat.Host.density = 2f; zcompat.Host.widthPx = 786; zcompat.Host.heightPx = 1704
    com.smrh.zujaj.billing.StoreLink.trialBuild = true
    Prefs.init(zcompat.Host.context); Prefs.appLanguage = "ar"
    listOf("onboarded", "loc_asked", "starter_done", "merged_seen").forEach { Prefs.setString(it, "1") }
    val ui = { f: () -> Unit -> javax.swing.SwingUtilities.invokeAndWait { f() } }
    ui { IosApp.start(); IosApp.nav.reset(Screen.Home) }
    lateinit var s: ComposeScene; var t = 0L; var asked = 0
    ui { s = CanvasLayersComposeScene(Density(2f), size = IntSize(786, 1704), coroutineContext = Dispatchers.Main, invalidate = { asked++ })
        s.setContent { CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides POwner) { IosRoot() } } }
    fun frame(): Double { var ms = 0.0; ui { val r = org.jetbrains.skia.PictureRecorder(); val c = r.beginRecording(org.jetbrains.skia.Rect(0f, 0f, 786f, 1704f)); val b = System.nanoTime(); s.render(c.asComposeCanvas(), t); ms = (System.nanoTime() - b) / 1e6; r.finishRecordingAsPicture().close() }; t += 16_000_000L; Thread.sleep(12); return ms }
    fun rep(n: String, l: List<Double>) { val x = l.sorted(); println("%-12s frames %3d  avg %5.1f  p90 %5.1f  max %6.1f ms  over16ms %d".format(n, l.size, l.average(), x[(x.size * .9).toInt()], x.last(), l.count { it > 16 })) }
    repeat(260) { frame() }
    repeat(2) { round ->
        com.smrh.zujaj.remote.Flags.flags.value.promoId.let { Prefs.setString("promo_seen", it.toString()) }; repeat(60) { frame() }
        rep("scroll down$round", List(90) { ui { s.sendPointerEvent(PointerEventType.Scroll, Offset(390f, 900f), scrollDelta = Offset(0f, 0.5f)) }; frame() })
        rep("scroll up$round", List(60) { ui { s.sendPointerEvent(PointerEventType.Scroll, Offset(390f, 900f), scrollDelta = Offset(0f, -0.4f)) }; frame() })
        repeat(40) { frame() }
        IosApp.nav.clock = { System.nanoTime() / 1000 }
        ui { IosApp.nav.go(Screen.Editor("clock_neon")) }; rep("open$round", List(45) { frame() })
        ui { IosApp.nav.back() }; rep("back$round", List(45) { frame() })
        ui { IosApp.nav.go(Screen.Settings) }; rep("settings$round", List(45) { frame() })
        ui { IosApp.nav.back() }; rep("back$round", List(45) { frame() })
        repeat(80) { frame() }; asked = 0; rep("rest$round", List(60) { frame() }); println("redraws asked while resting (60 frames): $asked")
    }
    kotlin.system.exitProcess(0)
}
private object POwner : androidx.lifecycle.LifecycleOwner { private val r = androidx.lifecycle.LifecycleRegistry.createUnsafe(this).apply { currentState = androidx.lifecycle.Lifecycle.State.RESUMED }; override val lifecycle: androidx.lifecycle.Lifecycle get() = r }
