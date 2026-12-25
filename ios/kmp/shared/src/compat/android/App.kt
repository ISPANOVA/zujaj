package android.app
/** the one screen of the app; the purchase and advert code only needs to know it is there */
open class Activity : android.content.Context() { fun finish() {}; val window: android.view.Window? get() = android.view.Window; val isFinishing get() = false }
object SearchManager { const val QUERY = "query" }
class DatePickerDialog(c: android.content.Context, private val cb: (Any?, Int, Int, Int) -> Unit, private val y: Int, private val m: Int, private val d: Int) { fun show() = zcompat.Host.dateDialog(zcompat.DateAsk(false, y, m, d) { a, b, c -> cb(null, a, b, c) }) }
class TimePickerDialog(c: android.content.Context, private val cb: (Any?, Int, Int) -> Unit, private val h: Int, private val m: Int, is24: Boolean) { fun show() = zcompat.Host.dateDialog(zcompat.DateAsk(true, h, m, 0) { a, b, _ -> cb(null, a, b) }) }
object TheActivity : Activity()
