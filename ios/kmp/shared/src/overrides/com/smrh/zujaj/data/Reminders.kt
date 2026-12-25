package com.smrh.zujaj.data

import java.time.DayOfWeek
import zcompat.*
import java.time.LocalDate
import java.time.ZoneId

/** Sunnah fasting reminders at 8 in the evening before. iOS keeps them itself, so the next weeks are handed over in advance. */
object Reminders {
    enum class Kind(val key: String, val en: String, val ar: String) {
        MON_THU("rem_monthu", "Monday & Thursday fasting", "صيام الإتنين والخميس"),
        WHITE("rem_white", "The white days (13–15)", "الأيام البيض (13–15)"),
        ARAFAH("rem_arafah", "Day of Arafah", "يوم عرفة"),
        ASHURA("rem_ashura", "Tasu'a & Ashura", "تاسوعاء وعاشوراء"),
    }
    fun on(k: Kind) = Prefs.getString(k.key, if (k == Kind.ARAFAH || k == Kind.ASHURA) "1" else "0") == "1"
    fun set(k: Kind, v: Boolean) { Prefs.setString(k.key, if (v) "1" else "0"); schedule() }
    fun tomorrow(today: LocalDate = LocalDate.now()): Pair<Kind, Int>? {
        val t = today.plusDays(1); val h = Calendars.hijri(t)
        return when {
            h.month == 12 && h.day == 9 -> Kind.ARAFAH to 0
            h.month == 1 && (h.day == 9 || h.day == 10) -> Kind.ASHURA to h.day
            h.month != 9 && h.day in 13..15 -> Kind.WHITE to h.day
            h.month != 9 && (t.dayOfWeek == DayOfWeek.MONDAY || t.dayOfWeek == DayOfWeek.THURSDAY) -> Kind.MON_THU to t.dayOfWeek.value
            else -> null
        }
    }
    fun title(k: Kind, d: Int, ar: Boolean) = when (k) {
        Kind.MON_THU -> if (ar) (if (d == 1) "بكرة الإتنين" else "بكرة الخميس") else (if (d == 1) "Tomorrow is Monday" else "Tomorrow is Thursday")
        Kind.WHITE -> if (ar) "بكرة من الأيام البيض" else "Tomorrow is one of the white days"
        Kind.ARAFAH -> if (ar) "بكرة يوم عرفة" else "Tomorrow is the day of Arafah"
        Kind.ASHURA -> if (ar) (if (d == 10) "بكرة عاشوراء" else "بكرة تاسوعاء") else (if (d == 10) "Tomorrow is Ashura" else "Tomorrow is Tasu'a")
    }
    fun schedule() = runCatching {
        val ar = Prefs.isArabicUi; val now = System.currentTimeMillis()
        val list = (0L..45L).mapNotNull { n ->
            val day = LocalDate.now().plusDays(n); val (k, d) = tomorrow(day) ?: return@mapNotNull null
            if (!on(k)) return@mapNotNull null
            val at = day.atTime(20, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (at <= now) null else Triple(at, title(k, d, ar), if (ar) "تذكير بالصيام — ما تنساش السحور." else "A reminder to fast — don't miss suhoor.")
        }
        zcompat.Notes.plan("fast", list)
    }.let {}
}
