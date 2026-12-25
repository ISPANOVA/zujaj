package java.text

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal object Pattern {
    fun format(p: String, z: ZonedDateTime, l: Locale): String {
        val o = StringBuilder(); var i = 0
        fun two(v: Int, n: Int) = v.toString().padStart(if (n >= 2) n else 1, '0')
        while (i < p.length) {
            val c = p[i]
            if (c == '\'') { val e = p.indexOf('\'', i + 1); if (e == i + 1) { o.append('\''); i += 2; continue }; o.append(p.substring(i + 1, if (e < 0) p.length else e)); i = if (e < 0) p.length else e + 1; continue }
            if (!(c in 'a'..'z' || c in 'A'..'Z')) { o.append(c); i++; continue }
            var n = 1; while (i + n < p.length && p[i + n] == c) n++
            o.append(when (c) {
                'H' -> two(z.hour, n); 'k' -> two(if (z.hour == 0) 24 else z.hour, n); 'h' -> two((z.hour + 11) % 12 + 1, n); 'K' -> two(z.hour % 12, n)
                'm' -> two(z.minute, n); 's' -> two(z.second, n); 'S' -> (z.nano / 1_000_000).toString().padStart(3, '0').take(n)
                'd' -> two(z.dayOfMonth, n); 'D' -> two(z.dayOfYear, n)
                'M', 'L' -> if (n >= 3) java.time.Names.month(z.monthValue - 1, l, n >= 4) else two(z.monthValue, n)
                'E' -> java.time.Names.day(z.dayOfWeek.value - 1, l, n >= 4)
                'y', 'Y' -> if (n == 2) two(z.year % 100, 2) else z.year.toString().padStart(n, '0')
                'a' -> if (l.language == "ar") (if (z.hour < 12) "ص" else "م") else if (z.hour < 12) "AM" else "PM"
                'Z' -> z.offset.toString().replace(":", "").replace("Z", "+0000"); 'X' -> z.offset.toString(); 'z' -> z.zone.id
                else -> ""
            })
            i += n
        }
        return o.toString()
    }
}
class SimpleDateFormat(private val pattern: String, private val locale: Locale = Locale.getDefault()) {
    var timeZone: TimeZone = TimeZone.getDefault()
    fun format(d: Date): String = Pattern.format(pattern, Instant.ofEpochMilli(d.time).atZone(timeZone.zone), locale)
    fun format(ms: Long): String = format(Date(ms))
}
