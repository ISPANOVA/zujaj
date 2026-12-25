package com.smrh.zujaj.data

import android.content.Context

/** The phone's place for prayer times and weather; same rules as on Android (auto mode follows, a chosen city stays). */
object LocationRepo {
    fun permitted(ctx: Context) = zcompat.Place.allowed()
    private fun cityOf(lat: Double, lng: Double): String? = zcompat.Place.city(lat, lng, if (Prefs.isArabicUi) "ar" else Prefs.uiLang)?.takeIf { it.isNotBlank() }
    private fun km(a: Double, b: Double, c: Double, d: Double): Double { val r = kotlin.math.PI / 180; val x = (d - b) * r * kotlin.math.cos((a + c) / 2 * r); val y = (c - a) * r; return kotlin.math.sqrt(x * x + y * y) * 6371 }
    fun detect(ctx: Context): Boolean { val (a, b) = zcompat.Place.now() ?: return false; save(a, b); return true }
    fun refreshQuietly(ctx: Context): Boolean {
        if (Prefs.hasLocation && Prefs.cityName.isBlank()) cityOf(Prefs.lat, Prefs.lng)?.let { Prefs.saveLocation(Prefs.lat, Prefs.lng, it, Prefs.autoLocation); return true }
        if (!Prefs.hasLocation && permitted(ctx)) return detect(ctx)
        if (!Prefs.autoLocation || !permitted(ctx)) return false
        val (a, b) = zcompat.Place.now() ?: return false
        if (Prefs.hasLocation && km(Prefs.lat, Prefs.lng, a, b) <= 3 && Prefs.cityName.isNotBlank()) return false
        save(a, b); return true
    }
    private fun save(lat: Double, lng: Double) {
        val near = Prefs.hasLocation && km(Prefs.lat, Prefs.lng, lat, lng) < 15
        Prefs.saveLocation(lat, lng, cityOf(lat, lng) ?: if (near) Prefs.cityName else "", true)
    }
}
