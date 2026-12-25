package java.time.temporal

import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.LocalDateTime

enum class ChronoUnit {
    SECONDS, MINUTES, HOURS, DAYS, WEEKS, MONTHS, YEARS;
    fun between(a: LocalDate, b: LocalDate): Long = when (this) {
        DAYS -> b.toEpochDay() - a.toEpochDay()
        WEEKS -> (b.toEpochDay() - a.toEpochDay()) / 7
        MONTHS -> months(a, b)
        YEARS -> months(a, b) / 12
        else -> throw java.time.DateTimeException("Unsupported unit")
    }
    fun between(a: ZonedDateTime, b: ZonedDateTime): Long { val s = (b.toInstant().toEpochMilli() - a.toInstant().toEpochMilli()) / 1000; return when (this) { SECONDS -> s; MINUTES -> s / 60; HOURS -> s / 3600; else -> between(a.toLocalDate(), b.toLocalDate()) } }
    fun between(a: LocalDateTime, b: LocalDateTime): Long { val s = (b.toInstant(java.time.ZoneOffset.UTC).toEpochMilli() - a.toInstant(java.time.ZoneOffset.UTC).toEpochMilli()) / 1000; return when (this) { SECONDS -> s; MINUTES -> s / 60; HOURS -> s / 3600; DAYS -> s / 86400; else -> between(a.toLocalDate(), b.toLocalDate()) } }
    private fun months(a: LocalDate, b: LocalDate) = ((b.year * 12L + b.monthValue) * 32 + b.dayOfMonth - ((a.year * 12L + a.monthValue) * 32 + a.dayOfMonth)) / 32
}
enum class ChronoField { DAY_OF_MONTH, MONTH_OF_YEAR, YEAR }
object IsoFields { val WEEK_OF_WEEK_BASED_YEAR = Any() }
