package java.time.format

import java.time.ZonedDateTime
import java.util.Locale

enum class TextStyle { FULL, SHORT, NARROW }
class DateTimeFormatter private constructor(private val p: String, private val l: Locale) {
    fun format(z: ZonedDateTime) = java.text.Pattern.format(p, z, l)
    fun withLocale(n: Locale) = DateTimeFormatter(p, n)
    companion object {
        val BASIC_ISO_DATE = DateTimeFormatter("yyyyMMdd", Locale.US)
        val ISO_LOCAL_DATE = DateTimeFormatter("yyyy-MM-dd", Locale.US)
        fun ofPattern(p: String, l: Locale = Locale.getDefault()) = DateTimeFormatter(p, l)
    }
}
