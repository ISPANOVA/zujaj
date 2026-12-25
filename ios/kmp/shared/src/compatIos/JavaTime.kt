@file:Suppress("unused", "UNUSED_PARAMETER")
package java.time

import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.util.Locale
import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.resetSystemTimeZone
import platform.Foundation.timeZoneForSecondsFromGMT
import platform.Foundation.timeZoneWithName
import zcompat.Clock

/* The part of java.time the app uses, for iOS. Time zones and their summer-time rules come from the phone. */

interface TemporalAdjusterLike
private fun fdiv(a: Long, b: Long): Long { val q = a / b; return if ((a xor b) < 0 && q * b != a) q - 1 else q }
private fun fmod(a: Long, b: Long): Long = a - fdiv(a, b) * b

enum class DayOfWeek {
    MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY;
    val value get() = ordinal + 1
    fun plus(d: Long) = entries[fmod(ordinal + d, 7).toInt()]
    fun minus(d: Long) = plus(-d)
    fun getDisplayName(s: TextStyle, l: Locale) = Names.day(ordinal, l, s == TextStyle.FULL)
    companion object { fun of(v: Int) = entries[v - 1] }
}
enum class Month {
    JANUARY, FEBRUARY, MARCH, APRIL, MAY, JUNE, JULY, AUGUST, SEPTEMBER, OCTOBER, NOVEMBER, DECEMBER;
    val value get() = ordinal + 1
    fun getDisplayName(s: TextStyle, l: Locale) = Names.month(ordinal, l, s == TextStyle.FULL)
    companion object { fun of(v: Int) = entries[v - 1] }
}
internal object Names {
    private val dEn = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val dAr = listOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")
    private val mEn = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val mAr = listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
    private val other = mapOf(
        "fr" to (listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche") to listOf("janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre")),
        "tr" to (listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar") to listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")),
        "id" to (listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu") to listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")),
        "ur" to (listOf("پیر", "منگل", "بدھ", "جمعرات", "جمعہ", "ہفتہ", "اتوار") to listOf("جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون", "جولائی", "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر")),
    )
    private fun cut(s: String, l: Locale, full: Boolean) = if (full || l.language == "ar" || l.language == "ur") s else s.take(3)
    fun day(i: Int, l: Locale, full: Boolean) = cut(if (l.language == "ar") dAr[i] else other[l.language]?.first?.get(i) ?: dEn[i], l, full)
    fun month(i: Int, l: Locale, full: Boolean) = cut(if (l.language == "ar") mAr[i] else other[l.language]?.second?.get(i) ?: mEn[i], l, full)
}

open class ZoneId internal constructor(internal val tz: NSTimeZone, val id: String) {
    internal open fun offsetAt(epochSec: Long): Int = tz.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(epochSec.toDouble())).toInt()
    internal open fun offsetOf(local: Long): Int { val a = offsetAt(local - offsetAt(local)); val b = offsetAt(local - a); return if (a == b) a else offsetAt(local - minOf(a, b)).let { if (offsetAt(local - it) == it) it else a } }
    override fun toString() = id
    override fun equals(other: Any?) = other is ZoneId && other.id == id
    override fun hashCode() = id.hashCode()
    companion object {
        fun systemDefault(): ZoneId { NSTimeZone.resetSystemTimeZone(); return NSTimeZone.localTimeZone.let { ZoneId(it, it.name) } }
        fun of(id: String): ZoneId = if (id == "UTC" || id == "Z" || id == "GMT") ZoneOffset.UTC else ZoneId(NSTimeZone.timeZoneWithName(id) ?: throw DateTimeException("Unknown time-zone ID: $id"), id)
    }
}
class ZoneOffset private constructor(val totalSeconds: Int) : ZoneId(NSTimeZone.timeZoneForSecondsFromGMT(totalSeconds.toLong()), if (totalSeconds == 0) "Z" else name(totalSeconds)) {
    override fun offsetAt(epochSec: Long) = totalSeconds
    override fun offsetOf(local: Long) = totalSeconds
    companion object {
        val UTC = ZoneOffset(0)
        private fun name(s: Int): String { val a = kotlin.math.abs(s); return (if (s < 0) "-" else "+") + (a / 3600).toString().padStart(2, '0') + ":" + (a % 3600 / 60).toString().padStart(2, '0') }
        fun ofTotalSeconds(s: Int) = if (s == 0) UTC else ZoneOffset(s)
        fun ofHours(h: Int) = ofTotalSeconds(h * 3600)
    }
}
class DateTimeException(m: String) : RuntimeException(m)

class Instant private constructor(private val ms: Long) : Comparable<Instant> {
    fun toEpochMilli() = ms
    val epochSecond get() = fdiv(ms, 1000)
    fun atZone(z: ZoneId) = ZonedDateTime.ofInstant(this, z)
    fun plusMillis(v: Long) = Instant(ms + v)
    fun plusSeconds(v: Long) = Instant(ms + v * 1000)
    fun isBefore(o: Instant) = ms < o.ms
    fun isAfter(o: Instant) = ms > o.ms
    override fun compareTo(other: Instant) = ms.compareTo(other.ms)
    override fun equals(other: Any?) = other is Instant && other.ms == ms
    override fun hashCode() = ms.hashCode()
    companion object {
        fun now() = Instant(Clock.now())
        fun ofEpochMilli(m: Long) = Instant(m)
        fun ofEpochSecond(s: Long) = Instant(s * 1000)
        fun parse(s: String): Instant = OffsetDateTime.parse(s).toInstant()
    }
}

class LocalTime private constructor(val hour: Int, val minute: Int, val second: Int, val nano: Int) : Comparable<LocalTime> {
    fun toSecondOfDay() = hour * 3600 + minute * 60 + second
    fun toNanoOfDay() = toSecondOfDay() * 1_000_000_000L + nano
    fun isBefore(o: LocalTime) = compareTo(o) < 0
    fun isAfter(o: LocalTime) = compareTo(o) > 0
    fun plusMinutes(m: Long) = ofSecondOfDay(fmod(toSecondOfDay() + m * 60, 86400))
    fun plusHours(h: Long) = plusMinutes(h * 60)
    fun format(f: DateTimeFormatter) = f.format(LocalDate.ofEpochDay(0).atTime(this).atZone(ZoneOffset.UTC))
    override fun compareTo(other: LocalTime) = toNanoOfDay().compareTo(other.toNanoOfDay())
    override fun equals(other: Any?) = other is LocalTime && compareTo(other) == 0
    override fun hashCode() = toNanoOfDay().hashCode()
    override fun toString() = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}" + if (second > 0) ":" + second.toString().padStart(2, '0') else ""
    companion object {
        val MIDNIGHT = LocalTime(0, 0, 0, 0)
        fun now() = ZonedDateTime.now().toLocalTime()
        fun now(z: ZoneId) = ZonedDateTime.now(z).toLocalTime()
        fun of(h: Int, m: Int, s: Int = 0, n: Int = 0) = LocalTime(h, m, s, n)
        fun ofSecondOfDay(s: Long) = LocalTime((s / 3600).toInt(), (s % 3600 / 60).toInt(), (s % 60).toInt(), 0)
        fun parse(s: String): LocalTime { val p = s.split(":"); return LocalTime(p[0].toInt(), p[1].toInt(), p.getOrNull(2)?.take(2)?.toInt() ?: 0, 0) }
    }
}

class LocalDate private constructor(val year: Int, val monthValue: Int, val dayOfMonth: Int) : Comparable<LocalDate> {
    val month get() = Month.of(monthValue)
    val dayOfWeek get() = DayOfWeek.of(fmod(toEpochDay() + 3, 7).toInt() + 1)
    val dayOfYear get() = (toEpochDay() - of(year, 1, 1).toEpochDay()).toInt() + 1
    fun isLeapYear() = leap(year)
    fun lengthOfMonth() = len(year, monthValue)
    fun lengthOfYear() = if (leap(year)) 366 else 365
    fun toEpochDay(): Long {
        val y = if (monthValue <= 2) year - 1L else year.toLong(); val era = fdiv(y, 400); val yoe = y - era * 400
        val doy = (153 * (monthValue + (if (monthValue > 2) -3 else 9)) + 2) / 5 + dayOfMonth - 1
        return era * 146097 + yoe * 365 + yoe / 4 - yoe / 100 + doy - 719468
    }
    fun plusDays(d: Long) = if (d == 0L) this else ofEpochDay(toEpochDay() + d)
    fun minusDays(d: Long) = plusDays(-d)
    fun plusWeeks(w: Long) = plusDays(w * 7)
    fun minusWeeks(w: Long) = plusDays(-w * 7)
    fun plusMonths(m: Long): LocalDate { val t = year * 12L + monthValue - 1 + m; val y = fdiv(t, 12).toInt(); val mo = fmod(t, 12).toInt() + 1; return LocalDate(y, mo, minOf(dayOfMonth, len(y, mo))) }
    fun minusMonths(m: Long) = plusMonths(-m)
    fun plusYears(y: Long) = plusMonths(y * 12)
    fun minusYears(y: Long) = plusMonths(-y * 12)
    fun withDayOfMonth(d: Int) = of(year, monthValue, d)
    fun withMonth(m: Int) = LocalDate(year, m, minOf(dayOfMonth, len(year, m)))
    fun withYear(y: Int) = LocalDate(y, monthValue, minOf(dayOfMonth, len(y, monthValue)))
    fun withDayOfYear(d: Int) = of(year, 1, 1).plusDays(d - 1L)
    fun isBefore(o: LocalDate) = compareTo(o) < 0
    fun isAfter(o: LocalDate) = compareTo(o) > 0
    fun isEqual(o: LocalDate) = compareTo(o) == 0
    fun atStartOfDay() = LocalDateTime(this, LocalTime.MIDNIGHT)
    fun atStartOfDay(z: ZoneId) = ZonedDateTime.of(atStartOfDay(), z)
    fun atTime(h: Int, m: Int) = LocalDateTime(this, LocalTime.of(h, m))
    fun atTime(t: LocalTime) = LocalDateTime(this, t)
    fun get(f: Any): Int = when (f) {
        java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR -> { val th = plusDays(4L - dayOfWeek.value); (th.dayOfYear - 1) / 7 + 1 }
        ChronoField.DAY_OF_MONTH -> dayOfMonth; ChronoField.MONTH_OF_YEAR -> monthValue; ChronoField.YEAR -> year
        else -> throw DateTimeException("Unsupported field")
    }
    fun format(f: DateTimeFormatter) = f.format(atStartOfDay().atZone(ZoneOffset.UTC))
    fun until(o: LocalDate): Period = Period.between(this, o)
    override fun compareTo(other: LocalDate) = (year * 512 + monthValue * 32 + dayOfMonth).compareTo(other.year * 512 + other.monthValue * 32 + other.dayOfMonth)
    override fun equals(other: Any?) = other is LocalDate && compareTo(other) == 0
    override fun hashCode() = year * 512 + monthValue * 32 + dayOfMonth
    override fun toString() = "${year.toString().padStart(4, '0')}-${monthValue.toString().padStart(2, '0')}-${dayOfMonth.toString().padStart(2, '0')}"
    companion object {
        private fun leap(y: Int) = y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)
        internal fun len(y: Int, m: Int) = when (m) { 2 -> if (leap(y)) 29 else 28; 4, 6, 9, 11 -> 30; else -> 31 }
        fun now() = ZonedDateTime.now().toLocalDate()
        fun now(z: ZoneId) = ZonedDateTime.now(z).toLocalDate()
        fun of(y: Int, m: Int, d: Int): LocalDate { if (m !in 1..12 || d !in 1..len(y, m)) throw DateTimeException("Invalid date $y-$m-$d"); return LocalDate(y, m, d) }
        fun of(y: Int, m: Month, d: Int) = of(y, m.value, d)
        fun ofYearDay(y: Int, d: Int) = of(y, 1, 1).plusDays(d - 1L)
        fun ofEpochDay(e: Long): LocalDate {
            val z = e + 719468; val era = fdiv(z, 146097); val doe = z - era * 146097; val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100); val mp = (5 * doy + 2) / 153; val m = (if (mp < 10) mp + 3 else mp - 9).toInt()
            return LocalDate((yoe + era * 400 + if (m <= 2) 1 else 0).toInt(), m, (doy - (153 * mp + 2) / 5 + 1).toInt())
        }
        fun parse(s: String): LocalDate { val p = s.split("-"); return of(p[0].toInt(), p[1].toInt(), p[2].take(2).toInt()) }
    }
}

class LocalDateTime internal constructor(private val d: LocalDate, private val t: LocalTime) : Comparable<LocalDateTime> {
    val year get() = d.year; val monthValue get() = d.monthValue; val month get() = d.month; val dayOfMonth get() = d.dayOfMonth; val dayOfWeek get() = d.dayOfWeek; val dayOfYear get() = d.dayOfYear
    val hour get() = t.hour; val minute get() = t.minute; val second get() = t.second; val nano get() = t.nano
    fun toLocalDate() = d
    fun toLocalTime() = t
    internal fun local() = d.toEpochDay() * 86400 + t.toSecondOfDay()
    fun atZone(z: ZoneId) = ZonedDateTime.of(this, z)
    fun toInstant(o: ZoneOffset) = Instant.ofEpochMilli((local() - o.totalSeconds) * 1000 + t.nano / 1_000_000)
    fun plusDays(v: Long) = LocalDateTime(d.plusDays(v), t)
    fun plusHours(v: Long) = plusMinutes(v * 60)
    fun plusMinutes(v: Long): LocalDateTime { val s = local() + v * 60; return LocalDateTime(LocalDate.ofEpochDay(fdiv(s, 86400)), LocalTime.of((fmod(s, 86400) / 3600).toInt(), (fmod(s, 86400) % 3600 / 60).toInt(), (fmod(s, 60)).toInt(), t.nano)) }
    fun isBefore(o: LocalDateTime) = compareTo(o) < 0
    fun isAfter(o: LocalDateTime) = compareTo(o) > 0
    override fun compareTo(other: LocalDateTime) = d.compareTo(other.d).let { if (it != 0) it else t.compareTo(other.t) }
    override fun equals(other: Any?) = other is LocalDateTime && compareTo(other) == 0
    override fun hashCode() = d.hashCode() * 31 + t.hashCode()
    override fun toString() = "${d}T$t"
    companion object {
        fun now() = ZonedDateTime.now().toLocalDateTime()
        fun now(z: ZoneId) = ZonedDateTime.now(z).toLocalDateTime()
        fun of(y: Int, mo: Int, day: Int, h: Int, m: Int, s: Int = 0) = LocalDateTime(LocalDate.of(y, mo, day), LocalTime.of(h, m, s))
        fun of(d: LocalDate, t: LocalTime) = LocalDateTime(d, t)
        fun ofInstant(i: Instant, z: ZoneId) = ZonedDateTime.ofInstant(i, z).toLocalDateTime()
        fun parse(s: String): LocalDateTime = LocalDateTime(LocalDate.parse(s.take(10)), LocalTime.parse(s.substring(11)))
    }
}

class ZonedDateTime private constructor(private val ldt: LocalDateTime, val zone: ZoneId, val offset: ZoneOffset) : Comparable<ZonedDateTime> {
    val year get() = ldt.year; val monthValue get() = ldt.monthValue; val month get() = ldt.month; val dayOfMonth get() = ldt.dayOfMonth; val dayOfWeek get() = ldt.dayOfWeek; val dayOfYear get() = ldt.dayOfYear
    val hour get() = ldt.hour; val minute get() = ldt.minute; val second get() = ldt.second; val nano get() = ldt.nano
    fun toLocalDate() = ldt.toLocalDate()
    fun toLocalTime() = ldt.toLocalTime()
    fun toLocalDateTime() = ldt
    fun toInstant() = ldt.toInstant(offset)
    fun toEpochSecond() = toInstant().epochSecond
    fun withZoneSameInstant(z: ZoneId) = ofInstant(toInstant(), z)
    fun plusSeconds(v: Long) = ofInstant(toInstant().plusSeconds(v), zone)
    fun plusMinutes(v: Long) = plusSeconds(v * 60)
    fun plusHours(v: Long) = plusSeconds(v * 3600)
    fun minusHours(v: Long) = plusHours(-v)
    fun minusMinutes(v: Long) = plusMinutes(-v)
    private fun date(d: LocalDate) = of(LocalDateTime(d, ldt.toLocalTime()), zone)
    fun plusDays(v: Long) = date(toLocalDate().plusDays(v))
    fun minusDays(v: Long) = plusDays(-v)
    fun plusWeeks(v: Long) = plusDays(v * 7)
    fun plusMonths(v: Long) = date(toLocalDate().plusMonths(v))
    fun plusYears(v: Long) = date(toLocalDate().plusYears(v))
    private fun time(t: LocalTime) = of(LocalDateTime(toLocalDate(), t), zone)
    fun withHour(v: Int) = time(LocalTime.of(v, minute, second, nano))
    fun withMinute(v: Int) = time(LocalTime.of(hour, v, second, nano))
    fun withSecond(v: Int) = time(LocalTime.of(hour, minute, v, nano))
    fun withNano(v: Int) = time(LocalTime.of(hour, minute, second, v))
    fun isBefore(o: ZonedDateTime) = compareTo(o) < 0
    fun isAfter(o: ZonedDateTime) = compareTo(o) > 0
    fun format(f: DateTimeFormatter) = f.format(this)
    override fun compareTo(other: ZonedDateTime) = toInstant().compareTo(other.toInstant())
    override fun equals(other: Any?) = other is ZonedDateTime && other.ldt == ldt && other.zone == zone
    override fun hashCode() = ldt.hashCode()
    override fun toString() = "$ldt$offset[$zone]"
    companion object {
        fun now() = ofInstant(Instant.now(), ZoneId.systemDefault())
        fun now(z: ZoneId) = ofInstant(Instant.now(), z)
        fun ofInstant(i: Instant, z: ZoneId): ZonedDateTime {
            val off = z.offsetAt(i.epochSecond); val s = i.epochSecond + off; val sod = fmod(s, 86400)
            return ZonedDateTime(LocalDateTime(LocalDate.ofEpochDay(fdiv(s, 86400)), LocalTime.of((sod / 3600).toInt(), (sod % 3600 / 60).toInt(), (sod % 60).toInt(), (fmod(i.toEpochMilli(), 1000) * 1_000_000).toInt())), z, ZoneOffset.ofTotalSeconds(off))
        }
        fun of(l: LocalDateTime, z: ZoneId): ZonedDateTime { val o = z.offsetOf(l.local()); return ofInstant(Instant.ofEpochMilli((l.local() - o) * 1000 + l.nano / 1_000_000), z) }
        fun of(d: LocalDate, t: LocalTime, z: ZoneId) = of(LocalDateTime(d, t), z)
    }
}
class OffsetDateTime private constructor(private val l: LocalDateTime, val offset: ZoneOffset) {
    fun toInstant() = l.toInstant(offset)
    fun toLocalDateTime() = l
    fun toLocalDate() = l.toLocalDate()
    fun plusHours(h: Long) = OffsetDateTime(l.plusHours(h), offset)
    fun isAfter(o: OffsetDateTime) = toInstant().isAfter(o.toInstant())
    fun isBefore(o: OffsetDateTime) = toInstant().isBefore(o.toInstant())
    fun toEpochSecond() = toInstant().epochSecond
    fun atZoneSameInstant(z: ZoneId) = toInstant().atZone(z)
    companion object {
        fun parse(s: String): OffsetDateTime {
            val i = s.indexOfLast { it == 'Z' || it == '+' || it == '-' }.takeIf { it > 10 } ?: throw DateTimeException("no offset in $s")
            val o = s.substring(i); val sec = if (o == "Z") 0 else { val d = o.drop(1).replace(":", ""); (d.take(2).toInt() * 3600 + (d.drop(2).take(2).toIntOrNull() ?: 0) * 60) * if (o[0] == '-') -1 else 1 }
            return OffsetDateTime(LocalDateTime.parse(s.substring(0, i)), ZoneOffset.ofTotalSeconds(sec))
        }
    }
}
class YearMonth private constructor(val year: Int, val monthValue: Int) {
    fun lengthOfMonth() = LocalDate.len(year, monthValue)
    fun atDay(d: Int) = LocalDate.of(year, monthValue, d)
    fun atEndOfMonth() = atDay(lengthOfMonth())
    fun plusMonths(m: Long) = from(atDay(1).plusMonths(m))
    fun minusMonths(m: Long) = plusMonths(-m)
    override fun equals(other: Any?) = other is YearMonth && other.year == year && other.monthValue == monthValue
    override fun hashCode() = year * 16 + monthValue
    companion object { fun of(y: Int, m: Int) = YearMonth(y, m); fun from(d: LocalDate) = YearMonth(d.year, d.monthValue); fun now() = from(LocalDate.now()) }
}
class Period private constructor(val years: Int, val months: Int, val days: Int) {
    fun toTotalMonths() = years * 12L + months
    companion object {
        fun between(a: LocalDate, b: LocalDate): Period {
            var m = (b.year - a.year) * 12L + b.monthValue - a.monthValue; var d = b.dayOfMonth - a.dayOfMonth
            if (m > 0 && d < 0) { m--; d = (b.toEpochDay() - a.plusMonths(m).toEpochDay()).toInt() } else if (m < 0 && d > 0) { m++; d -= b.lengthOfMonth() }
            return Period((m / 12).toInt(), (m % 12).toInt(), d)
        }
    }
}
class Duration private constructor(private val ms: Long) {
    fun toMinutes() = ms / 60000; fun toHours() = ms / 3600000; fun toDays() = ms / 86400000; fun toMillis() = ms; val seconds get() = ms / 1000
    companion object { fun between(a: ZonedDateTime, b: ZonedDateTime) = Duration(b.toInstant().toEpochMilli() - a.toInstant().toEpochMilli()); fun ofMinutes(m: Long) = Duration(m * 60000); fun ofMillis(m: Long) = Duration(m) }
}
