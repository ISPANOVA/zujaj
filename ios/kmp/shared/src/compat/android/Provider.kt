@file:Suppress("unused", "UNUSED_PARAMETER")
package android.provider
object Settings {
    const val ACTION_SETTINGS = "settings"; const val ACTION_WIFI_SETTINGS = "wifi"; const val ACTION_INTERNAL_STORAGE_SETTINGS = "storage"; const val ACTION_WIRELESS_SETTINGS = "wireless"
    const val ACTION_APPLICATION_DETAILS_SETTINGS = "app"; const val ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS = "battery"; const val ACTION_NOTIFICATION_LISTENER_SETTINGS = "listener"
    object Panel { const val ACTION_WIFI = "wifi" }
    object Secure { const val ANDROID_ID = "android_id"; fun getString(r: android.content.ContentResolver, k: String): String? = if (k == ANDROID_ID) zcompat.deviceId() else null }
    object Global { const val ANIMATOR_DURATION_SCALE = "a"; fun getFloat(r: android.content.ContentResolver, k: String, d: Float) = if (zcompat.Host.reducedMotion) 0f else 1f }
}
object AlarmClock { const val ACTION_SHOW_ALARMS = "alarms"; const val ACTION_SHOW_TIMERS = "timers" }
object MediaStore { const val INTENT_ACTION_STILL_IMAGE_CAMERA = "camera" }
