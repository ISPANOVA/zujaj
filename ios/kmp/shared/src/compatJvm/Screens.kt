package check

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.ui.IosApp
import com.smrh.zujaj.ui.IosRoot
import kotlinx.coroutines.Dispatchers
import java.io.File

/** Pictures of the app's screens without a phone. args: out folder, language, then what to open… */
fun main(a: Array<String>) {
    val out = File(a[0]).apply { mkdirs() }
    zcompat.assetRoot = File("../../zassets"); zcompat.Storage.root = "/tmp/zstore"; zcompat.Host.testing = true
    zcompat.Host.density = 2f; zcompat.Host.widthPx = 786; zcompat.Host.heightPx = 1704
    com.smrh.zujaj.billing.StoreLink.trialBuild = true
    Prefs.init(zcompat.Host.context); Prefs.appLanguage = a[1]
    listOf("onboarded", "loc_asked", "starter_done", "merged_seen").forEach { Prefs.setString(it, "1") }
    javax.swing.SwingUtilities.invokeAndWait { IosApp.start() }
    for (w in a.drop(2)) {
        javax.swing.SwingUtilities.invokeAndWait { IosApp.nav.reset(com.smrh.zujaj.ui.Screen.Home); if (w != "home") { IosApp.nav.clock = { System.nanoTime() / 1000 }; IosApp.open(w) } }
        var s: ImageComposeScene? = null
        javax.swing.SwingUtilities.invokeAndWait { s = ImageComposeScene(786, 1704, Density(2f), Dispatchers.Main) { CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides Owner) { IosRoot() } } }
        var img: org.jetbrains.skia.Image? = null
        for (i in 0..60) { javax.swing.SwingUtilities.invokeAndWait { img = s!!.render(i * 100_000_000L) }; Thread.sleep(60) }
        File(out, "scr_${a[1]}_${w.replace(':', '_')}.jpg").writeBytes(img!!.encodeToData(org.jetbrains.skia.EncodedImageFormat.JPEG, 85)!!.bytes)
        println(w); javax.swing.SwingUtilities.invokeAndWait { s!!.close() }
    }
    kotlin.system.exitProcess(0)
}

private object Owner : androidx.lifecycle.LifecycleOwner { private val r = androidx.lifecycle.LifecycleRegistry.createUnsafe(this).apply { currentState = androidx.lifecycle.Lifecycle.State.RESUMED }; override val lifecycle get() = r }
