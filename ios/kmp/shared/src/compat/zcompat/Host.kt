@file:Suppress("unused")
package zcompat

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.concurrent.Volatile

/** What the real app plugs in (UIKit things). The widget extension leaves the quiet defaults. */
object Host {
    /** the ready-made context everything receives */
    val context = Context()
    var density = 3f
    var widthPx = 1179
    var heightPx = 2556
    var is24h = false
    var dark = true
    var reducedMotion = false
    var model = "iPhone"
    var osVersion = ""
    var open: (String) -> Boolean = { false }
    var share: (text: String?, files: List<String>) -> Unit = { _, _ -> }
    var haptic: (Int) -> Unit = {}
    var clipboardGet: () -> String? = { null }
    var clipboardSet: (String) -> Unit = {}
    /** the photo picker: calls back with file paths */
    var pickPhotos: (max: Int, (List<String>) -> Unit) -> Unit = { _, d -> d(emptyList()) }
    /** one contact: name, phone, photo path */
    var pickContact: ((Triple<String, String, String>?) -> Unit) -> Unit = { it(null) }
    var savePhoto: (ByteArray, (Boolean) -> Unit) -> Unit = { _, d -> d(false) }
    var askLocation: ((Boolean) -> Unit) -> Unit = { it(false) }
    var askNotifications: ((Boolean) -> Unit) -> Unit = { it(false) }
    var notificationsAllowed: () -> Boolean = { false }
    var reloadWidgets: () -> Unit = {}
    /** bytes kept for team badges and photos (little in a widget) */
    var pictureCache = 12 * 1024 * 1024
    /** automatic screenshots: nothing is counted */
    var testing = false
    var icon: (Int) -> Unit = {}
    var currentIcon: () -> Int = { 0 }
    var review: () -> Unit = {}
    /** background segmentation: photo (PNG/JPEG bytes) → mask as alpha PNG */
    var segment: (ByteArray) -> ByteArray? = { null }
    var dateDialog: (DateAsk) -> Unit = { dialog.value = it }
    val dialog = MutableStateFlow<DateAsk?>(null)
    val toast = MutableStateFlow<Pair<Long, String>?>(null)
}
/** A date or a time to be picked by our own dialog. */
class DateAsk(val time: Boolean, val a: Int, val b: Int, val c: Int, val done: (Int, Int, Int) -> Unit)
