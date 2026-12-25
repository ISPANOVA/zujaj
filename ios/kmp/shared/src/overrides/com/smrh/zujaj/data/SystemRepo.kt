package com.smrh.zujaj.data

import android.content.Context
import zcompat.*
import java.util.Locale
import java.util.TimeZone

data class SysInfo(
    val battery: Int, val charging: Boolean, val tempC: Float, val voltage: Float, val tech: String, val health: String, val storageUsedPct: Int, val storageFreeGb: Float, val storageTotalGb: Float,
    val ramUsedPct: Int, val ramFreeGb: Float, val model: String, val brand: String, val device: String, val android: String, val sdk: Int, val build: String, val patch: String, val uptime: String, val locale: String, val zone: String,
)
/** What iOS tells about itself (it gives no battery temperature or voltage). */
object SystemRepo {
    fun read(ctx: Context): SysInfo {
        val d = zcompat.device()
        return SysInfo(d.battery, d.charging, 0f, 0f, "Li-ion", "OK", if (d.total > 0) ((1 - d.free.toFloat() / d.total) * 100).toInt() else 0, d.free / 1e9f, d.total / 1e9f,
            if (d.ram > 0) ((d.ram - d.ramFree) * 100 / d.ram).toInt() else 0, d.ramFree / 1e9f, zcompat.Host.model, "Apple", zcompat.Host.model, zcompat.Host.osVersion, 0, "iOS ${zcompat.Host.osVersion}", zcompat.Host.osVersion,
            "${d.uptime / 86400}d ${(d.uptime % 86400) / 3600}h", Locale.getDefault().toLanguageTag(), TimeZone.getDefault().id)
    }
}
