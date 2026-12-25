package java.time.chrono

import java.time.LocalDate
import java.time.temporal.ChronoField
import kotlin.concurrent.Volatile
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierIslamicUmmAlQura
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeZoneForSecondsFromGMT

/** Umm al-Qura dates, from the phone's own calendar (the same tables Android uses). */
class HijrahDate private constructor(private val y: Int, private val m: Int, private val d: Int) {
    fun get(f: ChronoField) = when (f) { ChronoField.DAY_OF_MONTH -> d; ChronoField.MONTH_OF_YEAR -> m; ChronoField.YEAR -> y }
    companion object {
        private val cal by lazy { NSCalendar.calendarWithIdentifier(NSCalendarIdentifierIslamicUmmAlQura)!!.apply { timeZone = NSTimeZone.timeZoneForSecondsFromGMT(0) } }
        fun from(x: LocalDate): HijrahDate {
            val c = cal.components(NSCalendarUnitDay or NSCalendarUnitMonth or NSCalendarUnitYear, NSDate.dateWithTimeIntervalSince1970(x.toEpochDay() * 86400.0 + 43200))
            return HijrahDate(c.year.toInt(), c.month.toInt(), c.day.toInt())
        }
    }
}
