@file:Suppress("unused")
package zcompat

import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController
import com.smrh.zujaj.billing.StoreLink
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.ui.IosApp
import com.smrh.zujaj.ui.IosRoot
import com.smrh.zujaj.ui.Z
import kotlin.experimental.ExperimentalNativeApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.cinterop.useContents
import platform.Foundation.*
import platform.UIKit.*
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** The parts only Swift can do. */
interface Side {
    /** answers with the /zujaj/… paths of the copies (see [ZujajMain.inbox]) */
    fun pickPhotos(max: Int, done: (List<String>) -> Unit)
    fun pickContact(done: (String, String, String) -> Unit)
    fun savePhoto(path: String, done: (Boolean) -> Unit)
    fun cutOut(photo: String, mask: String): Boolean
    fun reloadWidgets()
    fun review()
    fun products(each: (String, String, Boolean) -> Unit)
    fun buy(id: String, done: (String) -> Unit)
    fun owned(done: (List<String>) -> Unit)
}

/** What Swift calls from the app. */
object ZujajMain {
    var side: Side? = null
    private fun main(b: () -> Unit) { if (NSThread.isMainThread) b() else dispatch_async(dispatch_get_main_queue()) { b() } }
    private val ticks by lazy { UISelectionFeedbackGenerator() }

    /** Once, before the first screen. [test] = automatic screenshots; [trial] = installed outside the App Store. */
    fun start(test: Boolean, trial: Boolean) {
        setUnhandledExceptionHook { e -> runCatching { java.io.File("/zujaj/files/last_crash.txt").writeText("Zujaj ${com.smrh.zujaj.BuildConfig.VERSION_NAME} · iOS ${UIDevice.currentDevice.systemVersion} · ${phoneModel()}\n\n" + e.stackTraceToString().take(12000)) }; terminateWithUnhandledException(e) }
        Host.testing = test; StoreLink.trialBuild = trial
        screen(); basics()
        Host.open = { u -> main { val s = if (u == "app-settings:") UIApplicationOpenSettingsURLString else if (u.startsWith("comgooglemaps://") && u.length == 16) u else u
            NSURL.URLWithString(s)?.let { n -> UIApplication.sharedApplication.openURL(n, emptyMap<Any?, Any>()) { ok -> if (!ok) Host.toast.value = monotonic() to com.smrh.zujaj.ui.tr("That app isn't on this iPhone", "التطبيق ده مش على الآيفون") } } }; true }
        Host.share = { t, files -> main {
            val items = ArrayList<Any>(); files.forEach { f -> items.add(NSURL.fileURLWithPath(Storage.real(f))) }; t?.let { items.add(it) }
            val c = UIActivityViewController(items, null); val top = top()
            c.popoverPresentationController?.let { p -> p.sourceView = top?.view; p.sourceRect = platform.CoreGraphics.CGRectMake((top?.view?.bounds?.useContents { size.width } ?: 300.0) / 2, 200.0, 1.0, 1.0) }
            top?.presentViewController(c, true, null) } }
        Host.haptic = { k -> main { when (k) { 4 -> { ticks.selectionChanged(); ticks.prepare() }; 16 -> UINotificationFeedbackGenerator().notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess); else -> UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight).impactOccurred() } } }
        Host.clipboardGet = { if (UIPasteboard.generalPasteboard.hasStrings) UIPasteboard.generalPasteboard.string else null }
        Host.clipboardSet = { UIPasteboard.generalPasteboard.string = it }
        Host.askLocation = { d -> main { Place.ask(d) } }
        Host.askNotifications = { d -> Notes.ask(d) }
        Host.notificationsAllowed = { Notes.allowed() }; Notes.check()
        Host.icon = { i -> main { UIApplication.sharedApplication.setAlternateIconName(ICONS[i], null) } }
        Host.currentIcon = { ICONS.indexOf(UIApplication.sharedApplication.alternateIconName).coerceAtLeast(0) }
        side?.let { x ->
            Host.pickPhotos = { n, d -> main { x.pickPhotos(n, d) } }
            Host.pickContact = { d -> main { x.pickContact { a, b, c -> d(if (a.isBlank() && b.isBlank()) null else Triple(a, b, c)) } } }
            Host.savePhoto = { b, d -> runCatching { android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size)?.let { java.io.File("/zujaj/files/wall_seen.jpg").writeBytes(android.graphics.Bitmap.createScaledBitmap(it, 90, 195, true).encode(android.graphics.Bitmap.CompressFormat.JPEG, 85)!!) } }; val f = java.io.File("/zujaj/cache/save.png"); f.writeBytes(b); x.savePhoto(f.real, d) }
            Host.segment = { b -> val a = java.io.File("/zujaj/cache/seg_in.jpg"); val o = java.io.File("/zujaj/cache/seg_out.png"); o.delete(); a.writeBytes(b); if (x.cutOut(a.real, o.real) && o.exists()) o.readBytes() else null }
            Host.reloadWidgets = { main { x.reloadWidgets() } }; Host.review = { main { x.review() } }
            StoreLink.load = { d -> x.products(d) }; StoreLink.buy = { id, d -> main { x.buy(id, d) } }; StoreLink.owned = { d -> x.owned { l -> main { d(l) } } }
        }
        IosApp.start()
        if (test) { // what the control panel's door rests on
            Secret.set("test", "س1"); val kept = Secret.get("test"); Secret.set("test", null)
            NSLog("ZUJAJ door: sha ${com.smrh.zujaj.ui.AdminSession.sha("abc") == "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"} keychain ${kept == "س1" && Secret.get("test") == null} service ${com.smrh.zujaj.ui.AdminSession.otpUrl(Host.context).isNotEmpty()}")
        }
    }
    private val ICONS = listOf(null, "IconViolet", "IconGold", "IconLight", "IconMint", "IconRose")
    /** shared with the widgets */
    fun basics() {
        val d = UIDevice.currentDevice
        Host.model = phoneModel(); Host.osVersion = d.systemVersion
        Host.is24h = NSDateFormatter.dateFormatFromTemplate("j", 0u, NSLocale.currentLocale)?.contains("a") != true
    }
    fun screen() {
        val s = UIScreen.mainScreen; Host.density = s.scale.toFloat()
        s.nativeBounds.useContents { Host.widthPx = size.width.toInt(); Host.heightPx = size.height.toInt() }
        Host.dark = UITraitCollection.currentTraitCollection.userInterfaceStyle != UIUserInterfaceStyle.UIUserInterfaceStyleLight
        Host.reducedMotion = UIAccessibilityIsReduceMotionEnabled()
    }
    fun top(): UIViewController? { var c = UIApplication.sharedApplication.keyWindow?.rootViewController; while (c?.presentedViewController != null) c = c.presentedViewController; return c }
    fun viewController(): UIViewController = ComposeUIViewController(configure = { onFocusBehavior = OnFocusBehavior.DoNothing; enforceStrictPlistSanityCheck = false }) { IosRoot() }
    fun resume() { screen(); Notes.check(); IosApp.resume() }
    fun link(url: String) = IosApp.link(url)
    fun open(what: String) = IosApp.open(what)
    fun lightBars() = Z.light
    /** a new file for something Swift brings in: the real path to write to; its app path is "/zujaj/files/<name>" */
    fun inbox(name: String): String { java.io.File("/zujaj/files/in").mkdirs(); return Storage.real("/zujaj/files/$name") }
    /** background refresh */
    suspend fun refresh() = com.smrh.zujaj.widget.Scheduler.refresh(Host.context)
    fun phoneModel(): String = NSProcessInfo.processInfo.environment["SIMULATOR_DEVICE_NAME"]?.toString() ?: MODELS[machine()] ?: UIDevice.currentDevice.model
    private fun machine() = kotlinx.cinterop.memScoped { val u = alloc<platform.posix.utsname>(); platform.posix.uname(u.ptr); u.machine.toKString() }
    private val MODELS = mapOf(
        "iPhone11,2" to "iPhone XS", "iPhone11,4" to "iPhone XS Max", "iPhone11,6" to "iPhone XS Max", "iPhone11,8" to "iPhone XR", "iPhone12,1" to "iPhone 11", "iPhone12,3" to "iPhone 11 Pro", "iPhone12,5" to "iPhone 11 Pro Max", "iPhone12,8" to "iPhone SE",
        "iPhone13,1" to "iPhone 12 mini", "iPhone13,2" to "iPhone 12", "iPhone13,3" to "iPhone 12 Pro", "iPhone13,4" to "iPhone 12 Pro Max", "iPhone14,4" to "iPhone 13 mini", "iPhone14,5" to "iPhone 13", "iPhone14,2" to "iPhone 13 Pro", "iPhone14,3" to "iPhone 13 Pro Max", "iPhone14,6" to "iPhone SE",
        "iPhone14,7" to "iPhone 14", "iPhone14,8" to "iPhone 14 Plus", "iPhone15,2" to "iPhone 14 Pro", "iPhone15,3" to "iPhone 14 Pro Max", "iPhone15,4" to "iPhone 15", "iPhone15,5" to "iPhone 15 Plus", "iPhone16,1" to "iPhone 15 Pro", "iPhone16,2" to "iPhone 15 Pro Max",
        "iPhone17,3" to "iPhone 16", "iPhone17,4" to "iPhone 16 Plus", "iPhone17,1" to "iPhone 16 Pro", "iPhone17,2" to "iPhone 16 Pro Max", "iPhone17,5" to "iPhone 16e", "iPhone18,3" to "iPhone 17", "iPhone18,1" to "iPhone 17 Pro", "iPhone18,2" to "iPhone 17 Pro Max", "iPhone18,4" to "iPhone Air",
    )
}
