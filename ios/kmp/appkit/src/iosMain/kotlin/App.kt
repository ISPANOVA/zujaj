package zapp

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import platform.UIKit.UIViewController
import zcompat.ZujajMain

/** What Swift implements for the app; see zcompat.Side. */
interface PhoneSide : zcompat.Side

/** The whole app as Swift sees it. */
object ZujajCoreApp {
    fun start(side: PhoneSide, test: Boolean, trial: Boolean) { ZujajMain.side = side; ZujajMain.start(test, trial) }
    fun viewController(): UIViewController = ZujajMain.viewController()
    fun resume() = ZujajMain.resume()
    fun link(url: String) = ZujajMain.link(url)
    fun open(what: String) = ZujajMain.open(what)
    fun inbox(name: String) = ZujajMain.inbox(name)
    fun refresh(done: () -> Unit) { CoroutineScope(Dispatchers.Default).launch { runCatching { ZujajMain.refresh() }; done() } }
    fun tr(en: String, ar: String) = com.smrh.zujaj.ui.tr(en, ar)
    /** for the automatic screenshots: a few saved designs */
    fun seed(ids: List<String>) = ids.forEach { s -> com.smrh.zujaj.catalog.Catalog.byId(s)?.let { com.smrh.zujaj.widget.WidgetUpdater.add(it.defaultConfig()) } }
    fun tryPro() = com.smrh.zujaj.billing.Billing.tryPro(true)
    fun set(key: String, value: String) = com.smrh.zujaj.data.Prefs.setString(key, value)
}
