package com.smrh.zujaj.ads

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.smrh.zujaj.remote.Flags
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import zcompat.*

/** No adverts on iOS yet: they need an iOS app and ad units of their own in AdMob. Everything that asks gets "none". */
object Ads {
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready
    private val _ver = MutableStateFlow(0)
    val changes: StateFlow<Int> = _ver
    fun init(ctx: Context) {}
    fun start(a: Activity) {}
    fun on() = false
    fun left() = 0
    fun waitMs() = 0L
    fun grantWallUse() {}
    fun preload(ctx: Context) {}
    fun showReward(a: Activity, quota: Boolean = true, onEarned: () -> Unit) = false
}
object AdPolicy {
    enum class Place { HOME, CATALOG, SEARCH, FAVORITES, SETTINGS }
    fun every(place: Place, listSize: Int = 0) = 0
    var rewardTarget: String? = null
    val offer = MutableStateFlow<String?>(null)
    fun playRewarded(a: Activity) {}
    fun declineRewarded() {}
    fun atBreak(a: Activity) {}
}

/**
 * Watch a few rewarded ads to open ONE Pro widget for a few days (both numbers set from the admin panel).
 * Progress and the open-until time are kept per widget, so the ads only open the widget they were watched for.
 */
object AdUnlock {
    private const val DAY = 24 * 60 * 60 * 1000L
    private lateinit var sp: android.content.SharedPreferences
    private val _ver = MutableStateFlow(0)
    val changes: StateFlow<Int> = _ver

    fun init(ctx: Context) { sp = ctx.getSharedPreferences("unlock", Context.MODE_PRIVATE) }
    private fun ok() = ::sp.isInitialized

    fun needed() = Flags.flags.value.adUnlockAds.coerceIn(0, 20)
    fun days() = Flags.flags.value.adUnlockDays.coerceIn(1, 60)
    /** Offered at all (ads on and a number of ads set). */
    fun enabled() = false

    fun until(id: String): Long = if (ok()) sp.getLong("u_$id", 0L) else 0L
    fun open(id: String): Boolean = until(id) > System.currentTimeMillis()
    fun leftMs(id: String): Long = (until(id) - System.currentTimeMillis()).coerceAtLeast(0)
    fun watched(id: String): Int = if (ok()) sp.getInt("p_$id", 0) else 0

    /** One more ad watched for [id]; returns true when that finished the unlock. */
    fun add(ctx: Context, id: String): Boolean {
        val n = watched(id) + 1
        val done = n >= needed()
        if (done) sp.edit().putInt("p_$id", 0).putLong("u_$id", System.currentTimeMillis() + days() * DAY).apply()
        else sp.edit().putInt("p_$id", n).apply()
        _ver.value++
        if (done) runCatching { com.smrh.zujaj.widget.WidgetUpdater.updateAll(ctx) }
        return done
    }

    /** "2 days 5 h" / "3 h 20 min" left. */
    fun leftText(id: String, ar: Boolean): String {
        val m = leftMs(id) / 60_000L
        val d = m / 1440; val h = (m % 1440) / 60; val mm = m % 60
        return when {
            d > 0 -> if (ar) "$d يوم و$h ساعة" else "${d}d ${h}h"
            h > 0 -> if (ar) "$h ساعة و$mm دقيقة" else "${h}h ${mm}m"
            else -> if (ar) "$mm دقيقة" else "${mm}m"
        }
    }
}


@Composable
fun AdBanner(slot: Int = 0, modifier: Modifier = Modifier) {}
