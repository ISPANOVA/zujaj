package com.smrh.zujaj.data

import java.time.LocalDate

/**
 * Opening the app 7 days in a row unlocks every Pro widget for 24 hours. A simple thank-you for coming back
 * (no payment, no rating asked). The streak restarts after each gift.
 */
object StreakGift {
    const val GOAL = 7
    private const val DAY = 24 * 3600_000L

    fun until(): Long = Prefs.getString("gift_until").toLongOrNull() ?: 0L
    fun active(): Boolean = System.currentTimeMillis() < until()

    /** Days in a row the app has been opened (today included). */
    fun streak(): Int = Prefs.getString("open_streak").toIntOrNull() ?: 0

    /** Call when the app is shown. Returns true the moment the gift is unlocked. */
    fun visit(today: LocalDate = LocalDate.now()): Boolean {
        val last = Prefs.getString("open_last").toLongOrNull()
        val d = today.toEpochDay()
        if (last == d) return false
        val s = if (last == d - 1) streak() + 1 else 1
        Prefs.setString("open_last", d.toString())
        if (s >= GOAL) {
            Prefs.setString("open_streak", "0")
            Prefs.setString("gift_until", (System.currentTimeMillis() + DAY).toString())
            return true
        }
        Prefs.setString("open_streak", s.toString())
        return false
    }
}
