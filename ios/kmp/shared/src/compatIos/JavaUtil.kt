@file:Suppress("unused", "UNUSED_PARAMETER")
package java.util

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.NSUUID
import platform.Foundation.knownTimeZoneNames
import platform.Foundation.preferredLanguages
import zcompat.Clock

class Date(val time: Long = Clock.now()) : Comparable<Date> { override fun compareTo(other: Date) = time.compareTo(other.time); override fun equals(other: Any?) = other is Date && other.time == time; override fun hashCode() = time.hashCode() }

class Locale(val language: String, val country: String = "") {
    fun toLanguageTag() = if (country.isBlank()) language else "$language-$country"
    val displayLanguage get() = language
    override fun toString() = if (country.isBlank()) language else "${language}_$country"
    override fun equals(other: Any?) = other is Locale && other.language == language && other.country == country
    override fun hashCode() = toString().hashCode()
    companion object {
        val US = Locale("en", "US"); val ENGLISH = Locale("en"); val UK = Locale("en", "GB"); val ROOT = Locale("")
        fun getDefault(): Locale = forLanguageTag((NSLocale.preferredLanguages.firstOrNull() as? String) ?: "en")
        fun forLanguageTag(t: String): Locale { val p = t.split("-", "_"); return Locale(p[0], p.drop(1).firstOrNull { it.length == 2 && it.all { c -> c.isUpperCase() } } ?: "") }
    }
}
class TimeZone internal constructor(internal val zone: ZoneId) {
    val id get() = zone.id
    val displayName get() = zone.id
    fun getOffset(ms: Long) = zone.offsetAt(ms / 1000) * 1000
    val rawOffset get() = getOffset(Clock.now())
    companion object {
        fun getDefault() = TimeZone(ZoneId.systemDefault())
        fun getTimeZone(id: String) = TimeZone(runCatching { ZoneId.of(id) }.getOrDefault(java.time.ZoneOffset.UTC))
        fun getAvailableIDs(): Array<String> = NSTimeZone.knownTimeZoneNames.map { it.toString() }.toTypedArray()
    }
}
class UUID private constructor(private val s: String) { override fun toString() = s; companion object { fun randomUUID() = UUID(NSUUID().UUIDString.lowercase()) } }

/** java.util.Random, number for number: seeded scenes (stars, rain…) place everything where Android does. */
open class Random(seed: Long = Clock.now()) {
    private var s = (seed xor 0x5DEECE66DL) and ((1L shl 48) - 1)
    private var g = 0.0; private var have = false
    private fun next(b: Int): Int { s = (s * 0x5DEECE66DL + 0xBL) and ((1L shl 48) - 1); return (s ushr (48 - b)).toInt() }
    fun nextInt() = next(32)
    fun nextInt(n: Int): Int { if (n and -n == n) return ((n * next(31).toLong()) shr 31).toInt(); var b: Int; var v: Int; do { b = next(31); v = b % n } while (b - v + (n - 1) < 0); return v }
    fun nextLong() = (next(32).toLong() shl 32) + next(32)
    fun nextFloat() = next(24) / (1 shl 24).toFloat()
    fun nextDouble() = ((next(26).toLong() shl 27) + next(27)) * (1.0 / (1L shl 53))
    fun nextBoolean() = next(1) != 0
    fun nextGaussian(): Double {
        if (have) { have = false; return g }
        var a: Double; var b: Double; var q: Double
        do { a = 2 * nextDouble() - 1; b = 2 * nextDouble() - 1; q = a * a + b * b } while (q >= 1 || q == 0.0)
        val m = kotlin.math.sqrt(-2 * kotlin.math.ln(q) / q); g = b * m; have = true; return a * m
    }
}
object Collections { fun <T> swap(l: MutableList<T>, a: Int, b: Int) { val t = l[a]; l[a] = l[b]; l[b] = t } }
class Calendar private constructor() {
    private var z = ZonedDateTime.now()
    var timeInMillis: Long get() = z.toInstant().toEpochMilli(); set(v) { z = Instant.ofEpochMilli(v).atZone(ZoneId.systemDefault()) }
    fun get(f: Int) = when (f) { YEAR -> z.year; MONTH -> z.monthValue - 1; DAY_OF_MONTH -> z.dayOfMonth; HOUR_OF_DAY -> z.hour; MINUTE -> z.minute; DAY_OF_YEAR -> z.dayOfYear; AM_PM -> if (z.hour < 12) AM else PM; else -> 0 }
    fun add(f: Int, n: Int) { z = when (f) { DAY_OF_YEAR, DAY_OF_MONTH -> z.plusDays(n.toLong()); HOUR_OF_DAY -> z.plusHours(n.toLong()); MINUTE -> z.plusMinutes(n.toLong()); else -> z } }
    fun set(y: Int, m: Int, d: Int, h: Int = z.hour, mi: Int = z.minute, s: Int = z.second) { z = ZonedDateTime.of(java.time.LocalDateTime.of(y, m + 1, d, h, mi, s), ZoneId.systemDefault()) }
    companion object { const val YEAR = 1; const val MONTH = 2; const val DAY_OF_MONTH = 5; const val DAY_OF_YEAR = 6; const val AM_PM = 9; const val HOUR_OF_DAY = 11; const val MINUTE = 12; const val AM = 0; const val PM = 1; fun getInstance() = Calendar() }
}
