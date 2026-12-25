package com.smrh.zujaj.ui

import android.app.Activity
import com.smrh.zujaj.data.Prefs
import java.time.LocalDate

/** Apple's own rating sheet at a good moment (3 widgets, 5 days, at most every 4 months). */
object ReviewAsk {
    fun noteWidgetAdded() { Prefs.setString("added_n", ((Prefs.getString("added_n").toIntOrNull() ?: 0) + 1).toString()) }
    fun maybeAsk(act: Activity) {
        if (com.smrh.zujaj.billing.StoreLink.trialBuild) return
        val today = LocalDate.now().toEpochDay()
        val first = Prefs.getString("first_day").toLongOrNull() ?: today.also { Prefs.setString("first_day", it.toString()) }
        val last = Prefs.getString("rev_last").toLongOrNull() ?: 0L
        if ((Prefs.getString("added_n").toIntOrNull() ?: 0) < 3 || today - first < 5 || today - last < 120) return
        Prefs.setString("rev_last", today.toString()); zcompat.Host.review()
    }
}
